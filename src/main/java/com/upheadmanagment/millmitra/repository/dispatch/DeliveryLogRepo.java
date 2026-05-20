/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.dispatch;

import com.upheadmanagment.millmitra.entity.dispatch.DeliveryLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryLogRepo extends JpaRepository<DeliveryLog, Long> {
    List<DeliveryLog> findAllByDispatchDeliveryId(Long dispatchDeliveryId);

    List<DeliveryLog> findAllByDispatchDeliveryIdIn(List<Long> dispatchDeliveryIds);

    List<DeliveryLog> findAllByDispatchDeliveryIdInAndDeletedFalse(List<Long> dispatchDeliveryIds);
}
