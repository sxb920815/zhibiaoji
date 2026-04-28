package com.labedit.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class BatchImportRequest {
    @NotNull(message = "项目ID不能为空")
    private Long projectId;

    @NotNull(message = "记录列表不能为空")
    private List<ImportRecord> records;

    @Data
    public static class ImportRecord {
        private String date;
        private List<TagValueItem> values;
    }

    @Data
    public static class TagValueItem {
        @NotNull(message = "标签ID不能为空")
        private Long tagId;
        private String value;
    }
}
