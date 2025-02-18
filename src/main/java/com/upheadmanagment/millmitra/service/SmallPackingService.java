/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.ProductDTO;
import com.upheadmanagment.millmitra.dto.SmallPackingDTO;
import com.upheadmanagment.millmitra.dto.records.SmallPackingRecord;
import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.Products;
import com.upheadmanagment.millmitra.repository.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.ProductsRepo;
import com.upheadmanagment.millmitra.repository.SmallPackingRepo;
import com.upheadmanagment.millmitra.repository.TotalSmallPackingRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class SmallPackingService {

    @Autowired
    private SmallPackingRepo smallPackingRepo;
    @Autowired
    private TotalSmallPackingRepo totalSmallPackingRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private ProductService productService;
    @Autowired
    private ProductsRepo productsRepo;

    private SmallPackingDTO getSmallPacking(){
        List<ProductDTO> products = productsRepo.findAllByInternalBrandTrueAndDeletedFalse().stream().map(productService::mapFromProductEntity).toList();
        List<Double> bagWeights = productBagMappingRepo.findAll().stream().map(ProductBagMapping::getBagWeight).toList();
        SmallPackingDTO smallPackingDTO = new SmallPackingDTO();
        smallPackingDTO.setProducts(products);
        smallPackingDTO.setBagWeights(bagWeights);
        return smallPackingDTO;
    }

    public Map<String,SmallPackingDTO> createSmallPacking(SmallPackingDTO smallPacking) {

        for (SmallPackingRecord smallPackingRecord:smallPacking.getSmallPackings()){
            Products product = productsRepo.findByIdAndInternalBrandTrueAndDeletedFalse(smallPackingRecord.productId());

        }

        return null;

    }


}
