/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.WheatProductionConsumption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface WheatProductionConsumptionRepo extends JpaRepository<WheatProductionConsumption, Long> {

    Optional<WheatProductionConsumption> findByShiftIdAndDeletedFalse(String shiftId);

    List<WheatProductionConsumption> findAllByConsumptionDateAndDeletedFalse(LocalDate date);

    List<WheatProductionConsumption> findAllByConsumptionDateBetweenAndDeletedFalse(LocalDate from, LocalDate to);
}

