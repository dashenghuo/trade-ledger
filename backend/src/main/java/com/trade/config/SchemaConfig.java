package com.trade.config;

import com.trade.common.ExcelSchema;
import com.trade.common.ExcelSchema.Column;
import com.trade.common.ExcelSchema.ValueType;
import com.trade.entity.Customer;
import com.trade.entity.Goods;
import com.trade.entity.Inbound;
import com.trade.entity.Sales;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * 四张表的统一列定义：用于页面元信息、Excel 导入导出、模板下载及 Excel 文件存储。
 */
@Configuration
public class SchemaConfig {

    private static final List<Column<Customer>> CUSTOMER_COLS = Arrays.asList(
            col("name", "客户名字", ValueType.STRING, true, Customer::getName, Customer::setName, "张三"),
            col("contact", "联系方式", ValueType.STRING, false, Customer::getContact, Customer::setContact, "13800138000"),
            col("wechat", "微信号", ValueType.STRING, false, Customer::getWechat, Customer::setWechat, "zhangsan_wx"),
            col("gender", "性别", ValueType.STRING, false, Customer::getGender, Customer::setGender, "男"),
            col("level", "客户级别", ValueType.STRING, false, Customer::getLevel, Customer::setLevel, "VIP"),
            col("remark", "备注", ValueType.STRING, false, Customer::getRemark, Customer::setRemark, "长期合作"));

    private static final List<Column<Goods>> GOODS_COLS = Arrays.asList(
            col("category", "商品大类", ValueType.STRING, true, Goods::getCategory, Goods::setCategory, "海鲜"),
            col("subCategory", "商品细类", ValueType.STRING, false, Goods::getSubCategory, Goods::setSubCategory, "冻品"),
            col("name", "商品名称", ValueType.STRING, true, Goods::getName, Goods::setName, "冷冻带鱼"));

    private static final List<Column<Inbound>> INBOUND_COLS = Arrays.asList(
            col("date", "日期", ValueType.DATE, true, Inbound::getDate, Inbound::setDate, "2026-12-01"),
            col("vessel", "所属船只", ValueType.STRING, false, Inbound::getVessel, Inbound::setVessel, "浙渔001"),
            col("goodsName", "商品名称", ValueType.STRING, true, Inbound::getGoodsName, Inbound::setGoodsName, "冷冻带鱼"),
            col("quantity", "数量", ValueType.NUMBER, false, Inbound::getQuantity, Inbound::setQuantity, "100"),
            col("unitPrice", "单价", ValueType.NUMBER, false, Inbound::getUnitPrice, Inbound::setUnitPrice, "25.50"),
            col("amount", "金额", ValueType.NUMBER, false, Inbound::getAmount, Inbound::setAmount, "2550.00"),
            col("settledAmount", "结账金额", ValueType.NUMBER, false, Inbound::getSettledAmount, Inbound::setSettledAmount, "2550.00"),
            col("remark", "备注", ValueType.STRING, false, Inbound::getRemark, Inbound::setRemark, "冷库A区"));

    private static final List<Column<Sales>> SALES_COLS = Arrays.asList(
            col("customerName", "客户名字", ValueType.STRING, true, Sales::getCustomerName, Sales::setCustomerName, "张三"),
            col("goodsName", "商品名称", ValueType.STRING, true, Sales::getGoodsName, Sales::setGoodsName, "冷冻带鱼"),
            col("quantity", "数量", ValueType.NUMBER, false, Sales::getQuantity, Sales::setQuantity, "20"),
            col("document", "单据", ValueType.STRING, false, Sales::getDocument, Sales::setDocument, "XS-20261201-001"),
            col("amount", "金额", ValueType.NUMBER, false, Sales::getAmount, Sales::setAmount, "680.00"),
            col("paid", "是否付款", ValueType.BOOLEAN, false, Sales::getPaid, Sales::setPaid, "是"),
            col("paymentDate", "付款日期", ValueType.DATE, false, Sales::getPaymentDate, Sales::setPaymentDate, "2026-12-01"),
            col("remark", "备注", ValueType.STRING, false, Sales::getRemark, Sales::setRemark, "现结"));

    @Bean
    public ExcelSchema<Customer> customerSchema() {
        return ExcelSchema.<Customer>builder()
                .resource("customers").label("客户管理").sheetName("客户")
                .entityClass(Customer.class).supplier(Customer::new)
                .idGetter(Customer::getId).idSetter(Customer::setId)
                .columns(CUSTOMER_COLS)
                .normalizer(e -> trimStrings(CUSTOMER_COLS, e))
                .build();
    }

    @Bean
    public ExcelSchema<Goods> goodsSchema() {
        return ExcelSchema.<Goods>builder()
                .resource("goods").label("商品货物管理").sheetName("商品货物")
                .entityClass(Goods.class).supplier(Goods::new)
                .idGetter(Goods::getId).idSetter(Goods::setId)
                .columns(GOODS_COLS)
                .normalizer(e -> trimStrings(GOODS_COLS, e))
                .build();
    }

    @Bean
    public ExcelSchema<Inbound> inboundSchema() {
        return ExcelSchema.<Inbound>builder()
                .resource("inbound").label("入库明细管理").sheetName("入库明细")
                .entityClass(Inbound.class).supplier(Inbound::new)
                .idGetter(Inbound::getId).idSetter(Inbound::setId)
                .columns(INBOUND_COLS)
                .normalizer(e -> {
                    trimStrings(INBOUND_COLS, e);
                    if (e.getQuantity() != null && e.getUnitPrice() != null && e.getAmount() == null) {
                        e.setAmount(e.getQuantity().multiply(e.getUnitPrice()).setScale(2, RoundingMode.HALF_UP));
                    }
                    if (e.getSettledAmount() == null) e.setSettledAmount(e.getAmount());
                })
                .customValidator(e -> firstError(
                        nonNegative("数量", e.getQuantity()),
                        nonNegative("单价", e.getUnitPrice()),
                        nonNegative("金额", e.getAmount()),
                        nonNegative("结账金额", e.getSettledAmount())))
                .dateField("date")
                .comparator(Comparator
                        .comparing(Inbound::getDate, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Inbound::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .build();
    }

    @Bean
    public ExcelSchema<Sales> salesSchema() {
        return ExcelSchema.<Sales>builder()
                .resource("sales").label("销售明细管理").sheetName("销售明细")
                .entityClass(Sales.class).supplier(Sales::new)
                .idGetter(Sales::getId).idSetter(Sales::setId)
                .columns(SALES_COLS)
                .normalizer(e -> {
                    trimStrings(SALES_COLS, e);
                    boolean paid = Boolean.TRUE.equals(e.getPaid());
                    e.setPaid(paid);
                    if (paid && e.getPaymentDate() == null) e.setPaymentDate(LocalDate.now());
                    if (!paid) e.setPaymentDate(null);
                })
                .customValidator(e -> firstError(
                        nonNegative("数量", e.getQuantity()),
                        nonNegative("金额", e.getAmount())))
                .dateField("paymentDate")
                .build();
    }

    @SuppressWarnings("unchecked")
    private static <T, V> Column<T> col(String field, String title, ValueType type, boolean required,
                                        Function<T, V> getter, BiConsumer<T, V> setter, String placeholder) {
        return new Column<>(field, title, type, required, getter::apply,
                (entity, value) -> setter.accept(entity, (V) value), placeholder);
    }

    private static <T> void trimStrings(List<Column<T>> columns, T entity) {
        for (Column<T> col : columns) {
            if (col.getType() == ValueType.STRING) {
                Object v = col.getGetter().apply(entity);
                if (v instanceof String) {
                    String s = ((String) v).trim();
                    col.getSetter().accept(entity, s.isEmpty() ? null : s);
                }
            }
        }
    }

    private static String nonNegative(String label, BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) < 0 ? label + "不能为负数" : null;
    }

    private static String firstError(String... errors) {
        for (String e : errors) if (e != null) return e;
        return null;
    }
}
