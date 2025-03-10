/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.DispatchDelivery;
import com.upheadmanagment.millmitra.enums.DispatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface DispatchDeliveryRepo extends JpaRepository<DispatchDelivery, Long> {

    List<DispatchDelivery> findAllByCreatedAtBetweenAndCreatedByInAndDeletedFalse(LocalDateTime startDate, LocalDateTime endDate, List<Long> userIds);

    List<DispatchDelivery> findAllByCreatedByIn(List<Long> userIds);

    List<DispatchDelivery> findAllByStatus(DispatchStatus status);
}
