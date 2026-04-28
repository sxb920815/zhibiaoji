package com.labedit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SystemConfigRequest {
    @NotBlank(message = "配置类型不能为空")
    private String type;

    @NotBlank(message = "配置名称不能为空")
    private String configName;

    private Boolean enabled;

    @NotNull(message = "配置内容不能为空")
    private String configContent;
}
