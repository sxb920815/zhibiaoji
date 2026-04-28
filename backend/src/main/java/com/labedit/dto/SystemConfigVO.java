package com.labedit.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SystemConfigVO {
    private Long id;
    private String type;
    private String configName;
    private Boolean enabled;
    private String configContent;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
