/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.contactmanagement;

import com.upheadmanagment.millmitra.entity.features.broker_app.contactmanagement.Retailer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface RetailerRepo extends JpaRepository<Retailer, Long> {

    Optional<Retailer> findByWhatsappNumber(String whatsappNumber);

    // Deleted items
    List<Retailer> findAllByDeletedFalse();

    Page<Retailer> findAllByDeletedFalse(Pageable pageable);

    Optional<Retailer> findByIdAndDeletedFalse(Long id);

    List<Retailer> findAllByAssociatedRegionAndDeletedFalse(Long associatedRegion);

    List<Retailer> findAllByAssociatedTraderInAndDeletedFalse(Collection<Long> traderIds);

    Page<Retailer> findAllByAssociatedTraderInAndDeletedFalse(Collection<Long> traderIds, Pageable pageable);

    List<Retailer> findAllByAssociatedRegionAndBlockFalseAndDeletedFalse(Long associatedRegion);

    List<Retailer> findAllByBlockFalseAndDeletedFalse();

    List<Retailer> findAllByIdInAndDeletedFalse(Collection<Long> id);

    List<Retailer> findAllByAssociatedTraderAndDeletedFalse(Long associatedTrader);
}
