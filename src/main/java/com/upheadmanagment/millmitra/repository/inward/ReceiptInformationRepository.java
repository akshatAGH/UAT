package com.upheadmanagment.millmitra.repository.inward;

import com.upheadmanagment.millmitra.entity.settings.purchase.ReceiptInformation;
import com.upheadmanagment.millmitra.enums.purchase.ReceiptType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReceiptInformationRepository extends JpaRepository<ReceiptInformation, Long> {
    Optional<ReceiptInformation> findTopByReceiptTypeAndDeletedFalseOrderByCreatedAtDesc(ReceiptType receiptType);

    List<ReceiptInformation> findAllByDeletedFalse();
}
