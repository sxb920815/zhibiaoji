package com.labedit.service;

import com.labedit.dto.StatsVO;
import com.labedit.entity.RecordValue;
import com.labedit.repository.RecordValueRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StatsService {

    private final RecordValueRepository recordValueRepository;

    public StatsService(RecordValueRepository recordValueRepository) {
        this.recordValueRepository = recordValueRepository;
    }

    public StatsVO getTagStats(Long tagId, String dateRange) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start;

        switch (dateRange) {
            case "1m":
                start = now.minusMonths(1);
                break;
            case "1y":
                start = now.minusYears(1);
                break;
            case "7d":
            default:
                start = now.minusDays(7);
                break;
        }

        List<RecordValue> values = recordValueRepository.findByTagIdAndDateRange(tagId, start, now);

        // 按天聚合，将值解析为数值并求和
        Map<String, Double> dailySum = new LinkedHashMap<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        for (RecordValue rv : values) {
            String day = rv.getCreatedAt().format(fmt);
            double numValue = parseNumeric(rv.getValue());
            dailySum.merge(day, numValue, Double::sum);
        }

        // 填充时间范围内的所有天
        Map<String, Double> filled = new LinkedHashMap<>();
        LocalDate cursor = start.toLocalDate();
        LocalDate endDate = now.toLocalDate();
        while (!cursor.isAfter(endDate)) {
            String key = cursor.format(fmt);
            filled.put(key, dailySum.getOrDefault(key, 0.0));
            cursor = cursor.plusDays(1);
        }

        StatsVO vo = new StatsVO();
        vo.setDataPoints(filled.entrySet().stream()
                .map(e -> {
                    StatsVO.DataPoint dp = new StatsVO.DataPoint();
                    dp.setDate(e.getKey());
                    dp.setValue(e.getValue());
                    return dp;
                })
                .collect(Collectors.toList()));
        return vo;
    }

    private double parseNumeric(String value) {
        if (value == null || value.isBlank()) return 0;
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
