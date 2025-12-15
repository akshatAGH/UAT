/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.sauda.sales;

import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductSaudaTermDTO;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaTerm;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaTermRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ProductSaudaTermService extends BaseService {
    @Autowired
    private ProductSaudaTermRepo productSaudaTermRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * createProductSaudaTerm - Creates a new Product Sauda Term.
     * <p>
     * Logic:
     * This method validates the existence of a Product Sauda Response by its ID.
     * If found, it maps the provided DTO to an entity, sets the advance payment flag,
     * and saves the entity to the repository.
     *
     * @param productSaudaTermDTO The DTO containing the details of the Product Sauda Term to be created.
     * @throws RuntimeException If the Product Sauda Response ID is not found.
     */
    @Transactional
    public void createProductSaudaTerm(ProductSaudaTermDTO productSaudaTermDTO) {
        productSaudaResponseRepo.findById(productSaudaTermDTO.getProductSaudaResponseId()).orElseThrow(() -> new RuntimeException(massagesUtil.languageProcess("ProductService.Sauda.ResponseId.NotFound.message", null)));
        ProductSaudaTerm productSaudaTerm = modelMapper.map(productSaudaTermDTO, ProductSaudaTerm.class);
        productSaudaTerm.setAdvancePayment(productSaudaTermDTO.isAdvancePayment());
        productSaudaTermRepo.save(productSaudaTerm);
    }

}
