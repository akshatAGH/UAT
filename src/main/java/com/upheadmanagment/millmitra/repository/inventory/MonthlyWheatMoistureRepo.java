/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.MonthlyWheatMoisture;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MonthlyWheatMoistureRepo extends JpaRepository<MonthlyWheatMoisture, Long> {

    Optional<MonthlyWheatMoisture> findByYearAndMonthAndDeletedFalse(Integer year, Integer month);
}

