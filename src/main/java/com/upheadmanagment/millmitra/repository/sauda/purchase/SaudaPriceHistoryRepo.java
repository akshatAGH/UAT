/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.purchase;

import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaPriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for {@link SaudaPriceHistory} – price-change audit trail for committed saudas.
 *
 * @author SUNIT MAL
 * @since 08-05-26
 */
@Repository
public interface SaudaPriceHistoryRepo extends JpaRepository<SaudaPriceHistory, Long> {

    /**
     * Fetch all price-change records for a given {@code saudaBookId}, newest first.
     */
    List<SaudaPriceHistory> findAllBySaudaBookIdAndDeletedFalseOrderByChangedAtDesc(Long saudaBookId);

    /**
     * Fetch all price-change records for a given human-readable {@code saudaId}, newest first.
     */
    List<SaudaPriceHistory> findAllBySaudaIdAndDeletedFalseOrderByChangedAtDesc(String saudaId);
}

