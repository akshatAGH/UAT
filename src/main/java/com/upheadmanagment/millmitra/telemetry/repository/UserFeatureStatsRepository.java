/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.telemetry.repository;

import com.upheadmanagment.millmitra.telemetry.entity.UserFeatureStats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link UserFeatureStats}.
 *
 * @author Uphead Management
 * @since 1.0
 */
@Repository
public interface UserFeatureStatsRepository extends JpaRepository<UserFeatureStats, Long> {

    /** Finds the cumulative stats row for a specific user + feature combination. */
    Optional<UserFeatureStats> findByUserIdAndFeatureId(Long userId, String featureId);

    /** All features ever used by a specific user, ordered by most-used first. */
    @Query("""
           SELECT u FROM UserFeatureStats u
           WHERE u.userId = :userId
           ORDER BY u.totalUsageCount DESC
           """)
    List<UserFeatureStats> findAllByUserIdOrderByUsage(@Param("userId") Long userId);

    /** All users who have ever used a specific feature, ordered by most-used first. */
    @Query("""
           SELECT u FROM UserFeatureStats u
           WHERE u.featureId = :featureId
           ORDER BY u.totalUsageCount DESC
           """)
    List<UserFeatureStats> findAllByFeatureIdOrderByUsage(@Param("featureId") String featureId);

    /** Top N most-active users for a given feature. */
    @Query(value = """
           SELECT * FROM user_feature_stats
           WHERE feature_id = :featureId
           ORDER BY total_usage_count DESC
           LIMIT :topN
           """, nativeQuery = true)
    List<UserFeatureStats> findTopUsersByFeature(
            @Param("featureId") String featureId,
            @Param("topN") int topN);

    /** All features a user has used recently (ordered by lastUsedAt desc). */
    @Query("""
           SELECT u FROM UserFeatureStats u
           WHERE u.userId = :userId
           ORDER BY u.lastUsedAt DESC
           """)
    List<UserFeatureStats> findRecentByUserId(@Param("userId") Long userId);
}

