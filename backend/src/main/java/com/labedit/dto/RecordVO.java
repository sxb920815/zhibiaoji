package com.labedit.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class RecordVO {
    private Long id;
    private Long projectId;
    private List<RecordValueVO> values;
    private LocalDateTime createdAt;
}
