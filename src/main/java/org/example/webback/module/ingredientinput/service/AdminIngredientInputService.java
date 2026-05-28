package org.example.webback.module.ingredientinput.service;

import org.example.webback.common.BizException;
import org.example.webback.common.PageResponse;
import org.example.webback.module.ingredient.dto.AdminIngredientListItem;
import org.example.webback.module.ingredient.service.AdminIngredientService;
import org.example.webback.module.ingredientinput.dto.AdminIngredientInputDetailResponse;
import org.example.webback.module.ingredientinput.dto.AdminIngredientInputListItem;
import org.example.webback.module.ingredientinput.dto.BatchAdoptIngredientInputItem;
import org.example.webback.module.ingredientinput.dto.BatchAdoptIngredientInputRequest;
import org.example.webback.module.ingredientinput.dto.BatchIgnoreIngredientInputRequest;
import org.example.webback.module.ingredientinput.dto.AdoptIngredientInputRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class AdminIngredientInputService {
    private final JdbcTemplate jdbcTemplate;
    private final AdminIngredientService adminIngredientService;

    public AdminIngredientInputService(JdbcTemplate jdbcTemplate, AdminIngredientService adminIngredientService) {
        this.jdbcTemplate = jdbcTemplate;
        this.adminIngredientService = adminIngredientService;
    }

    public PageResponse<AdminIngredientInputListItem> list(Integer status,
                                                           String keyword,
                                                           int page,
                                                           int size,
                                                           String sort) {
        if (status != null && status != 0 && status != 1 && status != 2) {
            throw new BizException(40003, "status 无效", HttpStatus.BAD_REQUEST);
        }
        int safeSize = Math.max(1, Math.min(size, 100));
        int safePage = Math.max(0, page);
        int offset = safePage * safeSize;

        String orderBy;
        if (sort == null || sort.isBlank() || "hit_count".equalsIgnoreCase(sort) || "hitCount".equalsIgnoreCase(sort)) {
            orderBy = " order by hit_count desc, id desc ";
        } else if ("created_at".equalsIgnoreCase(sort) || "createdAt".equalsIgnoreCase(sort)) {
            orderBy = " order by created_at desc, id desc ";
        } else {
            throw new BizException(40003, "sort 无效", HttpStatus.BAD_REQUEST);
        }

        String where = " where 1=1 ";
        List<Object> args = new ArrayList<>();
        if (status != null) {
            where += " and status=? ";
            args.add(status);
        }
        if (keyword != null && !keyword.trim().isBlank()) {
            where += " and (input_text like ? or normalized_text like ?) ";
            String kw = "%" + keyword.trim() + "%";
            args.add(kw);
            args.add(kw);
        }

        Long total = jdbcTemplate.queryForObject(
                "select count(*) from t_user_ingredient_input " + where,
                Long.class,
                args.toArray()
        );

        List<Object> listArgs = new ArrayList<>(args.size() + 2);
        listArgs.addAll(args);
        listArgs.add(safeSize);
        listArgs.add(offset);

        List<AdminIngredientInputListItem> records = jdbcTemplate.query(
                "select id,input_text,normalized_text,hit_count,status,adopted_ingredient_id,created_at,updated_at " +
                        "from t_user_ingredient_input " +
                        where +
                        orderBy +
                        " limit ? offset ?",
                (rs, rowNum) -> {
                    AdminIngredientInputListItem item = new AdminIngredientInputListItem();
                    item.setId(rs.getLong("id"));
                    item.setInputText(rs.getString("input_text"));
                    item.setNormalizedText(rs.getString("normalized_text"));
                    item.setHitCount(rs.getLong("hit_count"));
                    item.setStatus(rs.getInt("status"));
                    Object adopted = rs.getObject("adopted_ingredient_id");
                    item.setAdoptedIngredientId(adopted == null ? null : ((Number) adopted).longValue());
                    item.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    item.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                    return item;
                },
                listArgs.toArray()
        );

        return new PageResponse<>(total == null ? 0 : total, safePage, safeSize, records);
    }

    public AdminIngredientInputDetailResponse detail(long id) {
        List<AdminIngredientInputDetailResponse> rows = jdbcTemplate.query(
                "select id,input_text,normalized_text,hit_count,status,adopted_ingredient_id,created_at,updated_at " +
                        "from t_user_ingredient_input where id=?",
                (rs, rowNum) -> {
                    AdminIngredientInputDetailResponse resp = new AdminIngredientInputDetailResponse();
                    resp.setId(rs.getLong("id"));
                    resp.setInputText(rs.getString("input_text"));
                    resp.setNormalizedText(rs.getString("normalized_text"));
                    resp.setHitCount(rs.getLong("hit_count"));
                    resp.setStatus(rs.getInt("status"));
                    Object adopted = rs.getObject("adopted_ingredient_id");
                    resp.setAdoptedIngredientId(adopted == null ? null : ((Number) adopted).longValue());
                    resp.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    resp.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
                    return resp;
                },
                id
        );
        if (rows.isEmpty()) {
            throw new BizException(40401, "记录不存在", HttpStatus.NOT_FOUND);
        }
        return rows.get(0);
    }

    @Transactional
    public void ignore(long id) {
        int updated = jdbcTemplate.update(
                "update t_user_ingredient_input set status=2, updated_at=now(3) where id=? and status=0",
                id
        );
        if (updated == 0) {
            Integer current = jdbcTemplate.query(
                    "select status from t_user_ingredient_input where id=?",
                    (rs, rowNum) -> rs.getInt("status"),
                    id
            ).stream().findFirst().orElse(null);
            if (current == null) {
                throw new BizException(40401, "记录不存在", HttpStatus.NOT_FOUND);
            }
            throw new BizException(40010, "记录已处理", HttpStatus.BAD_REQUEST);
        }
    }

    @Transactional
    public void adopt(long id, AdoptIngredientInputRequest request) {
        if (request == null) {
            throw new BizException(40003, "body 不能为空", HttpStatus.BAD_REQUEST);
        }
        long ingredientId = resolveIngredientId(request.getIngredientId(),
                request.getCreateIngredient(),
                request.getName(),
                request.getCategoryId());

        int updated = jdbcTemplate.update(
                "update t_user_ingredient_input set status=1, adopted_ingredient_id=?, updated_at=now(3) where id=? and status=0",
                ingredientId,
                id
        );
        if (updated == 0) {
            Integer current = jdbcTemplate.query(
                    "select status from t_user_ingredient_input where id=?",
                    (rs, rowNum) -> rs.getInt("status"),
                    id
            ).stream().findFirst().orElse(null);
            if (current == null) {
                throw new BizException(40401, "记录不存在", HttpStatus.NOT_FOUND);
            }
            throw new BizException(40010, "记录已处理", HttpStatus.BAD_REQUEST);
        }
    }

    @Transactional
    public void batchIgnore(BatchIgnoreIngredientInputRequest request) {
        if (request == null || request.getIds() == null || request.getIds().isEmpty()) {
            throw new BizException(40003, "ids 不能为空", HttpStatus.BAD_REQUEST);
        }
        for (Long id : request.getIds()) {
            if (id == null) {
                throw new BizException(40003, "id 不能为空", HttpStatus.BAD_REQUEST);
            }
            ignore(id);
        }
    }

    @Transactional
    public void batchAdopt(BatchAdoptIngredientInputRequest request) {
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new BizException(40003, "items 不能为空", HttpStatus.BAD_REQUEST);
        }
        for (BatchAdoptIngredientInputItem item : request.getItems()) {
            if (item == null || item.getId() == null) {
                throw new BizException(40003, "id 不能为空", HttpStatus.BAD_REQUEST);
            }
            long ingredientId = resolveIngredientId(item.getIngredientId(),
                    item.getCreateIngredient(),
                    item.getName(),
                    item.getCategoryId());

            int updated = jdbcTemplate.update(
                    "update t_user_ingredient_input set status=1, adopted_ingredient_id=?, updated_at=now(3) where id=? and status=0",
                    ingredientId,
                    item.getId()
            );
            if (updated == 0) {
                Integer current = jdbcTemplate.query(
                        "select status from t_user_ingredient_input where id=?",
                        (rs, rowNum) -> rs.getInt("status"),
                        item.getId()
                ).stream().findFirst().orElse(null);
                if (current == null) {
                    throw new BizException(40401, "记录不存在", HttpStatus.NOT_FOUND);
                }
                throw new BizException(40010, "记录已处理", HttpStatus.BAD_REQUEST);
            }
        }
    }

    private long resolveIngredientId(Long ingredientId, Boolean createIngredient, String name, Long categoryId) {
        if (ingredientId != null) {
            if (Boolean.TRUE.equals(createIngredient)) {
                throw new BizException(40003, "ingredientId 与 createIngredient 只能二选一", HttpStatus.BAD_REQUEST);
            }
            Long cnt = jdbcTemplate.queryForObject("select count(*) from t_ingredient where id=?", Long.class, ingredientId);
            if (cnt == null || cnt == 0) {
                throw new BizException(40003, "ingredientId 无效", HttpStatus.BAD_REQUEST);
            }
            return ingredientId;
        }
        if (!Boolean.TRUE.equals(createIngredient)) {
            throw new BizException(40003, "ingredientId 或 createIngredient 不能为空", HttpStatus.BAD_REQUEST);
        }
        if (name == null || name.trim().isBlank()) {
            throw new BizException(40003, "name 不能为空", HttpStatus.BAD_REQUEST);
        }
        if (categoryId == null) {
            throw new BizException(40003, "categoryId 不能为空", HttpStatus.BAD_REQUEST);
        }
        AdminIngredientListItem created = adminIngredientService.create(name, categoryId);
        if (created.getId() == null) {
            throw new BizException(50020, "创建食材失败", HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return created.getId();
    }
}
