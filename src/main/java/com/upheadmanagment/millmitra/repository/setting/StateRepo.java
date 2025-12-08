/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.setting;

import com.upheadmanagment.millmitra.entity.settings.purchase.State;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StateRepo extends JpaRepository<State, Long> {
    @Query("SELECT s.id FROM State s WHERE LOWER(s.stateName) = LOWER(:stateName)")
    Optional<Long> findIdByStateNameIgnoreCase(@Param("stateName") String stateName);

    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN TRUE ELSE FALSE END FROM State s WHERE LOWER(s.stateName) = LOWER(:stateName)")
    boolean existsByStateNameIgnoreCase(@Param("stateName") String stateName);

    Optional<State> findByStateNameIgnoreCase(String stateName);

    Optional<State> findByIdAndDeletedFalse(Long id);

    Page<State> findAllByDeletedFalse(Pageable pageable);

    List<State> findAllByDeletedFalse();
}
