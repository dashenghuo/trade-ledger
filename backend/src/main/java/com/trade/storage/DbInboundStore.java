package com.trade.storage;

import com.trade.common.BizException;
import com.trade.entity.Inbound;
import com.trade.mapper.InboundMapper;

import java.util.List;
import java.util.Map;

public class DbInboundStore implements RecordStore<Inbound> {
    private final InboundMapper mapper;

    public DbInboundStore(InboundMapper mapper) {
        this.mapper = mapper;
    }

    @Override public List<Inbound> list(Map<String, Object> q) { return mapper.selectByQuery(q); }
    @Override public int count(Map<String, Object> q) { return mapper.countByQuery(q); }
    @Override public Inbound getById(Long id) { return mapper.selectById(id); }

    @Override
    public Inbound insert(Inbound e) { mapper.insert(e); return e; }

    @Override
    public Inbound update(Long id, Inbound e) {
        e.setId(id);
        if (mapper.updateById(e) == 0) throw new BizException("记录不存在，ID=" + id);
        return e;
    }

    @Override
    public void delete(Long id) {
        if (mapper.deleteById(id) == 0) throw new BizException("记录不存在，ID=" + id);
    }

    @Override
    public void batchInsert(List<Inbound> list) {
        if (!list.isEmpty()) mapper.batchInsert(list);
    }
}
