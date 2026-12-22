package com.trade.mapper;

import com.trade.entity.Goods;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface GoodsMapper {
    List<Goods> selectByQuery(Map<String, Object> query);
    int countByQuery(Map<String, Object> query);
    Goods selectById(Long id);
    int insert(Goods entity);
    int updateById(Goods entity);
    int deleteById(Long id);
    int batchInsert(@Param("list") List<Goods> list);
}
