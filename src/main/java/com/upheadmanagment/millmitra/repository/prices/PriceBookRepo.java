/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.prices;

import com.upheadmanagment.millmitra.entity.prices.PriceBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PriceBookRepo extends JpaRepository<PriceBook, Long> {
    boolean existsByStateId(Long stateId);

    @Query("SELECT MAX(p.updatedAt) FROM PriceBook p")
    LocalDateTime findLastUpdateTime();

    List<PriceBook> findAllByDeletedFalse();

    List<PriceBook> findAllByMillIdInAndDeletedFalse(Collection<Long> millIds);

    List<PriceBook> findAllByStateId(Long stateId);

    Optional<PriceBook> findByStateIdAndMillId(Long stateId, Long millId);
    
}
