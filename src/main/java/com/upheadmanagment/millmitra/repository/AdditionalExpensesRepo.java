/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.AdditionalExpenses;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdditionalExpensesRepo extends JpaRepository<AdditionalExpenses, Long> {
    List<AdditionalExpenses> findAllByStateIdAndDeletedFalse(Long stateId);
    AdditionalExpenses findByProductIdAndStateIdAndDeletedFalse(Long productId, Long stateId);
    boolean existsByProductIdAndStateIdAndDeletedFalse(Long productId, Long stateId);
}
