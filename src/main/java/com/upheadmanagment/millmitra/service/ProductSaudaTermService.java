/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductSaudaTermDTO;
import com.upheadmanagment.millmitra.entity.ProductSaudaTerm;
import com.upheadmanagment.millmitra.repository.ProductSaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.ProductSaudaTermRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

@Service
public class ProductSaudaTermService {
    @Autowired
    private ProductSaudaTermRepo productSaudaTermRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;
    @Autowired
    private MassagesUtil massagesUtil;

    @Transactional
    public void createProductSaudaTerm(ProductSaudaTermDTO productSaudaTermDTO) {
        productSaudaResponseRepo.findById(productSaudaTermDTO.getProductSaudaResponseId()).orElseThrow(() -> new RuntimeException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.NotFound.message",null)));
        ProductSaudaTerm productSaudaTerm = modelMapper.map(productSaudaTermDTO, ProductSaudaTerm.class);
        productSaudaTerm.setAdvancePayment(productSaudaTermDTO.isAdvancePayment());
        productSaudaTermRepo.save(productSaudaTerm);
    }

    public ProductSaudaTermDTO getProductSaudaTerm(Long productSaudaResponseId) {
        return mapFromDto(productSaudaTermRepo.findByProductSaudaResponseIdAndDeletedFalse(productSaudaResponseId).orElse(null));
    }

    public ProductSaudaTermDTO mapFromDto(ProductSaudaTerm productSaudaTerm) {
        if (productSaudaTerm == null) {
            return null;
        }
        return modelMapper.map(productSaudaTerm, ProductSaudaTermDTO.class);
    }

}
