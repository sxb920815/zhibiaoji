package com.labedit.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StatsQueryRequest {
    @NotNull(message = "项目ID不能为空")
    private Long projectId;

    @NotNull(message = "标签ID不能为空")
    private Long tagId;

    private String dateRange = "7d"; // 7d, 1m, 1y
}
