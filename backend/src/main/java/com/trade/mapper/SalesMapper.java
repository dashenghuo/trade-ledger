package com.trade.mapper;

import com.trade.entity.Sales;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface SalesMapper {
    List<Sales> selectByQuery(Map<String, Object> query);
    int countByQuery(Map<String, Object> query);
    Sales selectById(Long id);
    int insert(Sales entity);
    int updateById(Sales entity);
    int deleteById(Long id);
    int batchInsert(@Param("list") List<Sales> list);
}
