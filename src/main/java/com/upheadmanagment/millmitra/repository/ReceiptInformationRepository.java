package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ReceiptInformation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReceiptInformationRepository extends JpaRepository<ReceiptInformation, Long> {
    // Basic CRUD is provided automatically
}
