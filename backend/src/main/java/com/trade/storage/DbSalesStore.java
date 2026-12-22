package com.trade.storage;

import com.trade.common.BizException;
import com.trade.entity.Sales;
import com.trade.mapper.SalesMapper;

import java.util.List;
import java.util.Map;

public class DbSalesStore implements RecordStore<Sales> {
    private final SalesMapper mapper;

    public DbSalesStore(SalesMapper mapper) {
        this.mapper = mapper;
    }

    @Override public List<Sales> list(Map<String, Object> q) { return mapper.selectByQuery(q); }
    @Override public int count(Map<String, Object> q) { return mapper.countByQuery(q); }
    @Override public Sales getById(Long id) { return mapper.selectById(id); }

    @Override
    public Sales insert(Sales e) { mapper.insert(e); return e; }

    @Override
    public Sales update(Long id, Sales e) {
        e.setId(id);
        if (mapper.updateById(e) == 0) throw new BizException("记录不存在，ID=" + id);
        return e;
    }

    @Override
    public void delete(Long id) {
        if (mapper.deleteById(id) == 0) throw new BizException("记录不存在，ID=" + id);
    }

    @Override
    public void batchInsert(List<Sales> list) {
        if (!list.isEmpty()) mapper.batchInsert(list);
    }
}
