/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.tally;

import com.upheadmanagment.millmitra.entity.tally.TemporaryLeader;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing TemporaryLeader entities.
 * This interface extends JpaRepository to provide CRUD operations.
 */
@Repository
public interface TemporaryLeaderRepo extends JpaRepository<TemporaryLeader, Long> {
    Optional<TemporaryLeader> findByIdAndDeletedFalse(Long id);

    List<TemporaryLeader> findAllByDeletedFalse();

    boolean existsByNameIgnoreCase(String name);
    
    Optional<TemporaryLeader> findByNameIgnoreCase(String name);

    @Query("""
       SELECT t 
       FROM TemporaryLeader t
       WHERE LOWER(t.name) IN :names
       """)
    List<TemporaryLeader> findByNameInIgnoreCase(@Param("names") List<String> names);

}
