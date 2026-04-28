package com.labedit.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.util.List;

@Data
public class CreateProjectRequest {
    @NotBlank(message = "项目名称不能为空")
    @Size(max = 200, message = "项目名称最长200字符")
    private String name;

    @NotEmpty(message = "至少需要一个标签")
    @Valid
    @Size(max = 20, message = "最多20个标签")
    private List<TagItem> tags;

    @Data
    public static class TagItem {
        @NotBlank(message = "标签名不能为空")
        @Size(max = 100, message = "标签名最长100字符")
        private String name;

        private String icon;
    }
}
