package com.trade.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trade.common.BizException;
import com.trade.common.ExcelSchema;
import com.trade.common.ExcelSchema.Column;
import com.trade.common.ExcelUtil;
import com.trade.common.ImportResult;
import com.trade.common.PageResult;
import com.trade.entity.Customer;
import com.trade.entity.Goods;
import com.trade.entity.Inbound;
import com.trade.entity.Sales;
import com.trade.storage.RecordStore;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 统一业务服务：四类单据共用同一套 CRUD、筛选、Excel 导入导出逻辑。
 */
@Service
public class DataService {
    private final Map<String, Handler<Object>> handlers = new LinkedHashMap<>();

    @SuppressWarnings("unchecked")
    public DataService(ObjectMapper mapper,
                       RecordStore<Customer> customerStore, ExcelSchema<Customer> customerSchema,
                       RecordStore<Goods> goodsStore, ExcelSchema<Goods> goodsSchema,
                       RecordStore<Inbound> inboundStore, ExcelSchema<Inbound> inboundSchema,
                       RecordStore<Sales> salesStore, ExcelSchema<Sales> salesSchema) {
        put("customers", customerStore, customerSchema, mapper,
                new HashSet<>(Arrays.asList("keyword", "gender", "level")), "name");
        put("goods", goodsStore, goodsSchema, mapper,
                new HashSet<>(Arrays.asList("keyword", "category", "subCategory")), "name");
        put("inbound", inboundStore, inboundSchema, mapper,
                new HashSet<>(Arrays.asList("keyword", "dateFrom", "dateTo", "vessel", "goodsName")), null);
        put("sales", salesStore, salesSchema, mapper,
                new HashSet<>(Arrays.asList("keyword", "customerName", "goodsName", "paid", "dateFrom", "dateTo")), null);
    }

    @SuppressWarnings("unchecked")
    private <T> void put(String resource, RecordStore<T> store, ExcelSchema<T> schema,
                         ObjectMapper mapper, Set<String> filters, String uniqueField) {
        handlers.put(resource, (Handler<Object>) (Handler<?>) new Handler<>(store, schema, mapper, filters, uniqueField));
    }

    public Map<String, Object> meta() {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Handler<Object>> entry : handlers.entrySet()) {
            Handler<Object> h = entry.getValue();
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("resource", entry.getKey());
            item.put("label", h.schema.getLabel());
            item.put("sheetName", h.schema.getSheetName());
            List<Map<String, Object>> cols = new ArrayList<>();
            for (Column<Object> c : h.schema.getColumns()) {
                Map<String, Object> col = new LinkedHashMap<>();
                col.put("field", c.getField());
                col.put("title", c.getTitle());
                col.put("type", c.getType().name());
                col.put("required", c.isRequired());
                col.put("placeholder", c.getPlaceholder());
                cols.add(col);
            }
            item.put("columns", cols);
            item.put("filters", h.filterFields);
            result.put(entry.getKey(), item);
        }
        return result;
    }

    public PageResult<Object> page(String resource, Map<String, Object> raw) {
        Handler<Object> h = handler(resource);
        Map<String, Object> q = normalize(raw, h.filterFields);
        int page = intParam(raw.get("page"), 1, 1, Integer.MAX_VALUE);
        int size = intParam(raw.get("size"), 20, 1, 200);
        long total = h.store.count(q);
        Map<String, Object> pageQuery = new HashMap<>(q);
        pageQuery.put("offset", (page - 1) * size);
        pageQuery.put("size", size);
        return new PageResult<>(h.store.list(pageQuery), total, page, size);
    }

    public Object get(String resource, Long id) {
        Handler<Object> h = handler(resource);
        Object entity = h.store.getById(id);
        if (entity == null) throw new BizException("记录不存在，ID=" + id);
        return entity;
    }

    public Object create(String resource, Map<String, Object> body) {
        Handler<Object> h = handler(resource);
        Object entity = h.convert(body);
        h.prepare(entity, null);
        return h.store.insert(entity);
    }

    public Object update(String resource, Long id, Map<String, Object> body) {
        Handler<Object> h = handler(resource);
        Object entity = h.convert(body);
        h.prepare(entity, id);
        return h.store.update(id, entity);
    }

    public void delete(String resource, Long id) {
        handler(resource).store.delete(id);
    }

    public byte[] exportExcel(String resource, Map<String, Object> raw) throws Exception {
        Handler<Object> h = handler(resource);
        Map<String, Object> q = normalize(raw, h.filterFields);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExcelUtil.write(h.schema, h.store.list(q), out);
        return out.toByteArray();
    }

    public byte[] template(String resource) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExcelUtil.template(handler(resource).schema, out);
        return out.toByteArray();
    }

    public ImportResult importExcel(String resource, InputStream in) throws Exception {
        Handler<Object> h = handler(resource);
        ExcelUtil.ParseResult<Object> parsed = ExcelUtil.read(h.schema, in);
        ImportResult result = new ImportResult();
        result.getErrors().addAll(parsed.getErrors());
        result.setFailed(parsed.getErrors().size());
        for (ExcelUtil.ParsedRow<Object> row : parsed.getRows()) {
            try {
                h.prepare(row.getEntity(), row.getId());
                if (row.getId() != null && h.store.getById(row.getId()) != null) {
                    h.schema.getIdSetter().accept(row.getEntity(), row.getId());
                    h.store.update(row.getId(), row.getEntity());
                    result.setUpdated(result.getUpdated() + 1);
                } else {
                    h.store.insert(row.getEntity());
                    result.setInserted(result.getInserted() + 1);
                }
            } catch (Exception e) {
                result.setFailed(result.getFailed() + 1);
                result.getErrors().add("第 " + row.getRowNumber() + " 行：" + e.getMessage());
            }
        }
        return result;
    }

    private Handler<Object> handler(String resource) {
        Handler<Object> h = handlers.get(resource);
        if (h == null) throw new BizException("未知的资源类型：" + resource);
        return h;
    }

    private static Map<String, Object> normalize(Map<String, Object> raw, Set<String> allowed) {
        Map<String, Object> q = new HashMap<>();
        if (raw == null) return q;
        for (Map.Entry<String, Object> e : raw.entrySet()) {
            String key = e.getKey();
            Object val = e.getValue();
            if (!allowed.contains(key) || val == null) continue;
            String s = val.toString().trim();
            if (s.isEmpty()) continue;
            if ("dateFrom".equals(key) || "dateTo".equals(key)) {
                try {
                    q.put(key, LocalDate.parse(s));
                } catch (Exception ex) {
                    throw new BizException("日期筛选格式无效：" + s + "，应使用 yyyy-MM-dd");
                }
            } else if ("paid".equals(key)) {
                q.put(key, "是".equals(s) || "true".equalsIgnoreCase(s) || "1".equals(s));
            } else {
                q.put(key, s);
            }
        }
        return q;
    }

    private static int intParam(Object v, int defaultValue, int min, int max) {
        if (v == null || v.toString().trim().isEmpty()) return defaultValue;
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(v.toString().trim())));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static class Handler<T> {
        final RecordStore<T> store;
        final ExcelSchema<T> schema;
        final ObjectMapper mapper;
        final Set<String> filterFields;
        final String uniqueField;

        Handler(RecordStore<T> store, ExcelSchema<T> schema, ObjectMapper mapper,
                Set<String> filterFields, String uniqueField) {
            this.store = store;
            this.schema = schema;
            this.mapper = mapper;
            this.filterFields = filterFields;
            this.uniqueField = uniqueField;
        }

        T convert(Map<String, Object> body) {
            T entity = mapper.convertValue(body, schema.getEntityClass());
            schema.getIdSetter().accept(entity, null);
            return entity;
        }

        void prepare(T entity, Long currentId) {
            schema.getNormalizer().accept(entity);
            List<String> errors = schema.validate(entity);
            if (!errors.isEmpty()) throw new BizException(String.join("；", errors));
            if (uniqueField != null) {
                for (Column<T> col : schema.getColumns()) {
                    if (col.getField().equals(uniqueField)) {
                        Object value = col.getGetter().apply(entity);
                        for (T existing : store.list(Collections.emptyMap())) {
                            Long existingId = schema.getIdGetter().apply(existing);
                            if (currentId != null && currentId.equals(existingId)) continue;
                            if (value != null && value.equals(col.getGetter().apply(existing))) {
                                throw new BizException(schema.getLabel().replace("管理", "") + "「" + value + "」已存在");
                            }
                        }
                        break;
                    }
                }
            }
        }
    }
}
