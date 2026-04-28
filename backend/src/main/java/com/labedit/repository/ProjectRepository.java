package com.labedit.repository;

import com.labedit.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findByUserIdOrderBySortOrderAscCreatedAtDesc(Long userId);
    long countByUserId(Long userId);
}
