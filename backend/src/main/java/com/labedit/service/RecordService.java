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
        // 先保存记录获取 ID
        Record record = new Record();
        record.setProjectId(request.getProjectId());
        record.setUserId(userId);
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

    public List<RecordVO> listByProject(Long projectId) {
        List<Record> records = recordRepository.findByProjectIdOrderByCreatedAtDesc(projectId);
        return records.stream().map(this::toVO).collect(Collectors.toList());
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

        List<Long> tagIds = values.stream()
                .map(RecordValue::getTagId)
                .collect(Collectors.toList());
        Map<Long, String> tagNameMap = tagRepository.findAllById(tagIds)
                .stream()
                .collect(Collectors.toMap(Tag::getId, Tag::getName));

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
