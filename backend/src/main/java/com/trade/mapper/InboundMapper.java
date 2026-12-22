package com.trade.mapper;

import com.trade.entity.Inbound;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface InboundMapper {
    List<Inbound> selectByQuery(Map<String, Object> query);
    int countByQuery(Map<String, Object> query);
    Inbound selectById(Long id);
    int insert(Inbound entity);
    int updateById(Inbound entity);
    int deleteById(Long id);
    int batchInsert(@Param("list") List<Inbound> list);
}
