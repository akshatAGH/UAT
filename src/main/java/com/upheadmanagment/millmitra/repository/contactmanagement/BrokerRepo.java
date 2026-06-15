/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.contactmanagement;

import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface BrokerRepo extends JpaRepository<Broker, Long> {
    //    For Purchase Part
    Optional<Broker> findByWhatsappNumberAndPurchaseSupplierTrue(String whatsappNumber);

    boolean existsByWhatsappNumberAndPurchaseSupplierTrue(String whatsappNumber);

    List<Broker> findAllByIdInAndStateAndBlockFalseAndPurchaseSupplierTrue(Collection<Long> ids, String state);

    List<Broker> findAllByIdNotInAndBlockFalseAndPurchaseSupplierTrue(Collection<Long> ids);

    List<Broker> findAllByIdNotInAndStateAndBlockFalseAndPurchaseSupplierTrue(Collection<Long> ids, String state);

    List<Broker> findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse();

    List<Broker> findAllByFavouriteAndBlockFalseAndPurchaseSupplierTrue(boolean isFavourite);

    List<Broker> findAllByFavouriteAndStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(boolean isFavourite, String state);

    List<Broker> findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(String state);

    @Query("SELECT b FROM Broker b WHERE b.purchaseSupplier = true AND b.deleted = false")
    Page<Broker> findAllAndPurchaseSupplierTrueAndDeletedFalse(Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.purchaseSupplier = true AND b.deleted = false AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Broker> searchAllByPurchaseSupplierTrue(@Param("search") String search, Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.purchaseSupplier = true AND b.deleted = false AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    List<Broker> searchAllByPurchaseSupplierTrueList(@Param("search") String search);

    @Query("SELECT b FROM Broker b WHERE b.id IN :ids AND b.purchaseSupplier = true AND b.deleted = false")
    List<Broker> findAllByIdAndPurchaseSupplierTrue(@Param("ids") List<Long> ids);

    // Global
    long count();

    Optional<Broker> findByWhatsappNumber(String whatsappNumber);

    Optional<Broker> findByWhatsappNumberAndIdNotAndDeletedFalse(String whatsappNumber, Long id);

    //    For Sales Part
    Optional<Broker> findByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    boolean existsByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);


    List<Broker> findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalseAndDeletedFalse();

    List<Broker> findAllByFavouriteAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(boolean isFavourite);

    List<Broker> findAllByFavouriteAndStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(boolean isFavourite, String state);

    List<Broker> findAllByStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(String state);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.deleted = false")
    Page<Broker> findAllAndSalesSupplierTrue(Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.deleted = false AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Broker> searchAllBySalesSupplierTrue(@Param("search") String search, Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.deleted = false AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    List<Broker> searchAllBySalesSupplierTrueList(@Param("search") String search);

    @Query("SELECT b FROM Broker b WHERE b.id IN :ids AND b.salesSupplier = true AND b.deleted = false")
    List<Broker> findAllByIdAndSalesSupplierTrue(@Param("ids") Collection<Long> ids);


    Optional<Broker> findByIdAndDeletedFalse(Long id);

    List<Broker> findAllByDeletedFalse();

    @Query("SELECT b FROM Broker b WHERE b.deleted = false AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    List<Broker> searchAllByDeletedFalseList(@Param("search") String search);

    boolean existsByTallyBrokerCodePurchaseAndDeletedFalse(String tallyBrokerCodePurchase);

    Optional<Broker> findByWhatsappNumberAndDeletedFalse(String whatsappNumber);

    // --- Sales Broker (Retailer) queries ---

    List<Broker> findAllBySalesSupplierTrueAndDeletedFalse();

    List<Broker> findAllByAssociatedRegionAndSalesSupplierTrueAndDeletedFalse(Long associatedRegion);

    List<Broker> findAllByAssociatedRegionAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(Long associatedRegion);

    List<Broker> findAllByAssociatedTraderInAndSalesSupplierTrueAndDeletedFalse(Collection<Long> traderIds);

    Page<Broker> findAllByAssociatedTraderInAndSalesSupplierTrueAndDeletedFalseAndRetailerTrue(Collection<Long> traderIds, Pageable pageable);

    List<Broker> findAllByAssociatedTraderAndSalesSupplierTrueAndDeletedFalse(Long associatedTrader);

    List<Broker> findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalse();

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.deleted = false AND b.retailer = true AND b.associatedTrader IN :traderIds AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Broker> searchAllByAssociatedTraderInAndSalesSupplierTrueAndDeletedFalse(@Param("traderIds") Collection<Long> traderIds, @Param("search") String search, Pageable pageable);

    // --- Date-range-aware paginated queries (createdAt filter pushed to DB so pagination is unaffected) ---

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.deleted = false AND b.retailer = true " +
            "AND (:from IS NULL OR b.createdAt >= :from) AND (:to IS NULL OR b.createdAt <= :to)")
    Page<Broker> findAllAndSalesSupplierTrueWithDateRange(
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.deleted = false AND b.retailer = true " +
            "AND (:from IS NULL OR b.createdAt >= :from) AND (:to IS NULL OR b.createdAt <= :to) " +
            "AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Broker> searchAllBySalesSupplierTrueWithDateRange(
            @Param("search") String search, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.deleted = false AND b.retailer = true " +
            "AND b.associatedTrader IN :traderIds " +
            "AND (:from IS NULL OR b.createdAt >= :from) AND (:to IS NULL OR b.createdAt <= :to)")
    Page<Broker> findAllByAssociatedTraderInAndSalesSupplierTrueWithDateRange(
            @Param("traderIds") Collection<Long> traderIds, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.deleted = false AND b.retailer = true " +
            "AND b.associatedTrader IN :traderIds " +
            "AND (:from IS NULL OR b.createdAt >= :from) AND (:to IS NULL OR b.createdAt <= :to) " +
            "AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Broker> searchAllByAssociatedTraderInAndSalesSupplierTrueWithDateRange(
            @Param("traderIds") Collection<Long> traderIds, @Param("search") String search,
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    // --- Retailer-filter-aware sales broker queries (retailer = false) ---

    List<Broker> findAllByBlockFalseAndSalesSupplierTrueAndRetailerFalseAndDeletedFalse();

    List<Broker> findAllByStateAndBlockFalseAndSalesSupplierTrueAndRetailerFalseAndDeletedFalse(String state);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.retailer = false AND b.deleted = false")
    Page<Broker> findAllAndSalesSupplierTrueAndRetailerFalse(Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.retailer = false AND b.deleted = false " +
            "AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Broker> searchAllBySalesSupplierTrueAndRetailerFalse(@Param("search") String search, Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.retailer = false AND b.deleted = false " +
            "AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    List<Broker> searchAllBySalesSupplierTrueAndRetailerFalseList(@Param("search") String search);

    // --- Retailer queries (retailer = true) ---

    List<Broker> findAllByBlockFalseAndSalesSupplierTrueAndRetailerTrueAndDeletedFalse();

    List<Broker> findAllByStateAndBlockFalseAndSalesSupplierTrueAndRetailerTrueAndDeletedFalse(String state);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.retailer = true AND b.deleted = false")
    Page<Broker> findAllAndSalesSupplierTrueAndRetailerTrue(Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.retailer = true AND b.deleted = false " +
            "AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Broker> searchAllBySalesSupplierTrueAndRetailerTrue(@Param("search") String search, Pageable pageable);

    @Query("SELECT b FROM Broker b WHERE b.salesSupplier = true AND b.retailer = true AND b.deleted = false " +
            "AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    List<Broker> searchAllBySalesSupplierTrueAndRetailerTrueList(@Param("search") String search);

    List<Broker> findAllByAssociatedTraderAndBlockFalseAndSalesSupplierTrueAndRetailerTrueAndDeletedFalse(Long associatedTrader);
}
