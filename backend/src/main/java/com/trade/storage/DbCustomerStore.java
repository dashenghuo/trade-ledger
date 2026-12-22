package com.trade.storage;

import com.trade.common.BizException;
import com.trade.entity.Customer;
import com.trade.mapper.CustomerMapper;

import java.util.List;
import java.util.Map;

public class DbCustomerStore implements RecordStore<Customer> {
    private final CustomerMapper mapper;

    public DbCustomerStore(CustomerMapper mapper) {
        this.mapper = mapper;
    }

    @Override public List<Customer> list(Map<String, Object> q) { return mapper.selectByQuery(q); }
    @Override public int count(Map<String, Object> q) { return mapper.countByQuery(q); }
    @Override public Customer getById(Long id) { return mapper.selectById(id); }

    @Override
    public Customer insert(Customer e) {
        try {
            mapper.insert(e);
            return e;
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new BizException("客户名称「" + e.getName() + "」已存在");
        }
    }

    @Override
    public Customer update(Long id, Customer e) {
        e.setId(id);
        try {
            if (mapper.updateById(e) == 0) throw new BizException("记录不存在，ID=" + id);
            return e;
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new BizException("客户名称「" + e.getName() + "」已存在");
        }
    }

    @Override
    public void delete(Long id) {
        if (mapper.deleteById(id) == 0) throw new BizException("记录不存在，ID=" + id);
    }

    @Override
    public void batchInsert(List<Customer> list) {
        if (!list.isEmpty()) mapper.batchInsert(list);
    }
}
