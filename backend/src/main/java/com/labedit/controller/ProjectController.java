package com.labedit.controller;

import com.labedit.common.Result;
import com.labedit.dto.CreateProjectRequest;
import com.labedit.dto.ProjectVO;
import com.labedit.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public Result<List<ProjectVO>> list(@RequestParam Long userId) {
        return Result.success(projectService.list(userId));
    }

    @GetMapping("/{id}")
    public Result<ProjectVO> getById(@PathVariable Long id) {
        return Result.success(projectService.getById(id));
    }

    @PostMapping
    public Result<ProjectVO> create(@RequestParam Long userId,
                                    @Valid @RequestBody CreateProjectRequest request) {
        return Result.success(projectService.create(userId, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id, @RequestParam Long userId) {
        projectService.delete(id, userId);
        return Result.success();
    }
}
