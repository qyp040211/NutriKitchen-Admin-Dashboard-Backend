package org.example.webback.module.aiaudit.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.example.webback.common.BizException;
import org.example.webback.module.aiaudit.dto.AiResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class DeepSeekAuditService {
    @Value("${deepseek.api-key:}")
    private String apiKey;

    @Value("${deepseek.model:deepseek-v4}")
    private String model;

    @Value("${deepseek.api-url:https://api.deepseek.com/chat/completions}")
    private String apiUrl;

    @Value("${deepseek.timeout-ms:10000}")
    private int timeoutMs;

    private RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostConstruct
    public void init() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        this.restTemplate = new RestTemplate(factory);
    }

    public AuditCallResult audit(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new BizException(50020, "DeepSeek 未配置", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("messages", List.of(
                Map.of("role", "system", "content", "你是一名严格的内容审核专家，只输出JSON，不做解释。"),
                Map.of("role", "user", "content", prompt)
        ));
        body.put("temperature", 0.1);
        body.put("max_tokens", 512);
        body.put("response_format", Map.of("type", "json_object"));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            return doCall(entity);
        } catch (HttpClientErrorException.TooManyRequests e) {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignored) {
            }
            try {
                return doCall(entity);
            } catch (Exception ex) {
                throw new BizException(50021, "DeepSeek 重试调用失败: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
            }
        } catch (Exception e) {
            throw new BizException(50021, "DeepSeek 调用失败: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private AuditCallResult doCall(HttpEntity<Map<String, Object>> entity) throws Exception {
        ResponseEntity<Map> resp = restTemplate.postForEntity(apiUrl, entity, Map.class);
        Object rawBody = resp.getBody();
        String rawJson = objectMapper.writeValueAsString(rawBody);

        Map rawMap = (Map) rawBody;
        List choices = rawMap == null ? null : (List) rawMap.get("choices");
        if (choices == null || choices.isEmpty()) {
            throw new BizException(50021, "DeepSeek 返回为空", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        Map first = (Map) choices.get(0);
        Map message = (Map) first.get("message");
        String content = message == null ? null : (String) message.get("content");
        if (content == null || content.isBlank()) {
            throw new BizException(50021, "DeepSeek 返回 content 为空", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        AiResult result = objectMapper.readValue(content, AiResult.class);

        AuditCallResult out = new AuditCallResult();
        out.setResult(result);
        out.setRawResponse(rawJson);
        return out;
    }

    public static class AuditCallResult {
        private AiResult result;
        private String rawResponse;

        public AiResult getResult() {
            return result;
        }

        public void setResult(AiResult result) {
            this.result = result;
        }

        public String getRawResponse() {
            return rawResponse;
        }

        public void setRawResponse(String rawResponse) {
            this.rawResponse = rawResponse;
        }
    }
}

