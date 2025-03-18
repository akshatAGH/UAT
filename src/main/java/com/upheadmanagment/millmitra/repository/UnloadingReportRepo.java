package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.UnloadingReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UnloadingReportRepo extends JpaRepository<UnloadingReport, Long> {

    @Query("SELECT COUNT(r) > 0 FROM UnloadingReport r WHERE r.id = :id")
    boolean unloadingReportExists(Long id);

    Page<UnloadingReport> findByDeletedFalse(Pageable pageable);

    List<UnloadingReport> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime startDate, LocalDateTime endDate);

    List<UnloadingReport> findAllByTotalBagsIsNotNullAndTotalBagsGreaterThanAndCreatedAtBetweenAndDeletedFalse(Long totalBagsIsGreaterThan, LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);

}
