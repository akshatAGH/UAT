/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ShipmentWeight;
import com.upheadmanagment.millmitra.enums.WeightType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ShipmentWeightRepo extends JpaRepository<ShipmentWeight, Long> {
    boolean existsByShipmentId(Long shipmentId);
    Optional<ShipmentWeight> findByShipmentIdAndShipmentWeightType(Long shipmentId, WeightType shipmentWeightType);
}
