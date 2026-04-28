package com.labedit.controller;

import com.labedit.common.Result;
import com.labedit.dto.CreateRecordRequest;
import com.labedit.dto.RecordVO;
import com.labedit.service.RecordService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/records")
public class RecordController {

    private final RecordService recordService;

    public RecordController(RecordService recordService) {
        this.recordService = recordService;
    }

    @GetMapping
    public Result<List<RecordVO>> listByProject(@RequestParam Long projectId) {
        return Result.success(recordService.listByProject(projectId));
    }

    @PostMapping
    public Result<RecordVO> create(@RequestParam Long userId,
                                   @Valid @RequestBody CreateRecordRequest request) {
        return Result.success(recordService.create(userId, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, @RequestParam Long userId) {
        recordService.delete(id, userId);
        return Result.success();
    }
}
