package com.trade.mapper;

import com.trade.entity.Customer;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface CustomerMapper {
    List<Customer> selectByQuery(Map<String, Object> query);
    int countByQuery(Map<String, Object> query);
    Customer selectById(Long id);
    int insert(Customer entity);
    int updateById(Customer entity);
    int deleteById(Long id);
    int batchInsert(@Param("list") List<Customer> list);
}
