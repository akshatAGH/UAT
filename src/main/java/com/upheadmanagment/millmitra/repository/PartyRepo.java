/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Broker;
import com.upheadmanagment.millmitra.entity.Party;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Optional;

@Repository
public interface PartyRepo extends JpaRepository<Party, Long> {
    Optional<Broker> findByWhatsappNumber(String whatsappNumber);

    @Query("SELECT m.name FROM Broker m WHERE m.id = :id")
    Optional<String> findNameById(@PathVariable(name = "id") Long id);

    List<Party> findAllByIsFavourite(boolean isFavourite);

    long count();
}
