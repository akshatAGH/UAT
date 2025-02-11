package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.UnloadingReport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface UnloadingReportRepo extends JpaRepository<UnloadingReport,Long> {

    @Query("SELECT COUNT(r) > 0 FROM UnloadingReport r WHERE r.id = :id")
    boolean unloadingReportExists(Long id);

    Page<UnloadingReport> findAllAndDeletedFalse(Pageable pageable);
}
