package org.example.webback.module.ingredient.service;

import org.example.webback.common.BizException;
import org.example.webback.module.ingredient.dto.AdminIngredientListItem;
import org.example.webback.module.ingredient.dto.AdminIngredientListResponse;
import org.example.webback.module.ingredient.dto.IngredientStatsResponse;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AdminIngredientService {
    private final JdbcTemplate jdbcTemplate;

    public AdminIngredientService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public AdminIngredientListResponse list(Integer page, Integer size, Long categoryId, Integer status, String keyword) {
        int safeSize = Math.max(1, Math.min(size == null ? 10 : size, 100));
        int safePage = Math.max(0, page == null ? 0 : page);
        int offset = safePage * safeSize;

        if (status != null && status != 0 && status != 1) {
            throw new BizException(40003, "status 无效", HttpStatus.BAD_REQUEST);
        }

        StringBuilder where = new StringBuilder(" where 1=1 ");
        List<Object> args = new ArrayList<>();
        if (categoryId != null) {
            where.append(" and i.category_id=? ");
            args.add(categoryId);
        }
        if (status != null) {
            where.append(" and i.status=? ");
            args.add(status);
        }
        if (keyword != null && !keyword.isBlank()) {
            where.append(" and i.name like ? ");
            args.add("%" + normalizeName(keyword) + "%");
        }

        Long total = jdbcTemplate.queryForObject(
                "select count(*) from t_ingredient i " + where,
                Long.class,
                args.toArray()
        );

        List<Object> listArgs = new ArrayList<>(args);
        listArgs.add(safeSize);
        listArgs.add(offset);

        List<AdminIngredientListItem> items = jdbcTemplate.query(
                "select i.id,i.code,i.name,i.category_id,c.name as categoryName,i.status,i.source,i.hit_count,i.created_at,i.updated_at " +
                        "from t_ingredient i join t_ingredient_category c on c.id=i.category_id " +
                        where +
                        " order by i.updated_at desc limit ? offset ?",
                (rs, rowNum) -> {
                    AdminIngredientListItem item = new AdminIngredientListItem();
                    item.setId(rs.getLong("id"));
                    item.setCode(rs.getString("code"));
                    item.setName(rs.getString("name"));
                    item.setCategoryId(rs.getLong("category_id"));
                    item.setCategoryName(rs.getString("categoryName"));
                    item.setStatus(rs.getInt("status"));
                    item.setSource(rs.getInt("source"));
                    item.setHitCount(rs.getLong("hit_count"));
                    item.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    if (rs.getTimestamp("updated_at") != null) {
                        item.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                    }
                    return item;
                },
                listArgs.toArray()
        );

        return new AdminIngredientListResponse(items, total == null ? 0 : total);
    }

    @Transactional
    public AdminIngredientListItem create(String name, Long categoryId) {
        String cleanName = normalizeName(name);
        ensureCategoryExists(categoryId);

        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbcTemplate.update(con -> {
                PreparedStatement ps = con.prepareStatement(
                        "insert into t_ingredient(code,name,category_id,status,source,hit_count) values(?,?,?,1,1,0)",
                        Statement.RETURN_GENERATED_KEYS
                );
                ps.setString(1, "TMP" + UUID.randomUUID().toString().replace("-", "").substring(0, 10));
                ps.setString(2, cleanName);
                ps.setLong(3, categoryId);
                return ps;
            }, keyHolder);
        } catch (DuplicateKeyException e) {
            throw new BizException(40011, "该食材已存在", HttpStatus.BAD_REQUEST);
        }

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new BizException(50020, "创建失败", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        long id = key.longValue();
        String code = "ING" + id;

        try {
            jdbcTemplate.update("update t_ingredient set code=? where id=?", code, id);
        } catch (DuplicateKeyException e) {
            throw new BizException(40011, "该食材已存在", HttpStatus.BAD_REQUEST);
        }

        return getById(id);
    }

    @Transactional
    public AdminIngredientListItem update(long id, String name, Long categoryId) {
        String cleanName = normalizeName(name);
        ensureCategoryExists(categoryId);
        ensureExists(id);

        try {
            int updated = jdbcTemplate.update(
                    "update t_ingredient set name=?, category_id=? where id=?",
                    cleanName,
                    categoryId,
                    id
            );
            if (updated == 0) {
                throw new BizException(40401, "食材不存在", HttpStatus.NOT_FOUND);
            }
        } catch (DuplicateKeyException e) {
            throw new BizException(40011, "该食材已存在", HttpStatus.BAD_REQUEST);
        }

        return getById(id);
    }

    @Transactional
    public void delete(long id) {
        int deleted = jdbcTemplate.update("delete from t_ingredient where id=?", id);
        if (deleted == 0) {
            throw new BizException(40401, "食材不存在", HttpStatus.NOT_FOUND);
        }
    }

    @Transactional
    public AdminIngredientListItem toggle(long id) {
        Integer status = jdbcTemplate.query(
                "select status from t_ingredient where id=?",
                (rs, rowNum) -> rs.getInt("status"),
                id
        ).stream().findFirst().orElse(null);
        if (status == null) {
            throw new BizException(40401, "食材不存在", HttpStatus.NOT_FOUND);
        }
        int newStatus = status == 1 ? 0 : 1;
        int updated = jdbcTemplate.update("update t_ingredient set status=? where id=? and status=?", newStatus, id, status);
        if (updated == 0) {
            throw new BizException(40010, "操作失败，食材状态可能已变化", HttpStatus.BAD_REQUEST);
        }
        return getById(id);
    }

    public IngredientStatsResponse stats() {
        IngredientStatsResponse resp = new IngredientStatsResponse();

        Long total = jdbcTemplate.queryForObject("select count(*) from t_ingredient", Long.class);
        resp.setTotal(total == null ? 0 : total);

        List<IngredientStatsResponse.CategoryCount> categoryCounts = jdbcTemplate.query(
                "select c.id as categoryId,c.name as categoryName,count(i.id) as cnt " +
                        "from t_ingredient_category c " +
                        "left join t_ingredient i on i.category_id=c.id " +
                        "group by c.id,c.name " +
                        "order by c.sort_order asc,c.id asc",
                (rs, rowNum) -> {
                    IngredientStatsResponse.CategoryCount item = new IngredientStatsResponse.CategoryCount();
                    item.setCategoryId(rs.getLong("categoryId"));
                    item.setCategoryName(rs.getString("categoryName"));
                    item.setCount(rs.getLong("cnt"));
                    return item;
                }
        );
        resp.setCategoryCounts(categoryCounts);

        List<IngredientStatsResponse.TopItem> top10 = jdbcTemplate.query(
                "select i.id,i.code,i.name,(i.hit_count + ifnull(u.cnt,0)) as total_hit " +
                        "from t_ingredient i " +
                        "left join (" +
                        "  select adopted_ingredient_id as ingredient_id,sum(hit_count) as cnt " +
                        "  from t_user_ingredient_input " +
                        "  where status=1 and adopted_ingredient_id is not null " +
                        "  group by adopted_ingredient_id" +
                        ") u on u.ingredient_id=i.id " +
                        "order by total_hit desc,i.id desc limit 10",
                (rs, rowNum) -> {
                    IngredientStatsResponse.TopItem item = new IngredientStatsResponse.TopItem();
                    item.setId(rs.getLong("id"));
                    item.setCode(rs.getString("code"));
                    item.setName(rs.getString("name"));
                    item.setHitCount(rs.getLong("total_hit"));
                    return item;
                }
        );
        resp.setTop10(top10);

        return resp;
    }

    private void ensureExists(long id) {
        Long cnt = jdbcTemplate.queryForObject("select count(*) from t_ingredient where id=?", Long.class, id);
        if (cnt == null || cnt == 0) {
            throw new BizException(40401, "食材不存在", HttpStatus.NOT_FOUND);
        }
    }

    private void ensureCategoryExists(Long categoryId) {
        if (categoryId == null) {
            throw new BizException(40003, "categoryId 不能为空", HttpStatus.BAD_REQUEST);
        }
        Long cnt = jdbcTemplate.queryForObject("select count(*) from t_ingredient_category where id=?", Long.class, categoryId);
        if (cnt == null || cnt == 0) {
            throw new BizException(40003, "categoryId 无效", HttpStatus.BAD_REQUEST);
        }
    }

    private AdminIngredientListItem getById(long id) {
        List<AdminIngredientListItem> rows = jdbcTemplate.query(
                "select i.id,i.code,i.name,i.category_id,c.name as categoryName,i.status,i.source,i.hit_count,i.created_at,i.updated_at " +
                        "from t_ingredient i join t_ingredient_category c on c.id=i.category_id where i.id=?",
                (rs, rowNum) -> {
                    AdminIngredientListItem item = new AdminIngredientListItem();
                    item.setId(rs.getLong("id"));
                    item.setCode(rs.getString("code"));
                    item.setName(rs.getString("name"));
                    item.setCategoryId(rs.getLong("category_id"));
                    item.setCategoryName(rs.getString("categoryName"));
                    item.setStatus(rs.getInt("status"));
                    item.setSource(rs.getInt("source"));
                    item.setHitCount(rs.getLong("hit_count"));
                    item.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    if (rs.getTimestamp("updated_at") != null) {
                        item.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                    }
                    return item;
                },
                id
        );
        if (rows.isEmpty()) {
            throw new BizException(40401, "食材不存在", HttpStatus.NOT_FOUND);
        }
        return rows.get(0);
    }

    private static String normalizeName(String name) {
        if (name == null) {
            throw new BizException(40003, "name 不能为空", HttpStatus.BAD_REQUEST);
        }
        String v = name.trim();
        v = v.toLowerCase(Locale.ROOT);
        v = v.replaceAll("[\\p{P}\\s]+", "");
        if (v.isBlank()) {
            throw new BizException(40003, "name 不能为空", HttpStatus.BAD_REQUEST);
        }
        if (v.length() > 32) {
            throw new BizException(40003, "name 过长", HttpStatus.BAD_REQUEST);
        }
        return v;
    }
}
