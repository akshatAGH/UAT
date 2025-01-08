/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Broker;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BrokerRepo extends JpaRepository<Broker, Long> {
    //    For Purchase Part
    Optional<Broker> findByWhatsappNumberAndPurchaseSupplierTrue(String whatsappNumber);

    boolean existsByWhatsappNumberAndPurchaseSupplierTrue(String whatsappNumber);

    List<Broker> findAllByIdInAndStateAndBlockFalseAndPurchaseSupplierTrue(Iterable<Long> ids, Long state);

    List<Broker> findAllByIdNotInAndBlockFalseAndPurchaseSupplierTrue(Iterable<Long> ids);

    List<Broker> findAllByIdNotInAndStateAndBlockFalseAndPurchaseSupplierTrue(Iterable<Long> ids, Long state);

    List<Broker> findAllByBlockFalseAndPurchaseSupplierTrue();

    List<Broker> findAllByIsFavouriteAndBlockFalseAndPurchaseSupplierTrue(boolean isFavourite);

    List<Broker> findAllByIsFavouriteAndStateAndBlockFalseAndPurchaseSupplierTrue(boolean isFavourite, Long state);

    List<Broker> findAllByStateAndBlockFalseAndPurchaseSupplierTrue(Long state);

    List<Broker> findAllByIdAndPurchaseSupplierTrue(Iterable<Long> ids);
    // Global
    long count();
    Optional<Broker> findByWhatsappNumber(String whatsappNumber);

    //    For Sales Part
    Optional<Broker> findByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    boolean existsByWhatsappNumberAndSalesSupplierTrue(String whatsappNumber);

    List<Broker> findAllByIdInAndStateAndBlockFalseAndSalesSupplierTrue(Iterable<Long> ids, Long state);

    List<Broker> findAllByIdNotInAndBlockFalseAndSalesSupplierTrue(Iterable<Long> ids);

    List<Broker> findAllByIdNotInAndStateAndBlockFalseAndSalesSupplierTrue(Iterable<Long> ids, Long state);

    List<Broker> findAllByBlockFalseAndSalesSupplierTrue();

    List<Broker> findAllByIsFavouriteAndBlockFalseAndSalesSupplierTrue(boolean isFavourite);

    List<Broker> findAllByIsFavouriteAndStateAndBlockFalseAndSalesSupplierTrue(boolean isFavourite, Long state);

    List<Broker> findAllByStateAndBlockFalseAndSalesSupplierTrue(Long state);

    Page<Broker> findAllAndSalesSupplierTrue(Pageable pageable);

    List<Broker> findAllByIdAndSalesSupplierTrue(Iterable<Long> ids);
}
