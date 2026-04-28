package com.labedit.controller;

import com.labedit.common.Result;
import com.labedit.dto.ProjectStatsVO;
import com.labedit.dto.StatsVO;
import com.labedit.service.StatsService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/tag")
    public Result<StatsVO> getTagStats(@RequestParam Long tagId,
                                       @RequestParam(defaultValue = "7d") String dateRange) {
        return Result.success(statsService.getTagStats(tagId, dateRange));
    }

    @GetMapping("/project")
    public Result<ProjectStatsVO> getProjectStats(@RequestParam Long projectId,
                                                   @RequestParam(defaultValue = "7d") String dateRange) {
        return Result.success(statsService.getProjectStats(projectId, dateRange));
    }
}
