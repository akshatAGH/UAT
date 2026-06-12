/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.tally;

import com.upheadmanagment.millmitra.entity.tally.BrokerCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing BrokerCode entities.
 * This interface extends JpaRepository to provide CRUD operations.
 */
@Repository
public interface BrokerCodeRepo extends JpaRepository<BrokerCode, Long> {

    Optional<BrokerCode> findByIdAndDeletedFalse(Long id);

    List<BrokerCode> findAllByDeletedFalse();

    boolean existsByNameIgnoreCase(String name);

    Optional<BrokerCode> findByNameIgnoreCase(String name);

    @Query("""
            SELECT b
            FROM BrokerCode b
            WHERE LOWER(b.name) IN :names
            """)
    List<BrokerCode> findByNameInIgnoreCase(@Param("names") List<String> names);
}
