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

import java.util.List;
import java.util.Optional;

@Repository
public interface TransporterRepo extends JpaRepository<Transporter, Long> {
    List<Transporter> findAllByIsFavouriteTrueAndRegionIdAndBlockFalseAndDeletedFalse(Long regionId);

    List<Transporter> findAllByIdInAndRegionIdAndBlockFalse(Iterable<Long> ids, Long regionId);

    List<Transporter> findAllByIdNotInAndRegionIdAndBlockFalse(Iterable<Long> ids, Long regionId);

    List<Transporter> findAllByIdNotInAndBlockFalse(Iterable<Long> ids);

    List<Transporter> findAllByBlockFalseAndDeletedFalse();

    List<Transporter> findAllByRegionIdAndBlockFalseAndDeletedFalse(Long regionId);

    Optional<Transporter> findByWhatsappNumber(String whatsappNumber);

    Page<Transporter> findAllByDeletedFalse(Pageable pageable);

    Optional<Transporter> findByIdAndDeletedFalse(Long id);

    List<Transporter> findAllByIdAndDeletedFalse(Long id);
}
