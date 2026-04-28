package com.labedit.dto;

import lombok.Data;
import java.util.List;

@Data
public class StatsVO {
    private List<DataPoint> dataPoints;

    @Data
    public static class DataPoint {
        private String date;
        private Double value;
    }
}
