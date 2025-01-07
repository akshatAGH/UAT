/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Party;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PartyRepo extends JpaRepository<Party, Long> {
    Optional<Party> findByWhatsappNumber(String whatsappNumber);
    boolean existsByWhatsappNumber(String whatsappNumber);

    List<Party> findAllByIdInAndStateAndBlockFalse(Iterable<Long> ids, Long state);
    List<Party> findAllByIdNotInAndBlockFalse(Iterable<Long> ids);
    List<Party> findAllByIdNotInAndStateAndBlockFalse(Iterable<Long> ids, Long state);

    List<Party> findAllByBlockFalse();

    List<Party> findAllByBlockFalseAndSalesSupplierTrue();
    List<Party> findAllByBlockFalseAndPurchaseSupplierTrue();

    List<Party> findAllByIsFavouriteAndBlockFalse(boolean isFavourite);

    List<Party> findAllByIsFavouriteAndStateAndBlockFalse(boolean isFavourite, Long state);

    List<Party> findAllByStateAndBlockFalse(Long state);

    long count();

    @Query(value = "SELECT * FROM party p WHERE JSON_CONTAINS(p.broker_ids, CAST(:brokerId AS JSON))", nativeQuery = true)
    List<Party> findAllByBrokerId(@Param("brokerId") Long brokerId);
}
