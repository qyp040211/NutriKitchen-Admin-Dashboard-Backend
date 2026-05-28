一、状态流转（新）
plain
复制
管理员点击 "AI 预审"
         │
         ▼
┌─────────────────────┐
│ 查询 status=0 的内容 │
│ 逐条调用 DeepSeek    │
│ 写入 t_ai_audit      │  ← ai_result=1(建议通过) / 2(建议驳回)
│ final_result = NULL  │  ← 管理员尚未确认
│ synced = 0           │  ← 未同步到内容表
│ 内容表 status 保持 0  │
└─────────────────────┘
         │
         ▼
┌─────────────────────┐
│ 前端展示 AI 预审结果  │
│ 管理员可修改决定      │
│ final_result = 1/2   │
│ final_reason = ...   │
└─────────────────────┘
         │
         ▼
管理员点击 "一键同步"
         │
         ▼
┌─────────────────────┐
│ 更新 t_blog/t_recipe │
│ status = final_result│
│ synced = 1           │
└─────────────────────┘
二、新增表：t_ai_audit
只加这一张表，不碰现有表结构。
sql
复制
CREATE TABLE `t_ai_audit` (
  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
  `target_type` varchar(16) NOT NULL COMMENT 'RECIPE 或 BLOG',
  `target_id` bigint unsigned NOT NULL,
  `title_snapshot` varchar(128) DEFAULT NULL COMMENT '审核时标题快照（联查方便）',
  `ai_result` tinyint unsigned NOT NULL DEFAULT '0' COMMENT 'AI判定：1建议通过 2建议驳回',
  `ai_score` tinyint unsigned DEFAULT NULL COMMENT 'AI评分0-100',
  `ai_labels` json DEFAULT NULL COMMENT '风险标签，如 ["广告"]',
  `ai_reason` varchar(500) DEFAULT NULL COMMENT 'AI判定理由',
  `ai_suggestion` varchar(500) DEFAULT NULL COMMENT 'AI修改建议',
  `raw_response` text COMMENT 'DeepSeek原始返回（排错用）',
  `final_result` tinyint unsigned DEFAULT NULL COMMENT '管理员最终确认：1通过 2驳回',
  `final_reason` varchar(255) DEFAULT NULL COMMENT '管理员修正理由',
  `reviewer_id` bigint unsigned DEFAULT NULL COMMENT '管理员ID',
  `synced` tinyint unsigned NOT NULL DEFAULT '0' COMMENT '0未同步 1已同步到内容表',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_target` (`target_type`,`target_id`),
  KEY `idx_synced_final` (`synced`,`final_result`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI预审记录';
注意：每次重新 AI 预审前，会先删除该内容未同步的旧记录（synced=0），保证一个内容只有一条待确认的 AI 结果，避免重复混乱。
三、核心代码
3.1 DeepSeek 调用（固定 deepseek-v4，贴合当前项目栈）

说明：当前项目不使用 Lombok / Fastjson，建议用普通 Java Bean + Jackson(ObjectMapper)。

AiResult（示例）：

```java
public class AiResult {
    private Boolean pass;
    private Integer score;
    private java.util.List<String> labels;
    private String reason;
    private String suggestion;

    public Boolean getPass() { return pass; }
    public void setPass(Boolean pass) { this.pass = pass; }
    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }
    public java.util.List<String> getLabels() { return labels; }
    public void setLabels(java.util.List<String> labels) { this.labels = labels; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }
}
```

DeepSeekAuditService（示例，RestTemplate + ObjectMapper）：

```java
@Service
public class DeepSeekAuditService {
    @Value("${deepseek.api-key}")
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

        ResponseEntity<Map> resp = restTemplate.postForEntity(apiUrl, new HttpEntity<>(body, headers), Map.class);
        Object rawBody = resp.getBody();
        String rawJson = objectMapper.writeValueAsString(rawBody);

        List<Map<String, Object>> choices = (List<Map<String, Object>>) ((Map) rawBody).get("choices");
        String content = (String) ((Map) choices.get(0).get("message")).get("content");
        AiResult result = objectMapper.readValue(content, AiResult.class);

        AuditCallResult out = new AuditCallResult();
        out.setResult(result);
        out.setRawResponse(rawJson);
        return out;
    }

    public static class AuditCallResult {
        private AiResult result;
        private String rawResponse;
        public AiResult getResult() { return result; }
        public void setResult(AiResult result) { this.result = result; }
        public String getRawResponse() { return rawResponse; }
        public void setRawResponse(String rawResponse) { this.rawResponse = rawResponse; }
    }
}
```

3.2 AI 预审服务（JdbcTemplate 版本建议）

目标：只处理 `status=0` 的内容，写入 `t_ai_audit`，不修改内容表。

关键点：
- 每条审核前先 `DELETE synced=0` 的旧记录（幂等）
- AI 调用失败也写一条记录（便于前端显示）
- `final_result` 首期建议保持 NULL（强制管理员确认）；如果想默认跟随 AI，可写为 `ai_result`

3.3 Controller 接口（贴合当前项目 ApiResponse）

建议路径（可与现有模块并存）：`/api/admin/ai-audit/*`

- `POST /api/admin/ai-audit/run`：手动触发预审（建议 limit<=20，超时风险可控；后期可改异步）
- `GET /api/admin/ai-audit/results?page=0&size=20&targetType=`：查询未同步列表
- `PUT /api/admin/ai-audit/{auditId}/final`：管理员修改最终决定（final_result/final_reason/reviewer_id）
- `POST /api/admin/ai-audit/sync`：一键同步（把 final_result!=null 且 synced=0 的写入 t_blog/t_recipe，并标记 synced=1）

实现建议：
- reviewer_id 从 AdminInterceptor 的登录上下文取（AdminContext.getAdminId），不要让前端传 reviewerId
- 同步写入内容表时使用乐观锁：`where id=? and status=0`，避免覆盖人工审核结果
四、Mapper SQL
说明：当前项目已去除 MyBatis-Plus / Mapper.xml 的使用方式，统一采用 JdbcTemplate 手写 SQL。
因此本节改为“SQL 清单”，由 Service 使用 JdbcTemplate 执行。


4.1 t_ai_audit 相关 SQL（示例）

```sql
-- 删除某内容未同步的旧记录（避免重复）
DELETE FROM t_ai_audit
WHERE target_type = ? AND target_id = ? AND synced = 0;

-- 插入预审记录（建议：final_result 默认=ai_result，方便前端默认展示并可直接同步）
INSERT INTO t_ai_audit(
  target_type,target_id,title_snapshot,
  ai_result,ai_score,ai_labels,ai_reason,ai_suggestion,raw_response,
  final_result,final_reason,reviewer_id,synced,
  created_at,updated_at
) VALUES (?,?,?,?,?,?,?,?,?,?,NULL,NULL,NULL,0,now(3),now(3));

-- 查询未同步预审记录（分页由 Java 层 limit/offset 实现）
SELECT a.*
FROM t_ai_audit a
WHERE a.synced = 0
  AND (? IS NULL OR a.target_type = ?)
ORDER BY a.created_at DESC
LIMIT ? OFFSET ?;

-- 更新管理员最终决定（只允许更新未同步记录）
UPDATE t_ai_audit
SET final_result = ?,
    final_reason = ?,
    reviewer_id = ?,
    updated_at = now(3)
WHERE id = ? AND synced = 0;

-- 标记已同步
UPDATE t_ai_audit
SET synced = 1,
    updated_at = now(3)
WHERE id = ? AND synced = 0;
```

4.2 内容表查询/更新 SQL（示例）

注意：更新内容表建议用乐观锁，防止与人工审核冲突。

```sql
-- 查待审食谱（status=0）
SELECT id,author_id,name,summary,ingredients_json,steps_json,tags_json
FROM t_recipe
WHERE status = 0
ORDER BY created_at ASC
LIMIT ?;

-- 查待审 Blog（status=0）
SELECT id,author_id,title,content
FROM t_blog
WHERE status = 0
ORDER BY created_at ASC
LIMIT ?;

-- 同步写入：食谱状态（乐观锁：仅 status=0 时更新）
UPDATE t_recipe
SET status = ?,
    status_reason = ?,
    updated_at = now(3)
WHERE id = ? AND status = 0;

-- 同步写入：Blog 状态（乐观锁：仅 status=0 时更新）
UPDATE t_blog
SET status = ?,
    status_reason = ?,
    updated_at = now(3)
WHERE id = ? AND status = 0;
```
五、DTO 定义
说明：当前项目不使用 Lombok，DTO 使用普通 Java Bean（getter/setter）。

5.1 触发预审

```java
public class AiRunRequest {
    @NotBlank(message = "targetType 不能为空")
    private String targetType; // RECIPE / BLOG / ALL

    @Min(value = 1, message = "limit 最小 1")
    @Max(value = 50, message = "limit 最大 50")
    private Integer limit;

    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public Integer getLimit() { return limit; }
    public void setLimit(Integer limit) { this.limit = limit; }
}
```

5.2 更新管理员最终决定

注意：reviewer_id 不从前端传，后端从管理员登录上下文读取（Bearer Token）。

```java
public class UpdateFinalRequest {
    @NotNull(message = "finalResult 不能为空")
    @Min(value = 1, message = "finalResult 只能为 1 或 2")
    @Max(value = 2, message = "finalResult 只能为 1 或 2")
    private Integer finalResult; // 1通过 2驳回

    @Size(max = 255, message = "finalReason 过长")
    private String finalReason;

    public Integer getFinalResult() { return finalResult; }
    public void setFinalResult(Integer finalResult) { this.finalResult = finalResult; }
    public String getFinalReason() { return finalReason; }
    public void setFinalReason(String finalReason) { this.finalReason = finalReason; }
}
```

5.3 一键同步

```java
public class BatchSyncRequest {
    private java.util.List<Long> auditIds; // 为空则同步全部已确认未同步的
    public java.util.List<Long> getAuditIds() { return auditIds; }
    public void setAuditIds(java.util.List<Long> auditIds) { this.auditIds = auditIds; }
}
```
六、前端交互设计
6.1 AI 预审结果页
plain
复制
┌─────────────────────────────────────────────────────────────────────┐
│  AI 预审结果                                          [一键同步 ▼]  │
├─────────────────────────────────────────────────────────────────────┤
│  [AI预审] [筛选: 全部 ▼] [类型: 食谱 ▼]                              │
├─────────────────────────────────────────────────────────────────────┤
│  □  | 类型  | 标题          | 作者  | AI建议    | AI理由           | 管理员决定 | 备注        | 操作 │
│  ─────────────────────────────────────────────────────────────────── │
│  □  | 食谱  | 红烧狮子头    | 张三  | 🔴 驳回   | 包含联系方式     | [通过 ▼]  | [非广告..]  | [重审] │
│  □  | 博客  | 减脂餐分享    | 李四  | 🟢 通过   | 内容正常         | [通过 ▼]  | [        ]  | [重审] │
│  □  | 食谱  | 西红柿炒蛋    | 王五  | 🔴 驳回   | 步骤过于简单     | [驳回 ▼]  | [步骤已补]  | [重审] │
├─────────────────────────────────────────────────────────────────────┤
│  共 3 条待同步                                                       │
│  [一键同步审核结果]  ← 只同步「管理员决定」不为空的记录                    │
└─────────────────────────────────────────────────────────────────────┘
6.2 交互说明
表格
操作	说明
AI 预审按钮	调用 POST /api/admin/ai-audit/run，处理当前所有 status=0 的内容（受 limit 限制）。建议每次 20 条以内。
AI 建议列	绿色「通过」/ 红色「驳回」，悬停显示 aiReason 和 aiSuggestion。
管理员决定	下拉框默认与 AI 建议一致，管理员可修改（通过/驳回）。
备注	管理员填写修正理由，同步时会写入 t_blog/t_recipe.status_reason。
一键同步	将所有 final_result != null 且 synced=0 的记录，批量写入内容表。
重审	对单条重新调用 DeepSeek，覆盖旧 AI 结果。
七、性能与异常处理
表格
场景	方案
未审核内容很多（>20条）	limit 参数控制批次，建议每批 20 条。超过则分多次点击。
DeepSeek API 超时（10s）	单条捕获异常，插入「异常驳回」记录，管理员可在列表中看到并人工处理。
API 限流（429）	串行调用天然限流，若仍触发则 sleep 3 秒后重试一次，再失败记异常。
同步时内容已被删除	updateStatus 时忽略不存在记录，只统计成功数。
管理员关闭页面后回来	t_ai_audit 中 synced=0 的记录持久化保存，刷新页面仍在。
八、application.properties 配置
说明：当前项目使用 application.properties，不使用 application.yml。
建议配置如下（示例）：

```properties
deepseek.api-key=sk-xxxxxxxxxxxxxxxx
deepseek.api-url=https://api.deepseek.com/chat/completions
deepseek.model=deepseek-v4
deepseek.timeout-ms=10000
ai.audit.auto-pass-score=70
ai.audit.batch-limit=20
```

补充建议（可选）：高危标签可配置化，避免硬编码

```properties
ai.audit.high-risk-labels=色情,暴力,政治敏感,违法,广告
```

九、实现注意事项（结合当前项目栈）

1）不要引入 Lombok/MyBatis/Fastjson
- DTO 用普通 Java Bean（getter/setter）
- DB 用 JdbcTemplate
- JSON 用 Jackson（ObjectMapper）

2）AI 预审接口建议异步执行
- 如果一次预审 20 条，且每条调用外部 API 5~10 秒，很容易超过 HTTP 超时
- 建议：POST /api/admin/ai-audit/run 返回 “已开始/任务ID”，后端异步执行，前端轮询 GET /api/admin/ai-audit/results 刷新结果

3）final_result 建议默认=ai_result（方便前端默认展示）
- 插入 t_ai_audit 时可直接写入 final_result=ai_result（管理员不改也能一键同步）
- 如果你坚持管理员必须手动确认，可保持 NULL

4）同步写内容表建议用乐观锁
- update ... where id=? and status=0
- 避免内容已人工审核/删除时被 AI 同步覆盖

5）异常记录要截断
- ai_reason/ai_suggestion 字段长度有限，记录异常信息时建议截断到 200~400 字
- raw_response 可保留，但不要记录/返回 apiKey
