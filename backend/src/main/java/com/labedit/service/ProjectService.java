package com.labedit.service;

import com.labedit.common.exception.BusinessException;
import com.labedit.dto.CreateProjectRequest;
import com.labedit.dto.ProjectVO;
import com.labedit.dto.TagVO;
import com.labedit.entity.Project;
import com.labedit.entity.Record;
import com.labedit.entity.RecordValue;
import com.labedit.entity.Tag;
import com.labedit.repository.ProjectRepository;
import com.labedit.repository.RecordRepository;
import com.labedit.repository.RecordValueRepository;
import com.labedit.repository.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final TagRepository tagRepository;
    private final RecordRepository recordRepository;
    private final RecordValueRepository recordValueRepository;

    public ProjectService(ProjectRepository projectRepository, TagRepository tagRepository,
                          RecordRepository recordRepository, RecordValueRepository recordValueRepository) {
        this.projectRepository = projectRepository;
        this.tagRepository = tagRepository;
        this.recordRepository = recordRepository;
        this.recordValueRepository = recordValueRepository;
    }

    @Transactional
    public ProjectVO create(Long userId, CreateProjectRequest request) {
        // 先保存项目获取 ID
        Project project = new Project();
        project.setUserId(userId);
        project.setName(request.getName());
        project = projectRepository.save(project);

        // 再保存标签（带上 project_id）
        for (int i = 0; i < request.getTags().size(); i++) {
            CreateProjectRequest.TagItem item = request.getTags().get(i);
            Tag tag = new Tag();
            tag.setProjectId(project.getId());
            tag.setName(item.getName());
            tag.setIcon(item.getIcon());
            tag.setSortOrder(i);
            tagRepository.save(tag);
        }

        return toVO(project);
    }

    public List<ProjectVO> list(Long userId) {
        List<Project> projects = projectRepository.findByUserIdOrderBySortOrderAscCreatedAtDesc(userId);
        List<ProjectVO> vos = projects.stream().map(this::toVO).collect(Collectors.toList());
        if (vos.isEmpty()) return vos;

        // 获取该用户所有记录，按 createdAt 降序
        List<Record> records = recordRepository.findByUserIdOrderByCreatedAtDesc(userId);

        // 每个项目取最新的那条记录
        Map<Long, Record> latestRecordByProject = new LinkedHashMap<>();
        for (Record r : records) {
            latestRecordByProject.putIfAbsent(r.getProjectId(), r);
        }

        if (latestRecordByProject.isEmpty()) {
            // 没有任何记录，直接返回项目列表
            return vos;
        }

        // 批量查最新记录的值
        List<Long> latestRecordIds = new ArrayList<>(latestRecordByProject.values())
                .stream().map(Record::getId).collect(Collectors.toList());
        List<RecordValue> allValues = recordValueRepository.findByRecordIdIn(latestRecordIds);
        Map<Long, List<RecordValue>> valuesByRecordId = allValues.stream()
                .collect(Collectors.groupingBy(RecordValue::getRecordId));

        // 批量查标签名
        List<Long> allTagIds = allValues.stream().map(RecordValue::getTagId).distinct().collect(Collectors.toList());
        Map<Long, String> tagNameMap = tagRepository.findAllById(allTagIds)
                .stream().collect(Collectors.toMap(Tag::getId, Tag::getName));

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        for (ProjectVO vo : vos) {
            Record latest = latestRecordByProject.get(vo.getId());
            if (latest != null) {
                vo.setLastUpdatedAt(latest.getCreatedAt().format(fmt));
                List<RecordValue> rvs = valuesByRecordId.getOrDefault(latest.getId(), List.of());
                vo.setLatestValues(rvs.stream().map(rv -> {
                    ProjectVO.LatestValue lv = new ProjectVO.LatestValue();
                    lv.setTagId(rv.getTagId());
                    lv.setTagName(tagNameMap.getOrDefault(rv.getTagId(), ""));
                    lv.setValue(rv.getValue());
                    return lv;
                }).collect(Collectors.toList()));
            }
        }

        // 排序：有记录的按 lastUpdatedAt 倒序，没有记录的排最后
        vos.sort((a, b) -> {
            if (a.getLastUpdatedAt() != null && b.getLastUpdatedAt() != null) {
                return b.getLastUpdatedAt().compareTo(a.getLastUpdatedAt());
            }
            if (a.getLastUpdatedAt() != null) return -1;
            if (b.getLastUpdatedAt() != null) return 1;
            return 0;
        });

        return vos;
    }

    public ProjectVO getById(Long id) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new BusinessException("项目不存在"));
        return toVO(project);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new BusinessException("项目不存在"));
        if (!project.getUserId().equals(userId)) {
            throw new BusinessException("无权删除此项目");
        }
        tagRepository.deleteByProjectId(id);
        projectRepository.delete(project);
    }

    private ProjectVO toVO(Project project) {
        List<Tag> tags = tagRepository.findByProjectIdOrderBySortOrderAsc(project.getId());

        ProjectVO vo = new ProjectVO();
        vo.setId(project.getId());
        vo.setName(project.getName());
        vo.setSortOrder(project.getSortOrder());
        vo.setCreatedAt(project.getCreatedAt());
        vo.setUpdatedAt(project.getUpdatedAt());
        vo.setTags(tags.stream().map(this::toTagVO).collect(Collectors.toList()));
        return vo;
    }

    private TagVO toTagVO(Tag tag) {
        TagVO vo = new TagVO();
        vo.setId(tag.getId());
        vo.setName(tag.getName());
        vo.setIcon(tag.getIcon());
        vo.setSortOrder(tag.getSortOrder());
        return vo;
    }
}
