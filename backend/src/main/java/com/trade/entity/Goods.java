package com.trade.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Goods {
    private Long id;
    private String category;
    private String subCategory;
    private String name;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
