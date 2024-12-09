package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.DeliveryDate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DeliveryDateRepo extends JpaRepository<DeliveryDate, Long> {
    boolean existsById(Long id);
}
