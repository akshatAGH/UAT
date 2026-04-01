/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.order;

import com.upheadmanagment.millmitra.entity.features.broker_app.order.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepo extends JpaRepository<Payment, Long> {

    Optional<Payment> findByIdAndDeletedFalse(Long id);

    List<Payment> findByDeletedFalse();

    List<Payment> findByOrderIdAndDeletedFalse(Long orderId);

    List<Payment> findAllByOrderIdInAndDeletedFalse(Collection<Long> orderIds);
}

