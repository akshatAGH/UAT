/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.DispatchDelivery;
import com.upheadmanagment.millmitra.enums.DispatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface DispatchDeliveryRepo extends JpaRepository<DispatchDelivery, Long> {

    List<DispatchDelivery> findAllByCreatedAtBetween(LocalDateTime startDate, LocalDateTime endDate);

    List<DispatchDelivery> findAllByCreatedByIn(List<Long> userIds);

    List<DispatchDelivery> findAllByStatus(DispatchStatus status);
}
