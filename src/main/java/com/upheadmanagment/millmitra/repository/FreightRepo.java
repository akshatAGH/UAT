/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Freight;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;


@Repository
public interface FreightRepo extends JpaRepository<Freight,Long> {
    @Query("SELECT f FROM Freight f WHERE f.id = :id AND f.deleted = false")
    Optional<Freight> findByIdAndDeletedFalse(Long id);
    @Query("SELECT f FROM Freight f WHERE f.deleted = false")
    Page<Freight> findByDeletedFalse(Pageable pageable);
}
