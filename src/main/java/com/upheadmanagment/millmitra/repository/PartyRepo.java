/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Party;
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
public interface PartyRepo extends JpaRepository<Party, Long> {
    //    For Purchase Part
    Optional<Party> findByWhatsappNumberAndPurchaseSupplierTrue(String whatsappNumber);

    boolean existsByWhatsappNumberAndPurchaseSupplierTrue(String whatsappNumber);

    List<Party> findAllByIdInAndStateAndBlockFalseAndPurchaseSupplierTrue(Collection<Long> ids, Long state);

    List<Party> findAllByIdNotInAndBlockFalseAndPurchaseSupplierTrue(Collection<Long> ids);

    List<Party> findAllByIdNotInAndStateAndBlockFalseAndPurchaseSupplierTrue(Collection<Long> ids, Long state);

    List<Party> findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse();

    List<Party> findAllByFavouriteAndBlockFalseAndPurchaseSupplierTrue(boolean isFavourite);

    List<Party> findAllByFavouriteAndStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(boolean isFavourite, Long state);

    List<Party> findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(Long state);

    @Query(value = "SELECT * FROM party p WHERE JSON_CONTAINS(p.broker_ids, CAST(:brokerId AS JSON)) AND p.purchase_supplier = true", nativeQuery = true)
    List<Party> findAllByBrokerIdAndPurchaseSupplierTrue(@Param("brokerId") Long brokerId);

    @Query("SELECT b FROM Party b WHERE b.purchaseSupplier = true AND b.deleted = false")
    Page<Party> findAllAndPurchaseSupplierTrue(Pageable pageable);

    @Query("SELECT b FROM Party b WHERE b.id IN :ids AND b.purchaseSupplier = true AND b.deleted = false")
    List<Party> findAllByIdAndPurchaseSupplierTrue(@Param("ids") List<Long> ids);

    // Global
    long count();

    Optional<Party> findByWhatsappNumber(String whatsappNumber);

    //    For Sales Part
    Optional<Party> findByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    boolean existsByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    List<Party> findAllByIdInAndStateAndBlockFalseAndSalesSupplierTrue(Collection<Long> ids, Long state);

    List<Party> findAllByIdNotInAndBlockFalseAndSalesSupplierTrue(Collection<Long> ids);

    List<Party> findAllByIdNotInAndStateAndBlockFalseAndSalesSupplierTrue(Collection<Long> ids, Long state);

    List<Party> findAllByBlockFalseAndSalesSupplierTrue();

    List<Party> findAllByFavouriteAndBlockFalseAndSalesSupplierTrue(boolean isFavourite);

    List<Party> findAllByFavouriteAndStateAndBlockFalseAndSalesSupplierTrue(boolean isFavourite, Long state);

    List<Party> findAllByStateAndBlockFalseAndSalesSupplierTrue(Long state);

    @Query(value = "SELECT * FROM party p WHERE JSON_CONTAINS(p.broker_ids, CAST(:brokerId AS JSON)) AND p.purchase_supplier = true", nativeQuery = true)
    List<Party> findAllByBrokerIdAndSalesSupplierTrue(@Param("brokerId") Long brokerId);

    @Query("SELECT b FROM Party b WHERE b.id IN :ids AND b.salesSupplier = true")
    List<Party> findAllByIdAndSalesSupplierTrue(@Param("ids") List<Long> ids);

    @Query("SELECT b FROM Party b WHERE b.salesSupplier = true")
    Page<Party> findAllAndSalesSupplierTrue(Pageable pageable);

    Optional<Party> findByIdAndDeletedFalse(Long id);
}
