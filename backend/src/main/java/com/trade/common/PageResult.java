package com.trade.common;

import lombok.Data;
import java.util.List;

@Data
public class PageResult<T> {
    private List<T> rows;
    private long total;
    private int page;
    private int size;

    public PageResult(List<T> rows, long total, int page, int size) {
        this.rows = rows;
        this.total = total;
        this.page = page;
        this.size = size;
    }
}
