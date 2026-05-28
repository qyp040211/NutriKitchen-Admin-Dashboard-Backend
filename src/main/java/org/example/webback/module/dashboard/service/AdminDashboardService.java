package org.example.webback.module.dashboard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.webback.common.BizException;
import org.example.webback.module.dashboard.dto.CardItem;
import org.example.webback.module.dashboard.dto.TrendItem;
import org.example.webback.module.dashboard.dto.TrendPoint;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class AdminDashboardService {
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public AdminDashboardService(JdbcTemplate jdbcTemplate, StringRedisTemplate redisTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
    }

    public List<CardItem> cards() {
        String cacheKey = "admin:dashboard:cards";
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null && !cached.isBlank()) {
            try {
                return objectMapper.readValue(cached, new TypeReference<List<CardItem>>() {
                });
            } catch (Exception ignored) {
            }
        }

        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        LocalDate tomorrow = today.plusDays(1);

        long pendingRecipe = countLong("select count(*) from t_recipe where status=0");
        long pendingBlog = countLong("select count(*) from t_blog where status=0");
        long pendingReport = countLong("select count(*) from t_report where status=0");

        long todayNewUser = countByRange("t_user", "created_at", today.atStartOfDay(), tomorrow.atStartOfDay());
        long yesterdayNewUser = countByRange("t_user", "created_at", yesterday.atStartOfDay(), today.atStartOfDay());

        long todayAiCall = countByRange("t_ai_recipe_generation", "created_at", today.atStartOfDay(), tomorrow.atStartOfDay());
        long yesterdayAiCall = countByRange("t_ai_recipe_generation", "created_at", yesterday.atStartOfDay(), today.atStartOfDay());

        List<CardItem> items = new ArrayList<>();

        items.add(card("pendingRecipe", "待审核食谱数", pendingRecipe, 0D, "up", "审核食谱", "/admin/recipe/audit"));
        items.add(card("pendingBlog", "待审核 Blog 数", pendingBlog, 0D, "up", "审核 Blog", "/admin/blog/audit"));
        items.add(card("pendingReport", "待处理举报数", pendingReport, 0D, "up", "处理举报", "/admin/report"));

        Diff d1 = diff(todayNewUser, yesterdayNewUser);
        items.add(card("todayNewUser", "今日新增用户数", todayNewUser, d1.value, d1.type, null, null));

        Diff d2 = diff(todayAiCall, yesterdayAiCall);
        items.add(card("todayAiCall", "AI 调用次数", todayAiCall, d2.value, d2.type, null, null));

        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(items), Duration.ofMinutes(1));
        } catch (Exception ignored) {
        }
        return items;
    }

    public List<TrendItem> trends(Integer days) {
        int safeDays = days == null ? 7 : days;
        if (safeDays < 1 || safeDays > 90) {
            throw new BizException(40003, "days 无效", HttpStatus.BAD_REQUEST);
        }

        String cacheKey = "admin:dashboard:trends:" + safeDays;
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null && !cached.isBlank()) {
            try {
                return objectMapper.readValue(cached, new TypeReference<List<TrendItem>>() {
                });
            } catch (Exception ignored) {
            }
        }

        LocalDate today = LocalDate.now();
        LocalDate startDay = today.minusDays(safeDays - 1L);
        LocalDate endDay = today.plusDays(1);

        LocalDateTime start = startDay.atStartOfDay();
        LocalDateTime end = endDay.atStartOfDay();

        Map<LocalDate, Long> userDaily = countDaily("t_user", "created_at", start, end);
        Map<LocalDate, Long> recipeDaily = countDaily("t_recipe", "created_at", start, end);
        Map<LocalDate, Long> blogDaily = countDaily("t_blog", "created_at", start, end);
        Map<LocalDate, Long> aiDaily = countDaily("t_ai_recipe_generation", "created_at", start, end);

        List<TrendItem> result = new ArrayList<>();
        result.add(trend("userGrowth", "用户增长趋势（近" + safeDays + "天）", startDay, today, userDaily));
        result.add(trend("recipePublish", "食谱发布量趋势（近" + safeDays + "天）", startDay, today, recipeDaily));
        result.add(trend("blogPublish", "Blog 发布量趋势（近" + safeDays + "天）", startDay, today, blogDaily));
        result.add(trend("aiGeneration", "AI 生成食谱使用趋势（近" + safeDays + "天）", startDay, today, aiDaily));

        try {
            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(result), Duration.ofMinutes(10));
        } catch (Exception ignored) {
        }
        return result;
    }

    private long countLong(String sql, Object... args) {
        Long v = jdbcTemplate.queryForObject(sql, Long.class, args);
        return v == null ? 0 : v;
    }

    private long countByRange(String table, String timeColumn, LocalDateTime start, LocalDateTime end) {
        return countLong("select count(*) from " + table + " where " + timeColumn + ">=? and " + timeColumn + "<?", start, end);
    }

    private Map<LocalDate, Long> countDaily(String table, String timeColumn, LocalDateTime start, LocalDateTime end) {
        List<Map.Entry<LocalDate, Long>> rows = jdbcTemplate.query(
                "select date(" + timeColumn + ") as d, count(*) as cnt " +
                        "from " + table + " " +
                        "where " + timeColumn + ">=? and " + timeColumn + "<? " +
                        "group by date(" + timeColumn + ")",
                (rs, rowNum) -> Map.entry(rs.getDate("d").toLocalDate(), rs.getLong("cnt")),
                start,
                end
        );
        Map<LocalDate, Long> m = new HashMap<>();
        for (Map.Entry<LocalDate, Long> e : rows) {
            m.put(e.getKey(), e.getValue());
        }
        return m;
    }

    private TrendItem trend(String key, String title, LocalDate startDay, LocalDate endDayInclusive, Map<LocalDate, Long> values) {
        List<TrendPoint> points = new ArrayList<>();
        LocalDate d = startDay;
        while (!d.isAfter(endDayInclusive)) {
            TrendPoint p = new TrendPoint();
            p.setDate(d.format(DAY_FMT));
            p.setWeekDay(toZhWeekDay(d.getDayOfWeek()));
            p.setValue(values.getOrDefault(d, 0L));
            points.add(p);
            d = d.plusDays(1);
        }
        TrendItem item = new TrendItem();
        item.setKey(key);
        item.setTitle(title);
        item.setData(points);
        return item;
    }

    private static CardItem card(String key, String title, long value, Double diff, String diffType, String actionText, String actionLink) {
        CardItem item = new CardItem();
        item.setKey(key);
        item.setTitle(title);
        item.setValue(value);
        item.setDiff(diff);
        item.setDiffType(diffType);
        item.setActionText(actionText);
        item.setActionLink(actionLink);
        return item;
    }

    private static Diff diff(long today, long yesterday) {
        if (yesterday <= 0) {
            if (today > 0) {
                return new Diff(100D, "up");
            }
            return new Diff(0D, "up");
        }
        double raw = (today - (double) yesterday) / (double) yesterday * 100D;
        if (raw >= 0) {
            return new Diff(round1(raw), "up");
        }
        return new Diff(round1(Math.abs(raw)), "down");
    }

    private static double round1(double v) {
        return Math.round(v * 10D) / 10D;
    }

    private static String toZhWeekDay(DayOfWeek dow) {
        return switch (dow) {
            case MONDAY -> "周一";
            case TUESDAY -> "周二";
            case WEDNESDAY -> "周三";
            case THURSDAY -> "周四";
            case FRIDAY -> "周五";
            case SATURDAY -> "周六";
            case SUNDAY -> "周日";
        };
    }

    private static final class Diff {
        private final Double value;
        private final String type;

        private Diff(Double value, String type) {
            this.value = value;
            this.type = type;
        }
    }
}

