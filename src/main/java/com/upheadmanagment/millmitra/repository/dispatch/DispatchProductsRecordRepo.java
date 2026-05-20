/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.dispatch;

import com.upheadmanagment.millmitra.entity.dispatch.DispatchProductsRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DispatchProductsRecordRepo extends JpaRepository<DispatchProductsRecord, Long> {
    List<DispatchProductsRecord> findAllByDeliveryLogIdIn(List<Long> list);

    List<DispatchProductsRecord> findAllByDeliveryLogIdInAndDeletedFalse(List<Long> list);
}
