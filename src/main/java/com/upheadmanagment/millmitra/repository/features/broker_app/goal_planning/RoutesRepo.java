/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning;

import com.upheadmanagment.millmitra.entity.features.broker_app.route.Routes;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * RoutesRepo repository interface for managing Routes entities.
 *
 * @author SUNIT MAL
 * @since 09-12-25
 */
@Repository
public interface RoutesRepo extends JpaRepository<Routes, Long> {
    Optional<Routes> findByIdAndDeletedFalse(Long id);

    List<Routes> findAllByDeletedFalse();

    // Paginated queries
    Page<Routes> findAllByDeletedFalse(Pageable pageable);

    Page<Routes> findAllByMillIdInAndDeletedFalse(Collection<Long> millIds, Pageable pageable);
}
