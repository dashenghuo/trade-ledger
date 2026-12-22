package com.trade.config;

import com.trade.common.ExcelSchema;
import com.trade.entity.Customer;
import com.trade.entity.Goods;
import com.trade.entity.Inbound;
import com.trade.entity.Sales;
import com.trade.mapper.CustomerMapper;
import com.trade.mapper.GoodsMapper;
import com.trade.mapper.InboundMapper;
import com.trade.mapper.SalesMapper;
import com.trade.storage.DbCustomerStore;
import com.trade.storage.DbGoodsStore;
import com.trade.storage.DbInboundStore;
import com.trade.storage.DbSalesStore;
import com.trade.storage.ExcelRecordStore;
import com.trade.storage.RecordStore;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Paths;

/**
 * 存储层切换开关：
 * - app.storage.type=database（默认）：MyBatis + MySQL（或本地 H2 兼容模式）
 * - app.storage.type=excel：Apache POI 读写本地 xlsx 文件，无需数据库
 */
@Configuration
public class StorageConfig {

    @Configuration
    @ConditionalOnProperty(name = "app.storage.type", havingValue = "database", matchIfMissing = true)
    @MapperScan("com.trade.mapper")
    public static class DatabaseStorage {
        @Bean public RecordStore<Customer> customerStore(CustomerMapper m) { return new DbCustomerStore(m); }
        @Bean public RecordStore<Goods> goodsStore(GoodsMapper m) { return new DbGoodsStore(m); }
        @Bean public RecordStore<Inbound> inboundStore(InboundMapper m) { return new DbInboundStore(m); }
        @Bean public RecordStore<Sales> salesStore(SalesMapper m) { return new DbSalesStore(m); }
    }

    @Configuration
    @ConditionalOnProperty(name = "app.storage.type", havingValue = "excel")
    public static class ExcelStorage {
        @Value("${app.storage.excel-dir:./data/excel}") private String dir;

        @Bean public RecordStore<Customer> customerStore(ExcelSchema<Customer> s) {
            return new ExcelRecordStore<>(Paths.get(dir, "customers.xlsx"), s);
        }
        @Bean public RecordStore<Goods> goodsStore(ExcelSchema<Goods> s) {
            return new ExcelRecordStore<>(Paths.get(dir, "goods.xlsx"), s);
        }
        @Bean public RecordStore<Inbound> inboundStore(ExcelSchema<Inbound> s) {
            return new ExcelRecordStore<>(Paths.get(dir, "inbound.xlsx"), s);
        }
        @Bean public RecordStore<Sales> salesStore(ExcelSchema<Sales> s) {
            return new ExcelRecordStore<>(Paths.get(dir, "sales.xlsx"), s);
        }
    }
}
