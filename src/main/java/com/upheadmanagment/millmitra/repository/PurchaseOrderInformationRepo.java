/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.PurchaseOrderInformation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public interface PurchaseOrderInformationRepo extends JpaRepository<PurchaseOrderInformation, Long> {
    Optional<PurchaseOrderInformation> findByProductSaudaResponseId(Long productSaudaResponseId);

    Optional<PurchaseOrderInformation> findByIdAndDeletedFalse(Long id);

    List<PurchaseOrderInformation> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime from, LocalDateTime to);
}
