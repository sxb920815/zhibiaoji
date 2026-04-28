package com.labedit.repository;

import com.labedit.entity.SystemConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SystemConfigRepository extends JpaRepository<SystemConfig, Long> {

    List<SystemConfig> findByTypeOrderByCreatedAtDesc(String type);

    Optional<SystemConfig> findByTypeAndEnabledTrue(String type);

    @Modifying
    @Query("UPDATE SystemConfig c SET c.enabled = false WHERE c.type = :type AND c.id != :id")
    int disableOtherByTypeAndId(@Param("type") String type, @Param("id") Long id);

    boolean existsByTypeAndEnabledTrue(String type);
}
