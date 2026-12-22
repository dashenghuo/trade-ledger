package com.trade.common;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class ImportResult {
    private int inserted;
    private int updated;
    private int failed;
    private List<String> errors = new ArrayList<>();
}
