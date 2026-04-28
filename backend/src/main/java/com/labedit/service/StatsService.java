package com.labedit.service;

import com.labedit.dto.ProjectStatsVO;
import com.labedit.dto.StatsVO;
import com.labedit.entity.RecordValue;
import com.labedit.entity.Tag;
import com.labedit.repository.RecordValueRepository;
import com.labedit.repository.TagRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StatsService {

    private final RecordValueRepository recordValueRepository;
    private final TagRepository tagRepository;

    public StatsService(RecordValueRepository recordValueRepository, TagRepository tagRepository) {
        this.recordValueRepository = recordValueRepository;
        this.tagRepository = tagRepository;
    }

    public StatsVO getTagStats(Long tagId, String dateRange) {
        DateRange range = calcDateRange(dateRange);
        List<Object[]> rows = recordValueRepository.findByTagIdAndDateRange(tagId, range.start, range.end);
        return buildStatsVO(rows, range.start, range.end);
    }

    public ProjectStatsVO getProjectStats(Long projectId, String dateRange) {
        List<Tag> tags = tagRepository.findByProjectIdOrderBySortOrderAsc(projectId);
        List<Long> tagIds = tags.stream().map(Tag::getId).collect(Collectors.toList());

        ProjectStatsVO vo = new ProjectStatsVO();
        vo.setTagStats(new ArrayList<>());
        if (tagIds.isEmpty()) return vo;

        DateRange range = calcDateRange(dateRange);
        List<Object[]> rows = recordValueRepository.findByTagIdsAndDateRange(tagIds, range.start, range.end);

        // 按 tagId 分组
        Map<Long, List<Object[]>> rowsByTagId = new HashMap<>();
        for (Object[] row : rows) {
            RecordValue rv = (RecordValue) row[0];
            rowsByTagId.computeIfAbsent(rv.getTagId(), k -> new ArrayList<>()).add(row);
        }

        for (Tag tag : tags) {
            StatsVO tagStats = buildStatsVO(rowsByTagId.getOrDefault(tag.getId(), List.of()), range.start, range.end);
            ProjectStatsVO.TagStatsItem item = new ProjectStatsVO.TagStatsItem();
            item.setTagId(tag.getId());
            item.setTagName(tag.getName());
            item.setDataPoints(tagStats.getDataPoints());
            vo.getTagStats().add(item);
        }
        return vo;
    }

    private DateRange calcDateRange(String dateRange) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start;
        switch (dateRange != null ? dateRange : "7d") {
            case "all": start = LocalDateTime.of(2000, 1, 1, 0, 0); break;
            case "1m": start = now.minusMonths(1); break;
            case "1y": start = now.minusYears(1); break;
            case "7d":
            default: start = now.minusDays(7); break;
        }
        return new DateRange(start, now);
    }

    private static class DateRange {
        final LocalDateTime start, end;
        DateRange(LocalDateTime start, LocalDateTime end) { this.start = start; this.end = end; }
    }

    private StatsVO buildStatsVO(List<Object[]> rows, LocalDateTime rangeStart, LocalDateTime rangeEnd) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        StatsVO vo = new StatsVO();
        List<StatsVO.DataPoint> points = new ArrayList<>();
        for (Object[] row : rows) {
            RecordValue rv = (RecordValue) row[0];
            LocalDateTime recordDate = (LocalDateTime) row[1];
            String day = recordDate.format(fmt);
            double numValue = parseNumeric(rv.getValue());
            // 合并同一天的值
            if (!points.isEmpty() && points.get(points.size() - 1).getDate().equals(day)) {
                StatsVO.DataPoint last = points.get(points.size() - 1);
                last.setValue(last.getValue() + numValue);
            } else {
                StatsVO.DataPoint dp = new StatsVO.DataPoint();
                dp.setDate(day);
                dp.setValue(numValue);
                points.add(dp);
            }
        }
        vo.setDataPoints(points);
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
