package com.labedit.service;

import com.labedit.common.exception.BusinessException;
import com.labedit.dto.CreateRecordRequest;
import com.labedit.dto.RecordVO;
import com.labedit.dto.RecordValueVO;
import com.labedit.entity.Record;
import com.labedit.entity.RecordValue;
import com.labedit.entity.Tag;
import com.labedit.repository.RecordRepository;
import com.labedit.repository.RecordValueRepository;
import com.labedit.repository.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RecordService {

    private final RecordRepository recordRepository;
    private final RecordValueRepository recordValueRepository;
    private final TagRepository tagRepository;

    public RecordService(RecordRepository recordRepository,
                         RecordValueRepository recordValueRepository,
                         TagRepository tagRepository) {
        this.recordRepository = recordRepository;
        this.recordValueRepository = recordValueRepository;
        this.tagRepository = tagRepository;
    }

    @Transactional
    public RecordVO create(Long userId, CreateRecordRequest request) {
        return createWithDate(userId, request, LocalDateTime.now());
    }

    @Transactional
    public RecordVO createWithDate(Long userId, CreateRecordRequest request, LocalDateTime date) {
        // 先保存记录获取 ID
        Record record = new Record();
        record.setProjectId(request.getProjectId());
        record.setUserId(userId);
        record.setCreatedAt(date);
        record = recordRepository.save(record);

        // 再保存记录值（带上 record_id）
        for (CreateRecordRequest.TagValueItem item : request.getValues()) {
            RecordValue rv = new RecordValue();
            rv.setRecordId(record.getId());
            rv.setTagId(item.getTagId());
            rv.setValue(item.getValue() != null ? item.getValue() : "");
            recordValueRepository.save(rv);
        }

        return toVO(record);
    }

    @Transactional
    public int batchCreate(Long userId, List<CreateRecordRequest> requests, List<LocalDateTime> dates) {
        // 1. 批量创建 Record
        List<Record> records = new java.util.ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            CreateRecordRequest req = requests.get(i);
            Record record = new Record();
            record.setProjectId(req.getProjectId());
            record.setUserId(userId);
            record.setCreatedAt(dates != null && i < dates.size() ? dates.get(i) : LocalDateTime.now());
            records.add(record);
        }
        records = recordRepository.saveAll(records);

        // 2. 批量创建 RecordValue
        List<RecordValue> allValues = new java.util.ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            Long recordId = records.get(i).getId();
            for (CreateRecordRequest.TagValueItem item : requests.get(i).getValues()) {
                RecordValue rv = new RecordValue();
                rv.setRecordId(recordId);
                rv.setTagId(item.getTagId());
                rv.setValue(item.getValue() != null ? item.getValue() : "");
                allValues.add(rv);
            }
        }
        recordValueRepository.saveAll(allValues);

        return requests.size();
    }

    public List<RecordVO> listByProject(Long projectId) {
        // 1. 查所有记录（1次查询）
        List<Record> records = recordRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
        if (records.isEmpty()) return List.of();

        // 2. 批量查所有记录值（1次查询）
        List<Long> recordIds = records.stream().map(Record::getId).collect(Collectors.toList());
        List<RecordValue> allValues = recordValueRepository.findByRecordIdIn(recordIds);
        Map<Long, List<RecordValue>> valuesByRecordId = allValues.stream()
                .collect(Collectors.groupingBy(RecordValue::getRecordId));

        // 3. 批量查所有标签名（1次查询）
        List<Long> allTagIds = allValues.stream()
                .map(RecordValue::getTagId)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> tagNameMap = tagRepository.findAllById(allTagIds)
                .stream()
                .collect(Collectors.toMap(Tag::getId, Tag::getName));

        // 4. 组装结果（内存操作，无查询）
        return records.stream()
                .map(record -> toVO(record, valuesByRecordId.getOrDefault(record.getId(), List.of()), tagNameMap))
                .collect(Collectors.toList());
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Record record = recordRepository.findById(id)
                .orElseThrow(() -> new BusinessException("记录不存在"));
        if (!record.getUserId().equals(userId)) {
            throw new BusinessException("无权删除此记录");
        }
        recordValueRepository.deleteByRecordId(id);
        recordRepository.delete(record);
    }

    public long countByUserId(Long userId) {
        return recordRepository.countByUserId(userId);
    }

    private RecordVO toVO(Record record) {
        List<RecordValue> values = recordValueRepository.findByRecordId(record.getId());
        List<Long> tagIds = values.stream().map(RecordValue::getTagId).collect(Collectors.toList());
        Map<Long, String> tagNameMap = tagRepository.findAllById(tagIds)
                .stream().collect(Collectors.toMap(Tag::getId, Tag::getName));
        return buildVO(record, values, tagNameMap);
    }

    private RecordVO toVO(Record record, List<RecordValue> values, Map<Long, String> tagNameMap) {
        return buildVO(record, values, tagNameMap);
    }

    private RecordVO buildVO(Record record, List<RecordValue> values, Map<Long, String> tagNameMap) {
        RecordVO vo = new RecordVO();
        vo.setId(record.getId());
        vo.setProjectId(record.getProjectId());
        vo.setCreatedAt(record.getCreatedAt());
        vo.setValues(values.stream().map(rv -> {
            RecordValueVO vvo = new RecordValueVO();
            vvo.setTagId(rv.getTagId());
            vvo.setTagName(tagNameMap.getOrDefault(rv.getTagId(), ""));
            vvo.setValue(rv.getValue());
            return vvo;
        }).collect(Collectors.toList()));
        return vo;
    }
}
