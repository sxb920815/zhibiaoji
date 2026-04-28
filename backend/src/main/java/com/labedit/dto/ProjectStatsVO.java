package com.labedit.dto;

import lombok.Data;
import java.util.List;

@Data
public class ProjectStatsVO {
    private List<TagStatsItem> tagStats;

    @Data
    public static class TagStatsItem {
        private Long tagId;
        private String tagName;
        private List<StatsVO.DataPoint> dataPoints;
    }
}
