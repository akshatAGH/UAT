/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.production.Shooting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ShootingRepo extends JpaRepository<Shooting, Long> {
    List<Shooting> findAllByDeletedFalse();

    Optional<Shooting> findByShiftIdAndDeletedFalse(String shiftId);


    @Query(value = """
            SELECT * FROM shooting s WHERE (JSON_OVERLAPS( s.associated_mill_ids, cast(:millIds as JSON) )
            OR s.associated_mill_ids IS NULL)
            AND s.deleted = 'false' AND s.shift_id = :shiftId
            """,
            nativeQuery = true
    )
    Optional<Shooting> findByShiftIdAndAssociatedMillIds(@Param("shiftId") String shiftId,
                                                         @Param("millIds") String millIds);

    @Query(value = """
            SELECT * FROM shooting s WHERE (JSON_OVERLAPS( s.associated_mill_ids, cast(:millIds as JSON) )
            OR s.associated_mill_ids IS NULL)
            AND s.deleted = 'false' AND s.shift_id = :shiftId
            """,
            nativeQuery = true
    )
    List<Shooting> findAllByShiftIdAndAssociatedMillIds(@Param("shiftId") String shiftId,
                                                        @Param("millIds") String millIds);

    @Query(value = """
            SELECT * FROM shooting s WHERE JSON_OVERLAPS( s.associated_mill_ids, cast(:millIds as JSON) )
            AND s.deleted = 'false' AND s.created_at BETWEEN :fromDate AND :toDate
            """,
            nativeQuery = true
    )
    List<Shooting> findAllByCreatedAtBetween(@Param("fromDate") LocalDateTime fromDate, @Param("toDate") LocalDateTime toDate, @Param("millIds") String millIds);

    boolean existsByShiftIdAndDeletedFalse(String shiftId);

    @Query(value = """
            SELECT COUNT(*)
            FROM shooting s
            WHERE (JSON_OVERLAPS(s.associated_mill_ids, CAST(:millIds AS JSON))
            OR s.associated_mill_ids IS NULL)
            AND s.deleted = 'false'
            AND s.shift_id = :shiftId
            """,
            nativeQuery = true)
    Long countByShiftIdAndAssociatedMillIds(@Param("shiftId") String shiftId,
                                            @Param("millIds") String millIds);

    default boolean existsByShiftIdAndAssociatedMillIds(String shiftId, String millIds) {
        Long count = countByShiftIdAndAssociatedMillIds(shiftId, millIds);
        return count != null && count > 0;
    }
}
