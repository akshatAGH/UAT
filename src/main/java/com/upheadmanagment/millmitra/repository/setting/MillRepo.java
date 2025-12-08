/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.setting;

import com.upheadmanagment.millmitra.entity.settings.Mill;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MillRepo extends JpaRepository<Mill, Long> {
    @Query("SELECT r FROM Mill r WHERE r.id IN :ids AND r.deleted = false")
    List<Mill> findAllByIdAndDeletedFalse(@Param("ids") List<Long> ids);

    Page<Mill> findAllByDeletedFalse(Pageable pageable);

    List<Mill> findAllByDeletedFalse();

    List<Mill> findAllByIdInAndDeletedFalse(List<Long> millIds);

    boolean existsByMillNameAndMillCityAndDeletedFalse(String millName, String millCity);

    boolean existsByMillNameHindiAndMillCityHindiAndDeletedFalse(String millNameHindi, String millCityHindi);

    boolean existsByIdAndDeletedFalse(Long id);

    Optional<Mill> findByIdAndDeletedFalse(Long millId);

    @Query("SELECT m.id FROM Mill m WHERE m.deleted = false")
    List<Long> findAllMillIds();

    @Query("SELECT m.id FROM Mill m WHERE m.id IN :millIds AND m.deleted = false")
    List<Long> findAllValidMillIds(@Param("millIds") List<Long> millIds);
}
