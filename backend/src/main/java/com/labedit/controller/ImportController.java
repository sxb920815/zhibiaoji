package com.labedit.controller;

import com.labedit.common.Result;
import com.labedit.dto.BatchImportRequest;
import com.labedit.dto.ImportPreviewVO;
import com.labedit.service.ImportService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/projects/{projectId}/import")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    @PostMapping("/preview")
    public Result<List<ImportPreviewVO>> preview(
            @PathVariable Long projectId,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) MultipartFile file) {
        return Result.success(importService.preview(projectId, content, file));
    }

    @PostMapping("/confirm")
    public Result<Map<String, Object>> confirm(
            @PathVariable Long projectId,
            @RequestParam Long userId,
            @Valid @RequestBody BatchImportRequest request) {
        request.setProjectId(projectId);
        int count = importService.batchImport(userId, request);
        return Result.success(Map.of("imported", count));
    }
}
