/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.contactmanagement;

import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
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
public interface CustomerRepo extends JpaRepository<Customer, Long> {
    // Global
    long count();

    Optional<Customer> findByWhatsappNumber(String whatsappNumber);

    List<Customer> findAllByWhatsappNumberIn(List<String> whatsappNumbers);

    //    For Sales Part
    Optional<Customer> findByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    boolean existsByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    List<Customer> findAllByIdInAndStateAndBlockFalseAndSalesSupplierTrue(Collection<Long> ids, String state);

    List<Customer> findAllByIdNotInAndBlockFalseAndSalesSupplierTrue(Collection<Long> ids);

    List<Customer> findAllByIdNotInAndStateAndBlockFalseAndSalesSupplierTrue(Collection<Long> ids, String state);

    List<Customer> findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalse();

    List<Customer> findAllByFavouriteAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(boolean isFavourite);

    List<Customer> findAllByFavouriteAndStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(boolean isFavourite, String state);

    List<Customer> findAllByStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(String state);

    Page<Customer> findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalse(Pageable pageable);

    @Query("SELECT b FROM Customer b WHERE b.id IN :ids AND b.salesSupplier = true")
    List<Customer> findAllByIdAndSalesSupplierTrue(@Param("ids") List<Long> ids);

    @Query("SELECT b FROM Customer b WHERE b.salesSupplier = true AND b.deleted = false")
    Page<Customer> findAllAndSalesSupplierTrue(Pageable pageable);

    @Query("SELECT b FROM Customer b WHERE b.salesSupplier = true AND b.deleted = false AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Customer> searchAllBySalesSupplierTrue(@Param("search") String search, Pageable pageable);

    @Query("SELECT b FROM Customer b WHERE b.salesSupplier = true AND b.deleted = false AND (LOWER(b.name) LIKE LOWER(CONCAT('%', :search, '%')) OR b.whatsappNumber LIKE CONCAT('%', :search, '%') OR b.contactNumber LIKE CONCAT('%', :search, '%'))")
    List<Customer> searchAllBySalesSupplierTrueList(@Param("search") String search);

    List<Customer> findAllByDeletedFalse();

    @Query("SELECT c FROM Customer c WHERE c.deleted = false AND (LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) OR c.whatsappNumber LIKE CONCAT('%', :search, '%') OR c.contactNumber LIKE CONCAT('%', :search, '%'))")
    List<Customer> searchAllByDeletedFalseList(@Param("search") String search);

    Page<Customer> findAllByDeletedFalse(Pageable pageable);

    @Query("SELECT c FROM Customer c WHERE c.deleted = false AND (LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%')) OR c.whatsappNumber LIKE CONCAT('%', :search, '%') OR c.contactNumber LIKE CONCAT('%', :search, '%'))")
    Page<Customer> searchAllByDeletedFalse(@Param("search") String search, Pageable pageable);

    Optional<Customer> findByIdAndDeletedFalse(Long id);

    Optional<Customer> findByWhatsappNumberAndDeletedFalse(String whatsappNumber);

    // Distributor / Trader (moved from Party)
    Page<Customer> findAllByIdInAndDeletedFalse(Collection<Long> ids, Pageable pageable);

    List<Customer> findAllByIdInAndSalesSupplierTrueAndDeletedFalse(Collection<Long> ids);

    boolean  existsByIdAndDeletedFalse(Long customerId);
}
