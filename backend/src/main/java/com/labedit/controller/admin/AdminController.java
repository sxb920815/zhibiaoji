package com.labedit.controller.admin;

import com.labedit.common.Result;
import com.labedit.dto.AdminLoginRequest;
import com.labedit.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/login")
    public Result<Map<String, String>> login(@Valid @RequestBody AdminLoginRequest request) {
        String token = adminService.login(request);
        return Result.success(Map.of("token", token));
    }

    @GetMapping("/users")
    public Result<List<Map<String, Object>>> listUsers() {
        return Result.success(adminService.listUsers());
    }

    @GetMapping("/activity")
    public Result<Map<String, Object>> getActivity() {
        return Result.success(adminService.getActivityStats());
    }
}
