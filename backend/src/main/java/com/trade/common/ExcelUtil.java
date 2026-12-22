package com.trade.common;

import com.trade.common.ExcelSchema.Column;
import com.trade.common.ExcelSchema.ValueType;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ExcelUtil {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DataFormatter FORMATTER = new DataFormatter(Locale.ROOT);

    private ExcelUtil() {}

    @lombok.Data
    public static class ParsedRow<T> {
        private final int rowNumber;
        private final Long id;
        private final T entity;

        public ParsedRow(int rowNumber, Long id, T entity) {
            this.rowNumber = rowNumber;
            this.id = id;
            this.entity = entity;
        }
    }

    @lombok.Data
    public static class ParseResult<T> {
        private final List<ParsedRow<T>> rows = new ArrayList<>();
        private final List<String> errors = new ArrayList<>();
    }

    public static <T> void write(ExcelSchema<T> schema, List<T> data, OutputStream out) throws Exception {
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet(schema.getSheetName());
            CellStyle headerStyle = headerStyle(wb);
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("ID");
            header.getCell(0).setCellStyle(headerStyle);
            for (int i = 0; i < schema.getColumns().size(); i++) {
                org.apache.poi.ss.usermodel.Cell c = header.createCell(i + 1);
                c.setCellValue(schema.getColumns().get(i).getTitle());
                c.setCellStyle(headerStyle);
            }
            sheet.createFreezePane(0, 1);

            int r = 1;
            for (T entity : data) {
                Row row = sheet.createRow(r++);
                Long id = schema.getIdGetter().apply(entity);
                if (id != null) row.createCell(0).setCellValue(id);
                for (int i = 0; i < schema.getColumns().size(); i++) {
                    Column<T> col = schema.getColumns().get(i);
                    Object value = col.getGetter().apply(entity);
                    org.apache.poi.ss.usermodel.Cell c = row.createCell(i + 1);
                    if (value == null) continue;
                    if (value instanceof Number) {
                        c.setCellValue(((Number) value).doubleValue());
                    } else if (value instanceof Boolean) {
                        c.setCellValue((Boolean) value ? "是" : "否");
                    } else if (value instanceof LocalDate) {
                        c.setCellValue(DATE_FMT.format((LocalDate) value));
                    } else if (value instanceof LocalDateTime) {
                        c.setCellValue(DATETIME_FMT.format((LocalDateTime) value));
                    } else {
                        c.setCellValue(value.toString());
                    }
                }
            }
            autoSize(sheet, schema.getColumns().size() + 1);
            wb.write(out);
        }
    }

    public static <T> void template(ExcelSchema<T> schema, OutputStream out) throws Exception {
        T sample = schema.getSupplier().get();
        for (Column<T> col : schema.getColumns()) {
            if (col.getPlaceholder() != null) {
                col.getSetter().accept(sample, parseForTemplate(col, col.getPlaceholder()));
            }
        }
        write(schema, java.util.Collections.singletonList(sample), out);
    }

    private static <T> Object parseForTemplate(Column<T> col, String value) {
        try {
            return parseValue(col, 0, value, null);
        } catch (IllegalArgumentException e) {
            return value;
        }
    }

    public static <T> ParseResult<T> read(ExcelSchema<T> schema, InputStream in) throws Exception {
        ParseResult<T> result = new ParseResult<>();
        try (Workbook wb = new XSSFWorkbook(in)) {
            if (wb.getNumberOfSheets() == 0) {
                result.getErrors().add("Excel 文件没有工作表");
                return result;
            }
            Sheet sheet = wb.getSheet(schema.getSheetName());
            if (sheet == null) sheet = wb.getSheetAt(0);
            if (sheet.getPhysicalNumberOfRows() == 0) {
                result.getErrors().add("Excel 文件为空");
                return result;
            }

            Row header = sheet.getRow(0);
            if (header == null) {
                result.getErrors().add("第 1 行表头为空");
                return result;
            }
            Map<String, Integer> headerIndex = new HashMap<>();
            for (int i = 0; i < header.getLastCellNum(); i++) {
                Cell cell = header.getCell(i);
                String title = cell == null ? "" : FORMATTER.formatCellValue(cell).trim();
                if (!title.isEmpty()) headerIndex.put(title, i);
            }
            Integer idCol = headerIndex.get("ID");
            List<Integer> colIndexes = new ArrayList<>();
            for (Column<T> col : schema.getColumns()) {
                Integer idx = headerIndex.containsKey(col.getTitle())
                        ? headerIndex.get(col.getTitle()) : headerIndex.get(col.getField());
                colIndexes.add(idx);
            }

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;
                boolean blank = true;
                for (int i = 0; i < row.getLastCellNum(); i++) {
                    Cell c = row.getCell(i);
                    if (c != null && !FORMATTER.formatCellValue(c).trim().isEmpty()) {
                        blank = false;
                        break;
                    }
                }
                if (blank) continue;

                T entity = schema.getSupplier().get();
                List<String> rowErrors = new ArrayList<>();
                Long id = null;
                if (idCol != null) {
                    Cell idCell = row.getCell(idCol);
                    String idText = idCell == null ? "" : FORMATTER.formatCellValue(idCell).trim();
                    if (!idText.isEmpty()) {
                        try {
                            id = new BigDecimal(idText).longValueExact();
                        } catch (Exception e) {
                            rowErrors.add("ID 格式无效");
                        }
                    }
                }
                for (int i = 0; i < schema.getColumns().size(); i++) {
                    Integer idx = colIndexes.get(i);
                    if (idx == null) continue;
                    Column<T> col = schema.getColumns().get(i);
                    Cell cell = row.getCell(idx);
                    String raw = cell == null ? "" : FORMATTER.formatCellValue(cell).trim();
                    if (raw.isEmpty()) continue;
                    try {
                        col.getSetter().accept(entity, parseValue(col, r + 1, raw, cell));
                    } catch (IllegalArgumentException e) {
                        rowErrors.add(col.getTitle() + "：" + e.getMessage());
                    }
                }
                if (!rowErrors.isEmpty()) {
                    result.getErrors().add("第 " + (r + 1) + " 行：" + String.join("；", rowErrors));
                    continue;
                }
                schema.getNormalizer().accept(entity);
                List<String> validation = schema.validate(entity);
                if (!validation.isEmpty()) {
                    result.getErrors().add("第 " + (r + 1) + " 行：" + String.join("；", validation));
                    continue;
                }
                result.getRows().add(new ParsedRow<>(r + 1, id, entity));
            }
        }
        return result;
    }

    private static Object parseValue(Column<?> col, int rowNo, String raw, Cell cell) {
        if (raw == null || raw.trim().isEmpty()) return null;
        String v = raw.trim();
        switch (col.getType()) {
            case STRING:
                return v;
            case NUMBER:
                String num = v.replace(",", "").replace("¥", "").replace("￥", "");
                try {
                    return new BigDecimal(num);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("「" + v + "」不是有效数字");
                }
            case BOOLEAN:
                String lower = v.toLowerCase(Locale.ROOT);
                if ("是".equals(v) || "已付".equals(v) || "1".equals(v) || "y".equals(lower)
                        || "yes".equals(lower) || "true".equals(lower) || "√".equals(v)) return true;
                if ("否".equals(v) || "未付".equals(v) || "0".equals(v) || "n".equals(lower)
                        || "no".equals(lower) || "false".equals(lower)) return false;
                throw new IllegalArgumentException("「" + v + "」不是有效的是/否值");
            case DATE:
                try {
                    if (cell != null && cell.getCellType() == CellType.NUMERIC
                            && org.apache.poi.ss.usermodel.DateUtil.isCellDateFormatted(cell)) {
                        return cell.getDateCellValue().toInstant()
                                .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                    }
                    if (v.matches("\\d{5}(\\.\\d+)?")) {
                        return org.apache.poi.ss.usermodel.DateUtil
                                .getLocalDateTime(Double.parseDouble(v)).toLocalDate();
                    }
                    return LocalDate.parse(v.replace('/', '-').replace('.', '-'), DATE_FMT);
                } catch (Exception e) {
                    throw new IllegalArgumentException("「" + v + "」不是有效日期，应为 yyyy-MM-dd");
                }
            case DATETIME:
                try {
                    if (cell != null && cell.getCellType() == CellType.NUMERIC
                            && org.apache.poi.ss.usermodel.DateUtil.isCellDateFormatted(cell)) {
                        return cell.getDateCellValue().toInstant()
                                .atZone(java.time.ZoneId.systemDefault()).toLocalDateTime();
                    }
                    String t = v.replace('/', '-');
                    try {
                        return LocalDateTime.parse(t, DATETIME_FMT);
                    } catch (DateTimeParseException ignored) {
                        return LocalDate.parse(t, DATE_FMT).atStartOfDay();
                    }
                } catch (Exception e) {
                    throw new IllegalArgumentException("「" + v + "」不是有效日期时间");
                }
            default:
                return v;
        }
    }

    private static CellStyle headerStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(org.apache.poi.ss.usermodel.HorizontalAlignment.CENTER);
        return style;
    }

    private static void autoSize(Sheet sheet, int cols) {
        for (int i = 0; i < cols; i++) {
            Cell cell = sheet.getRow(0).getCell(i);
            String title = cell == null ? "" : FORMATTER.formatCellValue(cell);
            int chars = Math.max(12, Math.min(40, title.length() * 2 + 6));
            sheet.setColumnWidth(i, chars * 256);
        }
    }
}
