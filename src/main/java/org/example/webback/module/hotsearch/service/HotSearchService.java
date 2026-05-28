package org.example.webback.module.hotsearch.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.webback.common.BizException;
import org.example.webback.module.hotsearch.dto.AdminHotSearchCandidateItem;
import org.example.webback.module.hotsearch.dto.AdminHotSearchCandidateListResponse;
import org.example.webback.module.hotsearch.dto.AdminHotSearchItem;
import org.example.webback.module.hotsearch.dto.HotSearchPublishedItem;
import org.example.webback.module.hotsearch.dto.HotSearchRecentItem;
import org.example.webback.module.hotsearch.dto.SyncHotSearchResponse;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class HotSearchService {
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final String REDIS_DAILY_PREFIX = "search:count:daily:";
    private static final String REDIS_7D = "search:count:7d";
    private static final String REDIS_30D = "search:count:30d";
    private static final String REDIS_7D_SYNC = "search:count:7d:sync";
    private static final String REDIS_PUBLISHED = "hot_search:published";
    private static final String REDIS_PUBLISHED_LEGACY = "hot_search:list";

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public HotSearchService(JdbcTemplate jdbcTemplate, StringRedisTemplate redisTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
    }

    public List<HotSearchRecentItem> recent(Integer days, Integer size) {
        int safeSize = size == null ? 50 : size;
        safeSize = Math.max(1, Math.min(safeSize, 200));

        return jdbcTemplate.query(
                "select " +
                        "case when status=2 and merged_to is not null and merged_to<>'' then merged_to else keyword end as final_keyword, " +
                        "sum(hit_count) as total_cnt " +
                        "from t_hot_search_candidate " +
                        "where status in (0,1,2) and hit_count>0 " +
                        "group by final_keyword " +
                        "order by total_cnt desc limit ?",
                (rs, rowNum) -> {
                    HotSearchRecentItem item = new HotSearchRecentItem();
                    String keyword = rs.getString("final_keyword");
                    long totalCnt = rs.getLong("total_cnt");
                    item.setKeyword(keyword);
                    item.setCount(totalCnt);
                    item.setCount7d(totalCnt);
                    return item;
                },
                safeSize
        );
    }

    private long query7dCount(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return 0L;
        }
        Double v = redisTemplate.opsForZSet().score(REDIS_7D, keyword);
        if (v != null) {
            return v.longValue();
        }
        long sum = 0L;
        LocalDate today = LocalDate.now();
        for (int i = 0; i < 7; i++) {
            String key = dailyKey(today.minusDays(i));
            Double s = redisTemplate.opsForZSet().score(key, keyword);
            if (s != null) {
                sum += s.longValue();
            }
        }
        return sum;
    }

    public List<AdminHotSearchItem> publishedAdmin() {
        return jdbcTemplate.query(
                "select h.id,h.keyword,h.sort_order,h.status,ifnull(c.total_cnt,0) as hit_count " +
                        "from t_hot_search h " +
                        "left join (" +
                        "  select " +
                        "  case when status=2 and merged_to is not null and merged_to<>'' then merged_to else keyword end as final_keyword, " +
                        "  sum(hit_count) as total_cnt " +
                        "  from t_hot_search_candidate " +
                        "  where status in (0,1,2) and hit_count>0 " +
                        "  group by final_keyword" +
                        ") c on c.final_keyword=h.keyword " +
                        "where h.status=1 order by h.sort_order asc",
                (rs, rowNum) -> {
                    AdminHotSearchItem item = new AdminHotSearchItem();
                    item.setId(rs.getLong("id"));
                    item.setKeyword(rs.getString("keyword"));
                    item.setSortOrder(rs.getInt("sort_order"));
                    item.setStatus(rs.getInt("status"));
                    item.setHitCount(rs.getLong("hit_count"));
                    return item;
                }
        );
    }

    @Transactional
    public AdminHotSearchItem create(String keyword) {
        String kw = normalizeKeyword(keyword);

        Long exist = jdbcTemplate.query(
                "select id from t_hot_search where keyword=? limit 1",
                (rs, rowNum) -> rs.getLong("id"),
                kw
        ).stream().findFirst().orElse(null);
        if (exist != null) {
            throw new BizException(40011, "keyword 已存在", HttpStatus.BAD_REQUEST);
        }

        Integer maxSort = jdbcTemplate.queryForObject("select max(sort_order) from t_hot_search", Integer.class);
        int sortOrder = (maxSort == null ? 0 : maxSort) + 100;

        jdbcTemplate.update(
                "insert into t_hot_search(keyword,sort_order,status,hit_count) values(?,?,1,0)",
                kw,
                sortOrder
        );

        Long id = jdbcTemplate.queryForObject("select id from t_hot_search where keyword=? limit 1", Long.class, kw);
        AdminHotSearchItem item = new AdminHotSearchItem();
        item.setId(id);
        item.setKeyword(kw);
        item.setSortOrder(sortOrder);
        item.setStatus(1);
        item.setHitCount(0L);
        return item;
    }

    @Transactional
    public void toggle(long id) {
        Row row = loadRow(id);
        int newStatus = row.status == 1 ? 0 : 1;
        int updated = jdbcTemplate.update("update t_hot_search set status=? where id=?", newStatus, id);
        if (updated == 0) {
            throw new BizException(40401, "热搜词不存在", HttpStatus.NOT_FOUND);
        }
    }

    @Transactional
    public void delete(long id) {
        int deleted = jdbcTemplate.update("delete from t_hot_search where id=?", id);
        if (deleted == 0) {
            throw new BizException(40401, "热搜词不存在", HttpStatus.NOT_FOUND);
        }
    }

    @Transactional
    public void sort(long id, String direction) {
        Row current = loadRow(id);

        Row neighbor;
        if ("up".equalsIgnoreCase(direction)) {
            neighbor = findNeighborUp(current.sortOrder);
        } else if ("down".equalsIgnoreCase(direction)) {
            neighbor = findNeighborDown(current.sortOrder);
        } else {
            throw new BizException(40003, "direction 无效", HttpStatus.BAD_REQUEST);
        }

        if (neighbor == null) {
            return;
        }

        jdbcTemplate.update("update t_hot_search set sort_order=? where id=?", neighbor.sortOrder, current.id);
        jdbcTemplate.update("update t_hot_search set sort_order=? where id=?", current.sortOrder, neighbor.id);
    }

    @Transactional
    public List<HotSearchPublishedItem> publish() {
        List<String> keywords = jdbcTemplate.query(
                "select keyword from t_hot_search where status=1 order by sort_order asc",
                (rs, rowNum) -> rs.getString("keyword")
        );

        List<HotSearchPublishedItem> items = new ArrayList<>(keywords.size());
        int rank = 1;
        for (String kw : keywords) {
            HotSearchPublishedItem item = new HotSearchPublishedItem();
            item.setRank(rank++);
            item.setKeyword(kw);
            items.add(item);
        }

        String json;
        try {
            json = objectMapper.writeValueAsString(items);
        } catch (JsonProcessingException e) {
            throw new BizException(50020, "发布失败", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        redisTemplate.opsForValue().set(REDIS_PUBLISHED, json, Duration.ofDays(7));
        return items;
    }

    public List<HotSearchPublishedItem> publishedForUser() {
        String json = redisTemplate.opsForValue().get(REDIS_PUBLISHED);
        if (json != null && !json.isBlank()) {
            try {
                return objectMapper.readValue(json, new TypeReference<List<HotSearchPublishedItem>>() {
                });
            } catch (Exception ignored) {
            }
        }

        List<String> keywords = jdbcTemplate.query(
                "select keyword from t_hot_search where status=1 order by sort_order asc",
                (rs, rowNum) -> rs.getString("keyword")
        );
        List<HotSearchPublishedItem> items = new ArrayList<>(keywords.size());
        int rank = 1;
        for (String kw : keywords) {
            HotSearchPublishedItem item = new HotSearchPublishedItem();
            item.setRank(rank++);
            item.setKeyword(kw);
            items.add(item);
        }
        return items;
    }

    public void aggregate(LocalDate today) {
        aggregateTo(today, 7, REDIS_7D);
        aggregateTo(today, 30, REDIS_30D);

        String expireKey = dailyKey(today.minusDays(31));
        redisTemplate.delete(expireKey);
    }

    @Transactional
    public SyncHotSearchResponse syncTodayToMysql() {
        LocalDate today = LocalDate.now();
        build7dKeyForSync(today);
        Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet().rangeWithScores(REDIS_7D_SYNC, 0, -1);

        long total = tuples == null ? 0 : tuples.size();
        long updated = 0;
        long candidateNew = 0;
        Set<String> currentKeywords = new HashSet<>();

        if (tuples != null) {
            for (ZSetOperations.TypedTuple<String> t : tuples) {
                if (t == null || t.getValue() == null) {
                    continue;
                }
                Double score = t.getScore();
                long cnt = score == null ? 0L : score.longValue();
                String keyword = t.getValue().trim();
                if (keyword.isBlank()) {
                    continue;
                }
                currentKeywords.add(keyword);

                try {
                    int affect = jdbcTemplate.update(
                            "update t_hot_search_candidate set hit_count=? where keyword=?",
                            cnt,
                            keyword
                    );
                    if (affect > 0) {
                        updated += affect;
                        continue;
                    }

                    Integer inHotSearch = jdbcTemplate.query(
                            "select status from t_hot_search where keyword=? limit 1",
                            (rs, rowNum) -> rs.getInt("status"),
                            keyword
                    ).stream().findFirst().orElse(null);

                    if (inHotSearch != null && inHotSearch == 1) {
                        jdbcTemplate.update(
                                "insert into t_hot_search_candidate(keyword,hit_count,suggested_target,similarity,status,merged_to) values(?,?,null,null,1,null)",
                                keyword,
                                cnt
                        );
                        candidateNew++;
                        continue;
                    }

                    SimilarResult sim = findMostSimilar(keyword);
                    jdbcTemplate.update(
                            "insert into t_hot_search_candidate(keyword,hit_count,suggested_target,similarity,status,merged_to) values(?,?,?,?,0,null)",
                            keyword,
                            cnt,
                            sim == null ? null : sim.target,
                            sim == null ? null : sim.score
                    );
                    candidateNew++;
                } catch (DuplicateKeyException ignored) {
                    int affect = jdbcTemplate.update(
                            "update t_hot_search_candidate set hit_count=? where keyword=?",
                            cnt,
                            keyword
                    );
                    updated += Math.max(0, affect);
                }
            }
        }

        deleteExpiredCandidates(currentKeywords);

        redisTemplate.delete(REDIS_PUBLISHED);
        redisTemplate.delete(REDIS_PUBLISHED_LEGACY);

        SyncHotSearchResponse resp = new SyncHotSearchResponse();
        resp.setRedisKey(REDIS_7D_SYNC);
        resp.setTotalKeywords(total);
        resp.setUpdatedRows(updated);
        resp.setCandidateNew(candidateNew);
        return resp;
    }

    private void build7dKeyForSync(LocalDate today) {
        List<String> keys = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            keys.add(dailyKey(today.minusDays(i)));
        }
        if (keys.isEmpty()) {
            return;
        }

        String first = keys.get(0);
        List<String> rest = keys.subList(1, keys.size());
        redisTemplate.delete(REDIS_7D_SYNC);
        redisTemplate.opsForZSet().unionAndStore(first, rest, REDIS_7D_SYNC);
        redisTemplate.expire(REDIS_7D_SYNC, Duration.ofHours(2));
    }

    private void deleteExpiredCandidates(Set<String> currentKeywords) {
        List<CandidateKeywordRow> candidates = jdbcTemplate.query(
                "select id,keyword from t_hot_search_candidate where status in (0,3)",
                (rs, rowNum) -> {
                    CandidateKeywordRow r = new CandidateKeywordRow();
                    r.id = rs.getLong("id");
                    r.keyword = rs.getString("keyword");
                    return r;
                }
        );
        if (candidates.isEmpty()) {
            return;
        }

        List<Object[]> args = new ArrayList<>();
        for (CandidateKeywordRow r : candidates) {
            String kw = r.keyword == null ? "" : r.keyword.trim();
            if (kw.isBlank()) {
                args.add(new Object[]{r.id});
                continue;
            }
            if (!currentKeywords.contains(kw)) {
                args.add(new Object[]{r.id});
            }
        }
        if (!args.isEmpty()) {
            jdbcTemplate.batchUpdate("delete from t_hot_search_candidate where id=?", args);
        }
    }

    private static final class CandidateKeywordRow {
        private long id;
        private String keyword;
    }

    public AdminHotSearchCandidateListResponse listCandidates(Integer status, int page, int size) {
        if (status != null && (status < 0 || status > 3)) {
            throw new BizException(40003, "status 无效", HttpStatus.BAD_REQUEST);
        }
        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        int offset = safePage * safeSize;

        String where = "";
        Object[] countArgs;
        if (status != null) {
            where = " where status=? ";
            countArgs = new Object[]{status};
        } else {
            countArgs = new Object[]{};
        }

        Long total = jdbcTemplate.queryForObject(
                "select count(*) from t_hot_search_candidate " + where,
                Long.class,
                countArgs
        );

        Object[] listArgs;
        if (status != null) {
            listArgs = new Object[]{status, safeSize, offset};
        } else {
            listArgs = new Object[]{safeSize, offset};
        }

        List<AdminHotSearchCandidateItem> items = jdbcTemplate.query(
                "select id,keyword,hit_count,suggested_target,similarity,status,merged_to,created_at " +
                        "from t_hot_search_candidate " +
                        where +
                        " order by created_at desc limit ? offset ?",
                (rs, rowNum) -> {
                    AdminHotSearchCandidateItem item = new AdminHotSearchCandidateItem();
                    item.setId(rs.getLong("id"));
                    item.setKeyword(rs.getString("keyword"));
                    item.setHitCount(rs.getLong("hit_count"));
                    item.setSuggestedTarget(rs.getString("suggested_target"));
                    Object sim = rs.getObject("similarity");
                    item.setSimilarity(sim == null ? null : rs.getInt("similarity"));
                    item.setStatus(rs.getInt("status"));
                    item.setMergedTo(rs.getString("merged_to"));
                    item.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    return item;
                },
                listArgs
        );

        return new AdminHotSearchCandidateListResponse(items, total == null ? 0 : total);
    }

    @Transactional
    public void adoptCandidate(long id) {
        CandidateRow c = loadCandidatePending(id);
        Integer maxSort = jdbcTemplate.queryForObject("select max(sort_order) from t_hot_search", Integer.class);
        int sortOrder = (maxSort == null ? 0 : maxSort) + 100;
        try {
            jdbcTemplate.update(
                    "insert into t_hot_search(keyword,sort_order,status,hit_count) values(?,?,1,?)",
                    c.keyword,
                    sortOrder,
                    c.hitCount
            );
        } catch (DuplicateKeyException e) {
            throw new BizException(40011, "该热搜词已存在", HttpStatus.BAD_REQUEST);
        }
        jdbcTemplate.update("update t_hot_search_candidate set status=1, merged_to=null where id=?", id);
        redisTemplate.delete(REDIS_PUBLISHED);
        redisTemplate.delete(REDIS_PUBLISHED_LEGACY);
    }

    @Transactional
    public void mergeCandidate(long id, String targetKeyword) {
        if (targetKeyword == null || targetKeyword.isBlank()) {
            throw new BizException(40003, "targetKeyword 不能为空", HttpStatus.BAD_REQUEST);
        }
        String target = targetKeyword.trim();

        CandidateRow c = loadCandidatePending(id);

        Integer targetStatus = jdbcTemplate.query(
                "select status from t_hot_search where keyword=? limit 1",
                (rs, rowNum) -> rs.getInt("status"),
                target
        ).stream().findFirst().orElse(null);
        if (targetStatus == null || targetStatus != 1) {
            throw new BizException(40003, "targetKeyword 无效", HttpStatus.BAD_REQUEST);
        }

        jdbcTemplate.update(
                "update t_hot_search set hit_count=hit_count+? where keyword=? and status=1",
                c.hitCount,
                target
        );
        jdbcTemplate.update("update t_hot_search_candidate set status=2, merged_to=? where id=?", target, id);
        redisTemplate.delete(REDIS_PUBLISHED);
        redisTemplate.delete(REDIS_PUBLISHED_LEGACY);
    }

    @Transactional
    public void ignoreCandidate(long id) {
        int updated = jdbcTemplate.update("update t_hot_search_candidate set status=3, merged_to=null where id=? and status=0", id);
        if (updated == 0) {
            Long cnt = jdbcTemplate.queryForObject("select count(*) from t_hot_search_candidate where id=?", Long.class, id);
            if (cnt == null || cnt == 0) {
                throw new BizException(40401, "候选词不存在", HttpStatus.NOT_FOUND);
            }
            throw new BizException(40010, "候选词已处理", HttpStatus.BAD_REQUEST);
        }
    }

    private CandidateRow loadCandidatePending(long id) {
        List<CandidateRow> rows = jdbcTemplate.query(
                "select id,keyword,hit_count,status from t_hot_search_candidate where id=?",
                (rs, rowNum) -> {
                    CandidateRow r = new CandidateRow();
                    r.id = rs.getLong("id");
                    r.keyword = rs.getString("keyword");
                    r.hitCount = rs.getLong("hit_count");
                    r.status = rs.getInt("status");
                    return r;
                },
                id
        );
        if (rows.isEmpty()) {
            throw new BizException(40401, "候选词不存在", HttpStatus.NOT_FOUND);
        }
        CandidateRow c = rows.get(0);
        if (c.status != 0) {
            throw new BizException(40010, "候选词已处理", HttpStatus.BAD_REQUEST);
        }
        return c;
    }

    private SimilarResult findMostSimilar(String keyword) {
        List<String> all = jdbcTemplate.query(
                "select keyword from t_hot_search where status=1",
                (rs, rowNum) -> rs.getString("keyword")
        );
        SimilarResult best = null;
        for (String target : all) {
            if (target == null || target.isBlank()) {
                continue;
            }
            int score;
            if (keyword.contains(target) || target.contains(keyword)) {
                score = 90 + Math.min(keyword.length(), target.length()) * 2;
            } else {
                int distance = levenshtein(keyword, target);
                int maxLen = Math.max(keyword.length(), target.length());
                score = maxLen == 0 ? 0 : (int) ((1D - (double) distance / (double) maxLen) * 100D);
            }
            score = Math.max(0, Math.min(score, 100));
            if (best == null || score > best.score) {
                best = new SimilarResult(target, score);
            }
        }
        return best != null && best.score >= 60 ? best : null;
    }

    private int levenshtein(String a, String b) {
        int n = a.length();
        int m = b.length();
        int[][] dp = new int[n + 1][m + 1];
        for (int i = 0; i <= n; i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= m; j++) {
            dp[0][j] = j;
        }
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int cost = (a.charAt(i - 1) == b.charAt(j - 1)) ? 0 : 1;
                int v1 = dp[i - 1][j] + 1;
                int v2 = dp[i][j - 1] + 1;
                int v3 = dp[i - 1][j - 1] + cost;
                dp[i][j] = Math.min(Math.min(v1, v2), v3);
            }
        }
        return dp[n][m];
    }

    private static final class SimilarResult {
        private final String target;
        private final int score;

        private SimilarResult(String target, int score) {
            this.target = target;
            this.score = score;
        }
    }

    private static final class CandidateRow {
        private long id;
        private String keyword;
        private long hitCount;
        private int status;
    }

    private void aggregateTo(LocalDate today, int days, String destKey) {
        List<String> keys = new ArrayList<>(days);
        for (int i = 0; i < days; i++) {
            keys.add(dailyKey(today.minusDays(i)));
        }
        if (keys.isEmpty()) {
            return;
        }

        String first = keys.get(0);
        List<String> rest = keys.subList(1, keys.size());

        redisTemplate.delete(destKey);
        redisTemplate.opsForZSet().unionAndStore(first, rest, destKey);
    }

    private String dailyKey(LocalDate date) {
        return REDIS_DAILY_PREFIX + date.format(DAY_FMT);
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            throw new BizException(40003, "keyword 不能为空", HttpStatus.BAD_REQUEST);
        }
        String kw = keyword.trim();
        if (kw.isBlank()) {
            throw new BizException(40003, "keyword 不能为空", HttpStatus.BAD_REQUEST);
        }
        if (kw.length() > 64) {
            throw new BizException(40003, "keyword 过长", HttpStatus.BAD_REQUEST);
        }
        return kw;
    }

    private Row loadRow(long id) {
        List<Row> rows = jdbcTemplate.query(
                "select id,sort_order,status from t_hot_search where id=?",
                (rs, rowNum) -> {
                    Row r = new Row();
                    r.id = rs.getLong("id");
                    r.sortOrder = rs.getInt("sort_order");
                    r.status = rs.getInt("status");
                    return r;
                },
                id
        );
        if (rows.isEmpty()) {
            throw new BizException(40401, "热搜词不存在", HttpStatus.NOT_FOUND);
        }
        return rows.get(0);
    }

    private Row findNeighborUp(int sortOrder) {
        List<Row> rows = jdbcTemplate.query(
                "select id,sort_order,status from t_hot_search where sort_order < ? order by sort_order desc limit 1",
                (rs, rowNum) -> {
                    Row r = new Row();
                    r.id = rs.getLong("id");
                    r.sortOrder = rs.getInt("sort_order");
                    r.status = rs.getInt("status");
                    return r;
                },
                sortOrder
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    private Row findNeighborDown(int sortOrder) {
        List<Row> rows = jdbcTemplate.query(
                "select id,sort_order,status from t_hot_search where sort_order > ? order by sort_order asc limit 1",
                (rs, rowNum) -> {
                    Row r = new Row();
                    r.id = rs.getLong("id");
                    r.sortOrder = rs.getInt("sort_order");
                    r.status = rs.getInt("status");
                    return r;
                },
                sortOrder
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    private static final class Row {
        private long id;
        private int sortOrder;
        private int status;
    }
}
