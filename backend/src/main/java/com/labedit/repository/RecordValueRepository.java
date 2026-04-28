package com.labedit.repository;

import com.labedit.entity.RecordValue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;

public interface RecordValueRepository extends JpaRepository<RecordValue, Long> {
    List<RecordValue> findByRecordId(Long recordId);

    void deleteByRecordId(Long recordId);

    List<RecordValue> findByRecordIdIn(List<Long> recordIds);

    @Query("SELECT rv FROM RecordValue rv JOIN Record r ON rv.recordId = r.id " +
           "WHERE rv.tagId = :tagId AND r.createdAt BETWEEN :start AND :end " +
           "ORDER BY r.createdAt ASC")
    List<RecordValue> findByTagIdAndDateRange(@Param("tagId") Long tagId,
                                               @Param("start") LocalDateTime start,
                                               @Param("end") LocalDateTime end);
}
