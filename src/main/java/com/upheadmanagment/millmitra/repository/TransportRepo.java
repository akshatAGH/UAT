/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Transporter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TransportRepo extends JpaRepository<Transporter,Long> {


    Optional<Transporter> findByIdAndDeletedFalse(Long id);
    boolean existsByStateIdAndDeletedFalse(Long stateId);
    Page<Transporter> findByDeletedFalse(Pageable pageable);
}
