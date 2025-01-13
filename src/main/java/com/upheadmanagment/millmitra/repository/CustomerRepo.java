/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Customer;
import com.upheadmanagment.millmitra.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Repository
public interface CustomerRepo extends JpaRepository<Customer, Long> {
    // Global
    long count();
    Optional<Customer> findByWhatsappNumber(String whatsappNumber);

    //    For Sales Part
    Optional<Customer> findByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    boolean existsByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    List<Customer> findAllByIdInAndStateAndBlockFalseAndSalesSupplierTrue(Iterable<Long> ids, Long state);

    List<Customer> findAllByIdNotInAndBlockFalseAndSalesSupplierTrue(Iterable<Long> ids);

    List<Customer> findAllByIdNotInAndStateAndBlockFalseAndSalesSupplierTrue(Iterable<Long> ids, Long state);

    List<Customer> findAllByBlockFalseAndSalesSupplierTrue();

    List<Customer> findAllByIsFavouriteAndBlockFalseAndSalesSupplierTrue(boolean isFavourite);

    List<Customer> findAllByIsFavouriteAndStateAndBlockFalseAndSalesSupplierTrue(boolean isFavourite, Long state);

    List<Customer> findAllByStateAndBlockFalseAndSalesSupplierTrue(Long state);

    @Query("SELECT b FROM Customer b WHERE b.id IN :ids AND b.salesSupplier = true")
    List<Customer> findAllByIdAndSalesSupplierTrue(@Param("ids") List<Long> ids);

    @Query("SELECT b FROM Customer b WHERE b.salesSupplier = true")
    Page<Customer> findAllAndSalesSupplierTrue(Pageable pageable);

    List<Customer> findAllBySalesSupplierTrue();
}
