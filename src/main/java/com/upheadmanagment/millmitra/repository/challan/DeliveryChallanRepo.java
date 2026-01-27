/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.challan;

import com.upheadmanagment.millmitra.entity.challan.DeliveryChallan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

@Repository
public interface DeliveryChallanRepo extends JpaRepository<DeliveryChallan, Long> {
    Optional<DeliveryChallan> findByChallanNumber(String challanNumber);

    Collection<DeliveryChallan> findAllByCreatedAtBetweenAndDeletedFalse(LocalDateTime createdAtAfter, LocalDateTime createdAtBefore);
}
