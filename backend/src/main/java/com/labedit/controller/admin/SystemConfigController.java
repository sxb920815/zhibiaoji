package com.labedit.controller.admin;

import com.labedit.common.Result;
import com.labedit.dto.SystemConfigRequest;
import com.labedit.dto.SystemConfigVO;
import com.labedit.service.SystemConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/configs")
public class SystemConfigController {

    private final SystemConfigService systemConfigService;

    public SystemConfigController(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    @GetMapping
    public Result<List<SystemConfigVO>> list(@RequestParam String type) {
        return Result.success(systemConfigService.listByType(type));
    }

    @GetMapping("/{id}")
    public Result<SystemConfigVO> getById(@PathVariable Long id) {
        return Result.success(systemConfigService.getById(id));
    }

    @PostMapping
    public Result<SystemConfigVO> create(@Valid @RequestBody SystemConfigRequest request) {
        return Result.success(systemConfigService.create(request));
    }

    @PutMapping("/{id}")
    public Result<SystemConfigVO> update(@PathVariable Long id,
                                          @Valid @RequestBody SystemConfigRequest request) {
        return Result.success(systemConfigService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        systemConfigService.delete(id);
        return Result.success();
    }

    @PutMapping("/{id}/enable")
    public Result<SystemConfigVO> enable(@PathVariable Long id) {
        return Result.success(systemConfigService.enable(id));
    }
}
