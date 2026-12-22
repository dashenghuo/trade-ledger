package com.trade.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 一张业务表的列定义。导入导出、模板生成、Excel 文件存储共用同一份定义，
 * 因此更换存储方式时无需改动业务代码。
 */
@Getter
@Builder
@AllArgsConstructor
public class ExcelSchema<T> {
    public enum ValueType { STRING, NUMBER, DATE, DATETIME, BOOLEAN }

    @lombok.Data
    public static class Column<T> {
        private final String field;
        private final String title;
        private final ValueType type;
        private final boolean required;
        private final Function<T, Object> getter;
        private final BiConsumer<T, Object> setter;
        private final String placeholder;

        public Column(String field, String title, ValueType type, boolean required,
                      Function<T, Object> getter, BiConsumer<T, Object> setter, String placeholder) {
            this.field = field;
            this.title = title;
            this.type = type;
            this.required = required;
            this.getter = getter;
            this.setter = setter;
            this.placeholder = placeholder;
        }
    }

    private final String resource;
    private final String label;
    private final String sheetName;
    private final Class<T> entityClass;
    private final Supplier<T> supplier;
    private final Function<T, Long> idGetter;
    private final BiConsumer<T, Long> idSetter;
    private final List<Column<T>> columns;
    private final Consumer<T> normalizer;
    private final Function<T, String> customValidator;
    /** Excel 存储模式下用于日期范围筛选的字段名 */
    private String dateField;
    /** Excel 存储模式下的排序规则 */
    private java.util.Comparator<T> comparator;

    public ExcelSchema<T> withDateField(String dateField) {
        this.dateField = dateField;
        return this;
    }

    public ExcelSchema<T> withComparator(java.util.Comparator<T> comparator) {
        this.comparator = comparator;
        return this;
    }

    public List<String> validate(T entity) {
        List<String> errors = new java.util.ArrayList<>();
        for (Column<T> col : columns) {
            if (col.isRequired()) {
                Object v = col.getGetter().apply(entity);
                boolean empty = v == null;
                if (v instanceof String) empty = ((String) v).trim().isEmpty();
                if (empty) errors.add(col.getTitle() + "不能为空");
            }
        }
        if (customValidator != null) {
            String msg = customValidator.apply(entity);
            if (msg != null) errors.add(msg);
        }
        return errors;
    }
}
