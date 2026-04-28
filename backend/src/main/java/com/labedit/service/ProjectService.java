package com.labedit.service;

import com.labedit.common.exception.BusinessException;
import com.labedit.dto.CreateProjectRequest;
import com.labedit.dto.ProjectVO;
import com.labedit.dto.TagVO;
import com.labedit.entity.Project;
import com.labedit.entity.Tag;
import com.labedit.repository.ProjectRepository;
import com.labedit.repository.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final TagRepository tagRepository;

    public ProjectService(ProjectRepository projectRepository, TagRepository tagRepository) {
        this.projectRepository = projectRepository;
        this.tagRepository = tagRepository;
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
        return projectRepository.findByUserIdOrderBySortOrderAscCreatedAtDesc(userId)
                .stream()
                .map(this::toVO)
                .collect(Collectors.toList());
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
