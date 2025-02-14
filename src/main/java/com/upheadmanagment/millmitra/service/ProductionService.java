/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.ShiftProperties;
import com.upheadmanagment.millmitra.repository.*;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductionService {

    @Autowired
    private TimeFormatRepo timeFormatRepo;
    @Autowired
    private ShiftReportRepo shiftReportRepo;
    @Autowired
    private ShiftPropertiesRepo shiftPropertiesRepo;
    @Autowired
    private ShiftPropertiesService shiftPropertiesService;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private MillService millService;
    @Autowired
    private ProductService productService;
    @Autowired
    private ModelMapper modelMapper;

    public List<ProductionDetailsDTO> getProductionDetails() {
        LocalDateTime now = LocalDateTime.now();
        int currentHour = now.getHour();



        List<ProductDTO> products = productsRepo.findAll().stream().map(productService::mapFromProductEntity).toList();

        List<MillDTO> mills = millRepo.findAll().stream().map(millService::mapFromEntity).toList();

        return null;
    }


}
