package com.trade.controller;

import com.trade.common.ApiResponse;
import com.trade.common.ImportResult;
import com.trade.common.PageResult;
import com.trade.service.DataService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DataController {
    private final DataService service;

    public DataController(DataService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health(@org.springframework.beans.factory.annotation.Value("${app.storage.type}") String storage) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("storage", storage);
        return ApiResponse.ok(data);
    }

    @GetMapping("/meta")
    public ApiResponse<Map<String, Object>> meta() {
        return ApiResponse.ok(service.meta());
    }

    @GetMapping("/{resource}")
    public ApiResponse<PageResult<?>> page(@PathVariable String resource,
                                           @RequestParam Map<String, Object> params) {
        return ApiResponse.ok(service.page(resource, params));
    }

    @GetMapping("/{resource}/{id}")
    public ApiResponse<Object> get(@PathVariable String resource, @PathVariable Long id) {
        return ApiResponse.ok(service.get(resource, id));
    }

    @PostMapping("/{resource}")
    public ApiResponse<Object> create(@PathVariable String resource, @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(service.create(resource, body));
    }

    @PutMapping("/{resource}/{id}")
    public ApiResponse<Object> update(@PathVariable String resource, @PathVariable Long id,
                                      @RequestBody Map<String, Object> body) {
        return ApiResponse.ok(service.update(resource, id, body));
    }

    @DeleteMapping("/{resource}/{id}")
    public ApiResponse<Void> delete(@PathVariable String resource, @PathVariable Long id) {
        service.delete(resource, id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{resource}/export")
    public ResponseEntity<ByteArrayResource> export(@PathVariable String resource,
                                                     @RequestParam Map<String, Object> params) throws Exception {
        byte[] bytes = service.exportExcel(resource, params);
        return fileResponse(bytes, resource + "_" + java.time.LocalDate.now() + ".xlsx");
    }

    @GetMapping("/{resource}/template")
    public ResponseEntity<ByteArrayResource> template(@PathVariable String resource) throws Exception {
        return fileResponse(service.template(resource), resource + "_导入模板.xlsx");
    }

    @PostMapping("/{resource}/import")
    public ApiResponse<ImportResult> importExcel(@PathVariable String resource,
                                                 @RequestParam("file") MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) throw new com.trade.common.BizException("请选择要导入的 Excel 文件");
        return ApiResponse.ok(service.importExcel(resource, file.getInputStream()));
    }

    private ResponseEntity<ByteArrayResource> fileResponse(byte[] bytes, String filename) throws Exception {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8.name()).replace("+", "%20");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"export.xlsx\"; filename*=UTF-8''" + encoded)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .contentLength(bytes.length)
                .body(new ByteArrayResource(bytes));
    }
}
