/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.AdditionalExpenses;
import com.upheadmanagment.millmitra.entity.Transport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AdditionalExpensesRepo extends JpaRepository<AdditionalExpenses, Long> {
    List<AdditionalExpenses> findAllByStateIdAndDeletedFalse(Long stateId);
    Optional<AdditionalExpenses> findByProductIdAndStateIdAndDeletedFalse(Long productId, Long stateId);
    boolean existsByProductIdAndStateIdAndDeletedFalse(Long productId, Long stateId);
    Optional<AdditionalExpenses> findByIdAndDeletedFalse(Long id);
    Page<AdditionalExpenses> findByDeletedFalse(Pageable pageable);
}
