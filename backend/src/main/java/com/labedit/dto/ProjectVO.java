package com.labedit.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ProjectVO {
    private Long id;
    private String name;
    private Integer sortOrder;
    private List<TagVO> tags;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String lastUpdatedAt;
    private List<LatestValue> latestValues;

    @Data
    public static class LatestValue {
        private Long tagId;
        private String tagName;
        private String value;
    }
}
