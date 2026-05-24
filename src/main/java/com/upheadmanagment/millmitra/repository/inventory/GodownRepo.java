/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inventory;

import com.upheadmanagment.millmitra.entity.inventory.Godown;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GodownRepo extends JpaRepository<Godown, Long> {

    Optional<Godown> findByIdAndDeletedFalse(Long id);

    Optional<Godown> findByCodeAndDeletedFalse(String code);

    boolean existsByCodeAndDeletedFalse(String code);

    List<Godown> findAllByDeletedFalse();

    List<Godown> findAllByDeletedFalseAndIsActiveTrue();

    Page<Godown> findAllByDeletedFalse(Pageable pageable);

    @Query("""
                SELECT g FROM Godown g
                WHERE g.deleted = false
                  AND (
                       :search IS NULL OR
                       lower(g.name) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.nameHindi) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.code) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.location) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.locationHindi) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.description) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.descriptionHindi) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.contactPerson) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.contactNumber) LIKE lower(concat('%', :search, '%'))
                  )
            """)
    List<Godown> collectAllBySearching(@Param("search") String search);

    @Query("""
                SELECT g FROM Godown g
                WHERE g.deleted = false
                  AND (
                       :search IS NULL OR
                       lower(g.name) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.nameHindi) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.code) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.location) LIKE lower(concat('%', :search, '%')) OR
                       lower(g.locationHindi) LIKE lower(concat('%', :search, '%'))
                  )
            """)
    Page<Godown> collectAllBySearchingPageable(@Param("search") String search, Pageable pageable);

    // Mill-based filtering methods
    @Query(value = "SELECT * FROM godown g " +
            "WHERE g.deleted = false " +
            "AND ((:search IS NULL OR " +
            "      lower(g.name) LIKE lower(concat('%', :search, '%')) OR " +
            "      lower(g.code) LIKE lower(concat('%', :search, '%')) OR " +
            "      lower(g.location) LIKE lower(concat('%', :search, '%'))) " +
            "     ) " +
            "AND JSON_OVERLAPS(g.associated_mill_ids, CAST(:millIds AS JSON))", nativeQuery = true)
    List<Godown> findAllByDeletedFalseAndMillIds(
            @Param("millIds") String millIds,
            @Param("search") String search
    );

    @Query(value = "SELECT * FROM godown g " +
            "WHERE g.deleted = false " +
            "AND is_active = true " +
            "AND JSON_OVERLAPS(g.associated_mill_ids, CAST(:millIds AS JSON))", nativeQuery = true)
    List<Godown> findAllByDeletedFalseIsActiveTrueAndMillIds(@Param("millIds") String millIds);

    @Query(value = "SELECT * FROM godown g " +
            "WHERE g.deleted = false " +
            "AND JSON_OVERLAPS(g.associated_mill_ids, CAST(:millIds AS JSON))", nativeQuery = true)
    Page<Godown> findAllByDeletedFalseAndMillIdsPageable(
            @Param("millIds") String millIds,
            Pageable pageable
    );
}

