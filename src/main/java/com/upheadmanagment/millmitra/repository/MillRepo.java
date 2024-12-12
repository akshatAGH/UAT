package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Mill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MillRepo extends JpaRepository<Mill,Long> {

    @Query("SELECT COUNT(r) > 0 FROM Mill r WHERE r.id = :id")
    boolean millDataExist(Long id);
}
