/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.MillDTO;
import com.upheadmanagment.millmitra.dto.records.ShootingInfo;
import com.upheadmanagment.millmitra.entity.Shooting;
import com.upheadmanagment.millmitra.repository.MillRepo;
import com.upheadmanagment.millmitra.repository.ShootingRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ShootingService {
    @Autowired
    private ShootingRepo shootingRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private MillService millService;

    public ShootingInfo getShootingInformation() {
        List<MillDTO> mills = millRepo.findAllByDeletedFalse().stream().map(millService::mapFromEntity).toList();
        List<Shooting> shootings = shootingRepo.findAllByDeletedFalse();
        Set<BigDecimal> bags = shootings.stream().map(Shooting::getBagDetails).flatMap(map -> map.values().stream()).collect(Collectors.toSet());
        return new ShootingInfo(mills, List.copyOf(bags));
    }
}
