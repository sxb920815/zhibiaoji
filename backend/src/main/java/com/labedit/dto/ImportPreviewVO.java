package com.labedit.dto;

import lombok.Data;
import java.util.List;

@Data
public class ImportPreviewVO {
    private String date;
    private String rawText;
    private List<TagValueItem> values;

    @Data
    public static class TagValueItem {
        private Long tagId;
        private String tagName;
        private String value;
    }
}
