/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.dispatch;

import com.upheadmanagment.millmitra.entity.dispatch.DispatchWeight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DispatchWeightRepo extends JpaRepository<DispatchWeight, Long> {
    boolean existsByDispatchDeliveryIdAndDeletedFalse(Long dispatchDeliveryId);

    Optional<DispatchWeight> findByDispatchDeliveryIdAndDeletedFalse(Long dispatchDeliveryId);

    List<DispatchWeight> findAllByDeletedFalse();
}
