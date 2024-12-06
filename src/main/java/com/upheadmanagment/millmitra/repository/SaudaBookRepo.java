/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.SaudaBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Repository
public interface SaudaBookRepo extends JpaRepository<SaudaBook, Long> {

    @Query("SELECT price FROM SaudaBook WHERE id = :id")
    BigDecimal collectBasePrice(@PathVariable(name = "id") Long id);

    @Query("SELECT deliveryDate FROM SaudaBook WHERE id = :id")
    LocalDateTime findDeliveryDateById(@PathVariable(name = "id") Long id);
}
