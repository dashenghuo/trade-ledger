package com.trade.storage;

import java.util.List;
import java.util.Map;

/**
 * 统一的数据存储接口。当前默认由 MyBatis + MySQL 实现，
 * 切换为 Excel 文件存储时只需修改配置，业务层无需改动。
 */
public interface RecordStore<T> {
    List<T> list(Map<String, Object> query);
    int count(Map<String, Object> query);
    T getById(Long id);
    T insert(T entity);
    T update(Long id, T entity);
    void delete(Long id);
    void batchInsert(List<T> entities);
}
