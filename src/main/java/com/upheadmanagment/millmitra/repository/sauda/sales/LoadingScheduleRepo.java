package com.upheadmanagment.millmitra.repository.sauda.sales;

import com.upheadmanagment.millmitra.entity.sauda.sales.LoadingSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LoadingScheduleRepo extends JpaRepository<LoadingSchedule, Long> {
    List<LoadingSchedule> findAllBySaudaIdAndDeletedFalse(Long saudaId);
}
