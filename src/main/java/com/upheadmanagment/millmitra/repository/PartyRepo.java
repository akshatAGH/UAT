/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Party;
import jakarta.servlet.http.Part;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Repository
public interface PartyRepo extends JpaRepository<Party, Long> {
    //    For Purchase Part
    Optional<Party> findByWhatsappNumberAndPurchaseSupplierTrue(String whatsappNumber);

    boolean existsByWhatsappNumberAndPurchaseSupplierTrue(String whatsappNumber);

    List<Party> findAllByIdInAndStateAndBlockFalseAndPurchaseSupplierTrue(Iterable<Long> ids, Long state);

    List<Party> findAllByIdNotInAndBlockFalseAndPurchaseSupplierTrue(Iterable<Long> ids);

    List<Party> findAllByIdNotInAndStateAndBlockFalseAndPurchaseSupplierTrue(Iterable<Long> ids, Long state);

    List<Party> findAllByBlockFalseAndPurchaseSupplierTrue();

    List<Party> findAllByIsFavouriteAndBlockFalseAndPurchaseSupplierTrue(boolean isFavourite);

    List<Party> findAllByIsFavouriteAndStateAndBlockFalseAndPurchaseSupplierTrue(boolean isFavourite, Long state);

    List<Party> findAllByStateAndBlockFalseAndPurchaseSupplierTrue(Long state);

    @Query(value = "SELECT * FROM party p WHERE JSON_CONTAINS(p.broker_ids, CAST(:brokerId AS JSON)) AND p.purchase_supplier = true", nativeQuery = true)
    List<Party> findAllByBrokerIdAndPurchaseSupplierTrue(@Param("brokerId") Long brokerId);

    List<Party> findAllByIdAndPurchaseSupplierTrue(Iterable<Long> ids);

    // Global
    long count();

    //    For Sales Part
    Optional<Party> findByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    boolean existsByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    List<Party> findAllByIdInAndStateAndBlockFalseAndSalesSupplierTrue(Iterable<Long> ids, Long state);

    List<Party> findAllByIdNotInAndBlockFalseAndSalesSupplierTrue(Iterable<Long> ids);

    List<Party> findAllByIdNotInAndStateAndBlockFalseAndSalesSupplierTrue(Iterable<Long> ids, Long state);

    List<Party> findAllByBlockFalseAndSalesSupplierTrue();

    List<Party> findAllByIsFavouriteAndBlockFalseAndSalesSupplierTrue(boolean isFavourite);

    List<Party> findAllByIsFavouriteAndStateAndBlockFalseAndSalesSupplierTrue(boolean isFavourite, Long state);

    List<Party> findAllByStateAndBlockFalseAndSalesSupplierTrue(Long state);

    @Query(value = "SELECT * FROM party p WHERE JSON_CONTAINS(p.broker_ids, CAST(:brokerId AS JSON)) AND p.sales_supplier = true", nativeQuery = true)
    List<Party> findAllByBrokerIdAndSalesSupplierTrue(@Param("brokerId") Long brokerId);

    List<Party> findAllByIdAndSalesSupplierTrue(Iterable<Long> ids);
}
