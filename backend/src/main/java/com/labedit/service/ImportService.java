package com.labedit.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.labedit.common.exception.BusinessException;
import com.labedit.dto.*;
import com.labedit.entity.Tag;
import com.labedit.repository.TagRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ImportService {

    private static final Logger log = LoggerFactory.getLogger(ImportService.class);
    private final AIService aiService;
    private final TagRepository tagRepository;
    private final RecordService recordService;

    public ImportService(AIService aiService, TagRepository tagRepository, RecordService recordService) {
        this.aiService = aiService;
        this.tagRepository = tagRepository;
        this.recordService = recordService;
    }

    public List<ImportPreviewVO> preview(Long projectId, String content, MultipartFile file) {
        long t0 = System.currentTimeMillis();

        // 获取项目标签
        List<Tag> tags = tagRepository.findByProjectIdOrderBySortOrderAsc(projectId);
        if (tags.isEmpty()) {
            throw new BusinessException("该项目没有标签，请先添加标签");
        }
        String tagNames = tags.stream().map(Tag::getName).collect(Collectors.joining(","));
        long t1 = System.currentTimeMillis();
        log.info(">>> [预览] 查询标签耗时: {}ms", t1 - t0);

        // 提取文本内容
        String text;
        if (file != null && !file.isEmpty()) {
            long tf0 = System.currentTimeMillis();
            text = extractTextFromFile(file);
            log.info(">>> [预览] 文件解析耗时: {}ms", System.currentTimeMillis() - tf0);
        } else if (content != null && !content.trim().isEmpty()) {
            text = content.trim();
        } else {
            throw new BusinessException("请输入文本或上传文件");
        }
        long t2 = System.currentTimeMillis();

        // 调用AI分析
        String aiResult = aiService.analyzeImportText(text, tagNames);
        long t3 = System.currentTimeMillis();
        log.info(">>> [预览] AI分析耗时: {}ms", t3 - t2);

        // 解析AI返回的JSON数组
        List<ImportPreviewVO> result = parsePreviewResult(aiResult, tags, text);
        long t4 = System.currentTimeMillis();
        log.info(">>> [预览] 结果解析耗时: {}ms", t4 - t3);
        log.info(">>> [预览] 总耗时: {}ms", t4 - t0);

        return result;
    }

    public int batchImport(Long userId, BatchImportRequest request) {
        List<Tag> tags = tagRepository.findByProjectIdOrderBySortOrderAsc(request.getProjectId());
        Map<String, Long> tagNameToId = tags.stream()
                .collect(Collectors.toMap(Tag::getName, Tag::getId, (a, b) -> a));

        List<CreateRecordRequest> recordReqs = new ArrayList<>();
        List<LocalDateTime> dates = new ArrayList<>();

        for (BatchImportRequest.ImportRecord rec : request.getRecords()) {
            CreateRecordRequest req = new CreateRecordRequest();
            req.setProjectId(request.getProjectId());

            List<CreateRecordRequest.TagValueItem> items = new ArrayList<>();
            for (BatchImportRequest.TagValueItem item : rec.getValues()) {
                CreateRecordRequest.TagValueItem item2 = new CreateRecordRequest.TagValueItem();
                item2.setTagId(item.getTagId());
                item2.setValue(item.getValue() != null ? item.getValue() : "");
                items.add(item2);
            }
            req.setValues(items);
            recordReqs.add(req);

            LocalDateTime date = parseDate(rec.getDate());
            dates.add(date);
        }

        if (recordReqs.isEmpty()) {
            throw new BusinessException("没有可导入的记录");
        }

        return recordService.batchCreate(userId, recordReqs, dates);
    }

    private List<ImportPreviewVO> parsePreviewResult(String aiResult, List<Tag> tags, String rawText) {
        Map<String, Long> tagNameToId = tags.stream()
                .collect(Collectors.toMap(Tag::getName, Tag::getId, (a, b) -> a));

        List<ImportPreviewVO> result = new ArrayList<>();
        try {
            JSONArray array = JSON.parseArray(aiResult);
            if (array == null) {
                // 可能返回的是对象
                JSONObject obj = JSON.parseObject(aiResult);
                if (obj != null) {
                    array = new JSONArray();
                    array.add(obj);
                }
            }
            if (array == null) {
                log.warn("AI返回无法解析为JSON数组: {}", aiResult);
                return result;
            }

            for (int i = 0; i < array.size(); i++) {
                JSONObject item = array.getJSONObject(i);
                String date = item.getString("date");
                JSONObject values = item.getJSONObject("values");

                ImportPreviewVO vo = new ImportPreviewVO();
                vo.setDate(date != null ? date : "unknown");
                vo.setRawText(rawText);

                List<ImportPreviewVO.TagValueItem> tagItems = new ArrayList<>();
                if (values != null) {
                    for (Tag tag : tags) {
                        ImportPreviewVO.TagValueItem tvi = new ImportPreviewVO.TagValueItem();
                        tvi.setTagId(tag.getId());
                        tvi.setTagName(tag.getName());
                        String val = values.getString(tag.getName());
                        tvi.setValue(val != null ? val : "");
                        tagItems.add(tvi);
                    }
                }
                vo.setValues(tagItems);
                result.add(vo);
            }
        } catch (Exception e) {
            log.error("解析AI返回结果失败: {}", aiResult, e);
        }
        return result;
    }

    private String extractTextFromFile(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename == null) filename = "";

        try {
            if (filename.endsWith(".xlsx") || filename.endsWith(".xls")) {
                return extractFromExcel(file);
            } else {
                // 默认作为文本文件处理
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                return sb.toString();
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("文件读取失败: " + e.getMessage());
        }
    }

    private String extractFromExcel(MultipartFile file) {
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                if (i > 0) sb.append("\n--- Sheet: ").append(sheet.getSheetName()).append(" ---\n");
                for (Row row : sheet) {
                    StringBuilder line = new StringBuilder();
                    for (Cell cell : row) {
                        if (line.length() > 0) line.append(" ");
                        switch (cell.getCellType()) {
                            case STRING:
                                line.append(cell.getStringCellValue());
                                break;
                            case NUMERIC:
                                if (DateUtil.isCellDateFormatted(cell)) {
                                    line.append(cell.getLocalDateTimeCellValue()
                                            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
                                } else {
                                    double val = cell.getNumericCellValue();
                                    if (val == Math.floor(val) && !Double.isInfinite(val)) {
                                        line.append(String.valueOf((long) val));
                                    } else {
                                        line.append(String.valueOf(val));
                                    }
                                }
                                break;
                            case BOOLEAN:
                                line.append(cell.getBooleanCellValue());
                                break;
                            default:
                                break;
                        }
                    }
                    if (line.length() > 0) {
                        sb.append(line).append("\n");
                    }
                }
            }
            return sb.toString();
        } catch (Exception e) {
            throw new BusinessException("Excel文件解析失败: " + e.getMessage());
        }
    }

    private LocalDateTime parseDate(String dateStr) {
        if (dateStr == null || "unknown".equals(dateStr)) {
            return LocalDateTime.now();
        }
        try {
            // 尝试多种日期格式
            dateStr = dateStr.replace("/", "-");
            return LocalDate.parse(dateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd")).atStartOfDay();
        } catch (DateTimeParseException e) {
            try {
                return LocalDate.parse(dateStr, DateTimeFormatter.ofPattern("yyyy-M-d")).atStartOfDay();
            } catch (DateTimeParseException e2) {
                return LocalDateTime.now();
            }
        }
    }
}
