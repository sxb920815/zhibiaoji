package com.labedit.dto;

import lombok.Data;

@Data
public class TagVO {
    private Long id;
    private String name;
    private String icon;
    private Integer sortOrder;
}
