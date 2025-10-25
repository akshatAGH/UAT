package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ReceiptInformation;
import com.upheadmanagment.millmitra.enums.ReceiptType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReceiptInformationRepository extends JpaRepository<ReceiptInformation, Long> {
    Optional<ReceiptInformation> findTopByReceiptTypeAndDeletedFalseOrderByCreatedAtDesc(ReceiptType receiptType);

    List<ReceiptInformation> findAllByDeletedFalse();
}
