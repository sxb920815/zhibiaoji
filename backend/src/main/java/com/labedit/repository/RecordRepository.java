package com.labedit.repository;

import com.labedit.entity.Record;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface RecordRepository extends JpaRepository<Record, Long> {
    List<Record> findByProjectIdOrderByCreatedAtDesc(Long projectId);

    List<Record> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserId(Long userId);

    @Query("SELECT r FROM Record r WHERE r.projectId = :projectId AND r.createdAt BETWEEN :start AND :end ORDER BY r.createdAt DESC")
    List<Record> findByProjectIdAndDateRange(@Param("projectId") Long projectId,
                                              @Param("start") LocalDateTime start,
                                              @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(r) FROM Record r WHERE r.userId = :userId AND r.createdAt >= :since")
    long countByUserIdAndCreatedAtAfter(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    @Query("SELECT r.userId, COUNT(r) FROM Record r GROUP BY r.userId")
    List<Object[]> countGroupByUserId();

    @Query("SELECT FUNCTION('DATE', r.createdAt), COUNT(r) FROM Record r WHERE r.createdAt BETWEEN :start AND :end GROUP BY FUNCTION('DATE', r.createdAt) ORDER BY FUNCTION('DATE', r.createdAt)")
    List<Object[]> countByDateRangeGroupByDate(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    long countByCreatedAtAfter(LocalDateTime since);
}
