package com.trade.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class Sales {
    private Long id;
    private String customerName;
    private String goodsName;
    private BigDecimal quantity;
    private String document;
    private BigDecimal amount;
    private Boolean paid;
    private LocalDate paymentDate;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
