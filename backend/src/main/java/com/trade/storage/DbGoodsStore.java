package com.trade.storage;

import com.trade.common.BizException;
import com.trade.entity.Goods;
import com.trade.mapper.GoodsMapper;

import java.util.List;
import java.util.Map;

public class DbGoodsStore implements RecordStore<Goods> {
    private final GoodsMapper mapper;

    public DbGoodsStore(GoodsMapper mapper) {
        this.mapper = mapper;
    }

    @Override public List<Goods> list(Map<String, Object> q) { return mapper.selectByQuery(q); }
    @Override public int count(Map<String, Object> q) { return mapper.countByQuery(q); }
    @Override public Goods getById(Long id) { return mapper.selectById(id); }

    @Override
    public Goods insert(Goods e) {
        try {
            mapper.insert(e);
            return e;
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new BizException("商品名称「" + e.getName() + "」已存在");
        }
    }

    @Override
    public Goods update(Long id, Goods e) {
        e.setId(id);
        try {
            if (mapper.updateById(e) == 0) throw new BizException("记录不存在，ID=" + id);
            return e;
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new BizException("商品名称「" + e.getName() + "」已存在");
        }
    }

    @Override
    public void delete(Long id) {
        if (mapper.deleteById(id) == 0) throw new BizException("记录不存在，ID=" + id);
    }

    @Override
    public void batchInsert(List<Goods> list) {
        if (!list.isEmpty()) mapper.batchInsert(list);
    }
}
