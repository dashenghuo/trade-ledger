package com.trade.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Customer {
    private Long id;
    private String name;
    private String contact;
    private String wechat;
    private String gender;
    private String level;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
