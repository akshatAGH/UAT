/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Broker;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BrokerRepo extends JpaRepository<Broker, Long> {
    Optional<Broker> findByWhatsappNumber(String whatsappNumber);
    boolean existsByWhatsappNumber(String whatsappNumber);

    List<Broker> findAllByIdInAndStateAndBlockFalse(Iterable<Long> ids, Long state);
    List<Broker> findAllByIdNotInAndBlockFalse(Iterable<Long> ids);
    List<Broker> findAllByIdNotInAndStateAndBlockFalse(Iterable<Long> ids, Long state);

    List<Broker> findAllByBlockFalse();

    List<Broker> findAllByIsFavouriteAndBlockFalse(boolean isFavourite);

    List<Broker> findAllByIsFavouriteAndStateAndBlockFalse(boolean isFavourite, Long state);

    List<Broker> findAllByStateAndBlockFalse(Long state);

    long count();

    List<Broker> findAllByBlockFalseAndSalesSupplierTrue();
}
