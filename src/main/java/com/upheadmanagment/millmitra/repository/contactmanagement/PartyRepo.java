/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.contactmanagement;

import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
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

    List<Party> findAllByIdInAndStateAndBlockFalseAndPurchaseSupplierTrue(Collection<Long> ids, String state);

    List<Party> findAllByIdNotInAndBlockFalseAndPurchaseSupplierTrue(Collection<Long> ids);

    List<Party> findAllByIdNotInAndStateAndBlockFalseAndPurchaseSupplierTrue(Collection<Long> ids, String state);

    List<Party> findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse();

    List<Party> findAllByFavouriteAndBlockFalseAndPurchaseSupplierTrue(boolean isFavourite);

    List<Party> findAllByFavouriteAndStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(boolean isFavourite, String state);

    List<Party> findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(String state);

    @Query(value = "SELECT * FROM party p WHERE JSON_CONTAINS(p.broker_ids, CAST(:brokerId AS JSON)) AND p.purchase_supplier = true", nativeQuery = true)
    List<Party> findAllByBrokerIdAndPurchaseSupplierTrue(@Param("brokerId") Long brokerId);

    @Query("SELECT b FROM Party b WHERE b.purchaseSupplier = true AND b.deleted = false")
    Page<Party> findAllAndPurchaseSupplierTrue(Pageable pageable);

    @Query("SELECT b FROM Party b WHERE b.purchaseSupplier = true AND b.deleted = false AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Party> searchAllByPurchaseSupplierTrue(@Param("search") String search, Pageable pageable);

    @Query("SELECT b FROM Party b WHERE b.purchaseSupplier = true AND b.deleted = false AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    List<Party> searchAllByPurchaseSupplierTrueList(@Param("search") String search);

    @Query("SELECT b FROM Party b WHERE b.id IN :ids AND b.purchaseSupplier = true AND b.deleted = false")
    List<Party> findAllByIdAndPurchaseSupplierTrue(@Param("ids") List<Long> ids);

    // Global
    long count();

    Optional<Party> findByWhatsappNumber(String whatsappNumber);

    List<Party> findAllByBlockFalseAndSalesSupplierTrue();

    List<Party> findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalse();

    Optional<Party> findByIdAndDeletedFalse(Long id);

    boolean existsByTallyPartyLedgerAndDeletedFalse(String tallyPartyLedger);

    boolean existsByTallyPartyLedgerAndIdNotAndDeletedFalse(String tallyPartyLedger, Long id);

    Optional<Party> findByWhatsappNumberAndIdNotAndDeletedFalse(String whatsappNumber, Long id);

    Optional<Party> findByWhatsappNumberAndDeletedFalse(String whatsappNumber);

    @Query("SELECT p FROM Party p WHERE (p.name = :name OR p.tallyPartyLedger = :name) AND p.deleted = false")
    Optional<Party> findByNameOrTallyPartyLedgerAndDeletedFalse(String name);
}
