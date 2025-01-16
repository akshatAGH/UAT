/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.InventoryLogDTO;
import com.upheadmanagment.millmitra.repository.InventoryLogRepo;
import com.upheadmanagment.millmitra.repository.InventoryRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class InventoryService {
    @Autowired @Lazy
    private InventoryRepo inventoryRepo;
    @Autowired @Lazy
    private InventoryLogRepo inventoryLogRepo;
    @Autowired
    private ModelMapper modelMapper;

//    public InventoryLogDTO updateInventory(InventoryLogDTO inventoryLogDTO) {
//
//    }


}
