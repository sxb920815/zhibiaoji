package com.labedit.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class CreateRecordRequest {
    @NotNull(message = "项目ID不能为空")
    private Long projectId;

    @NotNull(message = "标签值不能为空")
    private List<TagValueItem> values;

    @Data
    public static class TagValueItem {
        @NotNull(message = "标签ID不能为空")
        private Long tagId;

        private String value;
    }
}
