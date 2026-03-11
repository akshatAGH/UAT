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
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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

    @Query("SELECT r FROM Retailer r WHERE r.deleted = false AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%')) OR r.whatsappNumber LIKE CONCAT('%', :search, '%') OR r.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Retailer> searchAllByDeletedFalse(@Param("search") String search, Pageable pageable);

    @Query("SELECT r FROM Retailer r WHERE r.deleted = false AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%')) OR r.whatsappNumber LIKE CONCAT('%', :search, '%') OR r.contactNumber LIKE CONCAT('%', :search, '%'))")
    List<Retailer> searchAllByDeletedFalseList(@Param("search") String search);

    Optional<Retailer> findByIdAndDeletedFalse(Long id);

    List<Retailer> findAllByAssociatedRegionAndDeletedFalse(Long associatedRegion);

    List<Retailer> findAllByAssociatedTraderInAndDeletedFalse(Collection<Long> traderIds);

    @Query("SELECT r FROM Retailer r WHERE r.associatedTrader = :traderId AND r.deleted = false")
    List<Retailer> findAllByAssociatedTraderAndDeletedFalse(@Param("traderId") Long traderId);

    Page<Retailer> findAllByAssociatedTraderInAndDeletedFalse(Collection<Long> traderIds, Pageable pageable);

    List<Retailer> findAllByAssociatedRegionAndBlockFalseAndDeletedFalse(Long associatedRegion);

    List<Retailer> findAllByBlockFalseAndDeletedFalse();

    List<Retailer> findAllByIdInAndDeletedFalse(Collection<Long> id);

    @Query("SELECT r FROM Retailer r WHERE r.deleted = false AND r.associatedTrader IN :traderIds AND (LOWER(r.name) LIKE LOWER(CONCAT('%', :search, '%')) OR r.whatsappNumber LIKE CONCAT('%', :search, '%') OR r.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Retailer> searchAllByAssociatedTraderInAndDeletedFalse(@Param("traderIds") Collection<Long> traderIds, @Param("search") String search, Pageable pageable);

}
