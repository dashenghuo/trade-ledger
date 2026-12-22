package com.trade.storage;

import com.trade.common.BizException;
import com.trade.common.ExcelSchema;
import com.trade.common.ExcelSchema.Column;
import com.trade.common.ExcelUtil;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 基于 Apache POI 的 Excel 文件存储实现，与 MyBatis 实现共用 RecordStore 接口。
 * 通过 application-excel.properties 切换启用，无需安装数据库。
 */
public class ExcelRecordStore<T> implements RecordStore<T> {
    private final Path filePath;
    private final ExcelSchema<T> schema;

    public ExcelRecordStore(Path filePath, ExcelSchema<T> schema) {
        this.filePath = filePath;
        this.schema = schema;
    }

    @Override
    public synchronized List<T> list(Map<String, Object> query) {
        List<T> all = load();
        List<T> filtered = new ArrayList<>();
        for (T entity : all) {
            if (matches(entity, query)) filtered.add(entity);
        }
        Comparator<T> cmp = schema.getComparator() != null
                ? schema.getComparator()
                : Comparator.comparing(schema.getIdGetter(), Comparator.nullsLast(Comparator.reverseOrder()));
        filtered.sort(cmp);
        Object offset = query.get("offset");
        Object size = query.get("size");
        if (offset instanceof Number && size instanceof Number) {
            int from = Math.min(filtered.size(), Math.max(0, ((Number) offset).intValue()));
            int to = Math.min(filtered.size(), from + Math.max(0, ((Number) size).intValue()));
            return new ArrayList<>(filtered.subList(from, to));
        }
        return filtered;
    }

    @Override
    public int count(Map<String, Object> query) {
        return list(query).size();
    }

    @Override
    public synchronized T getById(Long id) {
        for (T entity : load()) {
            if (id.equals(schema.getIdGetter().apply(entity))) return entity;
        }
        return null;
    }

    @Override
    public synchronized T insert(T entity) {
        List<T> all = load();
        long max = 0;
        for (T e : all) {
            Long id = schema.getIdGetter().apply(e);
            if (id != null && id > max) max = id;
        }
        schema.getIdSetter().accept(entity, max + 1);
        all.add(entity);
        save(all);
        return entity;
    }

    @Override
    public synchronized T update(Long id, T entity) {
        List<T> all = load();
        boolean found = false;
        for (int i = 0; i < all.size(); i++) {
            if (id.equals(schema.getIdGetter().apply(all.get(i)))) {
                schema.getIdSetter().accept(entity, id);
                all.set(i, entity);
                found = true;
                break;
            }
        }
        if (!found) throw new BizException("记录不存在，ID=" + id);
        save(all);
        return entity;
    }

    @Override
    public synchronized void delete(Long id) {
        List<T> all = load();
        boolean removed = all.removeIf(e -> id.equals(schema.getIdGetter().apply(e)));
        if (!removed) throw new BizException("记录不存在，ID=" + id);
        save(all);
    }

    @Override
    public synchronized void batchInsert(List<T> entities) {
        List<T> all = load();
        long max = 0;
        for (T e : all) {
            Long id = schema.getIdGetter().apply(e);
            if (id != null && id > max) max = id;
        }
        for (T e : entities) schema.getIdSetter().accept(e, ++max);
        all.addAll(entities);
        save(all);
    }

    private List<T> load() {
        List<T> result = new ArrayList<>();
        if (!Files.exists(filePath)) return result;
        try (InputStream in = Files.newInputStream(filePath)) {
            for (ExcelUtil.ParsedRow<T> row : ExcelUtil.read(schema, in).getRows()) {
                schema.getIdSetter().accept(row.getEntity(), row.getId());
                result.add(row.getEntity());
            }
        } catch (Exception e) {
            throw new BizException("读取 Excel 数据文件失败：" + filePath + "（" + e.getMessage() + "）");
        }
        return result;
    }

    private void save(List<T> data) {
        try {
            Path parent = filePath.getParent();
            if (parent != null) Files.createDirectories(parent);
            Path tmp = Files.createTempFile(parent, "trade-", ".xlsx");
            try (OutputStream out = Files.newOutputStream(tmp)) {
                ExcelUtil.write(schema, data, out);
            }
            Files.move(tmp, filePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            throw new BizException("写入 Excel 数据文件失败：" + e.getMessage());
        }
    }

    private boolean matches(T entity, Map<String, Object> query) {
        Object keyword = query.get("keyword");
        if (keyword != null && !keyword.toString().trim().isEmpty()) {
            String kw = keyword.toString().trim().toLowerCase(Locale.ROOT);
            boolean hit = false;
            for (Column<T> col : schema.getColumns()) {
                if (col.getType() != ExcelSchema.ValueType.STRING) continue;
                Object val = col.getGetter().apply(entity);
                if (val != null && val.toString().toLowerCase(Locale.ROOT).contains(kw)) {
                    hit = true;
                    break;
                }
            }
            if (!hit) return false;
        }
        for (Map.Entry<String, Object> entry : query.entrySet()) {
            String key = entry.getKey();
            Object expected = entry.getValue();
            if (expected == null || expected.toString().trim().isEmpty()) continue;
            if ("keyword".equals(key) || "offset".equals(key) || "size".equals(key)) continue;
            if ("dateFrom".equals(key) || "dateTo".equals(key)) {
                String dateField = schema.getDateField();
                if (dateField == null) continue;
                Object actual = valueOfField(entity, dateField);
                LocalDate actualDate = toDate(actual);
                if (actualDate == null) return false;
                if ("dateFrom".equals(key)) {
                    LocalDate from = toDate(expected);
                    if (from != null && actualDate.isBefore(from)) return false;
                } else {
                    LocalDate to = toDate(expected);
                    if (to != null && actualDate.isAfter(to)) return false;
                }
                continue;
            }
            Object actual = valueOfField(entity, key);
            if (actual == null) return false;
            if (expected instanceof Boolean || actual instanceof Boolean) {
                if (!Boolean.valueOf(actual.toString()).equals(Boolean.valueOf(expected.toString()))) return false;
            } else if (!expected.toString().equals(actual.toString())) {
                return false;
            }
        }
        return true;
    }

    private Object valueOfField(T entity, String field) {
        for (Column<T> col : schema.getColumns()) {
            if (col.getField().equals(field)) return col.getGetter().apply(entity);
        }
        return null;
    }

    private LocalDate toDate(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDate) return (LocalDate) v;
        if (v instanceof LocalDateTime) return ((LocalDateTime) v).toLocalDate();
        try {
            return LocalDate.parse(v.toString());
        } catch (Exception e) {
            return null;
        }
    }
}
