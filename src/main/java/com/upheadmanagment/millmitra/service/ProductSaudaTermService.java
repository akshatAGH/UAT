/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means, including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductSaudaTermDTO;
import com.upheadmanagment.millmitra.entity.ProductSaudaTerm;
import com.upheadmanagment.millmitra.repository.ProductSaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.ProductSaudaTermRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ProductSaudaTermService {
    @Autowired
    private ProductSaudaTermRepo productSaudaTermRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;

    public void createProductSaudaTerm(ProductSaudaTermDTO productSaudaTermDTO) {
        productSaudaResponseRepo.findById(productSaudaTermDTO.getPrivateSaudaResponseId()).orElseThrow(() -> new RuntimeException("Product Sauda Response not found"));
        productSaudaTermRepo.save(modelMapper.map(productSaudaTermDTO, ProductSaudaTerm.class));
    }

    public ProductSaudaTermDTO mapFromDto(ProductSaudaTerm productSaudaTerm) {
        return modelMapper.map(productSaudaTerm, ProductSaudaTermDTO.class);
    }

}
