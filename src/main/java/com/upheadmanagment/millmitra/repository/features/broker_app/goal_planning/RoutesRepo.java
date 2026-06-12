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
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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
    @Query("""
            SELECT r FROM Routes r WHERE  r.deleted = false AND (:search IS NULL OR
                        (LOWER(r.routeName) LIKE LOWER(CONCAT('%', :search, '%'))) OR
                        (LOWER(r.areaCovered) LIKE LOWER(CONCAT('%', :search, '%'))))
            """)
    Page<Routes> findAllByDeletedFalse(Pageable pageable, @Param("search") String search);

    @Query("""
            SELECT r FROM Routes r WHERE r.millId IN :millIds AND r.deleted = false AND (:search IS NULL OR
                        (LOWER(r.routeName) LIKE LOWER(CONCAT('%', :search, '%'))) OR
                        (LOWER(r.areaCovered) LIKE LOWER(CONCAT('%', :search, '%'))))
            """)
    Page<Routes> findAllByMillIdInAndDeletedFalse(
            @Param("millIds") Collection<Long> millIds,
            @Param("search") String search,
            Pageable pageable);

    List<Routes> findByIdInAndDeletedFalse(Collection<Long> ids);
}
