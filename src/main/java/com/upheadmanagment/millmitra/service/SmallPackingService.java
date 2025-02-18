/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductDTO;
import com.upheadmanagment.millmitra.dto.SmallPackingDTO;
import com.upheadmanagment.millmitra.dto.records.SmallPackingRecord;
import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.Products;
import com.upheadmanagment.millmitra.entity.SmallPacking;
import com.upheadmanagment.millmitra.entity.TotalSmallPacking;
import com.upheadmanagment.millmitra.repository.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.ProductsRepo;
import com.upheadmanagment.millmitra.repository.SmallPackingRepo;
import com.upheadmanagment.millmitra.repository.TotalSmallPackingRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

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
    @Autowired
    private ModelMapper modelMapper;

    public SmallPackingDTO getSmallPacking() {
        List<ProductDTO> products = productsRepo.findAllByInternalBrandTrueAndDeletedFalse().stream().map(productService::mapFromProductEntity).toList();
        Set<Double> bagWeights = productBagMappingRepo.findAll().stream().map(ProductBagMapping::getBagWeight).collect(Collectors.toSet());
        SmallPackingDTO smallPackingDTO = new SmallPackingDTO();
        smallPackingDTO.setProducts(products);
        smallPackingDTO.setBagWeights(bagWeights.stream().toList());
        smallPackingDTO.setSmallPackings(null);
        return smallPackingDTO;
    }

    public List<SmallPackingDTO> createSmallPacking(SmallPackingDTO smallPacking) {

        ArrayList<SmallPacking> smallPackings = new ArrayList<>();
        for (SmallPackingRecord smallPackingRecord : smallPacking.getSmallPackings()) {
            Products product = productsRepo.findByIdAndInternalBrandTrueAndDeletedFalse(smallPackingRecord.productId());
            ProductBagMapping productBagMapping = productBagMappingRepo.findByProductIdAndBagWeight(smallPackingRecord.productId(), smallPackingRecord.bagWeight()).orElse(
                    ProductBagMapping.builder()
                            .product(product)
                            .bagWeight(smallPackingRecord.bagWeight())
                            .build()
            );
            productBagMappingRepo.save(productBagMapping);

            List<TotalSmallPacking> totalSmallPacking = totalSmallPackingRepo.findByProductOrderByCreatedAtDesc(product);

            TotalSmallPacking totalSmallPackingEntity;
            if (totalSmallPacking.isEmpty()) {
                totalSmallPackingEntity = new TotalSmallPacking();
                totalSmallPackingEntity.setProduct(product);
                totalSmallPackingEntity.setOpening(BigDecimal.ZERO);
                totalSmallPackingEntity.setDelivery(BigDecimal.ZERO);
                totalSmallPackingEntity.setProduction(BigDecimal.ZERO);
                totalSmallPackingEntity.setClosing(BigDecimal.ZERO);
                totalSmallPackingEntity = totalSmallPackingRepo.save(totalSmallPackingEntity);
            } else {
                totalSmallPackingEntity = totalSmallPacking.get(0);
            }

            Optional<SmallPacking> existingSmallPacking = smallPackingRepo.findByProductAndTotalSmallPackingIdAndCreatedAtBetween(productBagMapping, totalSmallPackingEntity.getId(), LocalDateTime.now().minusDays(1), LocalDateTime.now());

            SmallPacking smallPackingEntity;
            if (existingSmallPacking.isEmpty()) {
                smallPackingEntity = new SmallPacking();
                smallPackingEntity.setProduct(productBagMapping);
                smallPackingEntity.setTotalSmallPackingId(totalSmallPackingRepo.findById(totalSmallPackingEntity.getId()).orElseThrow().getId());
                smallPackingEntity.setOpening(BigDecimal.ZERO);
                smallPackingEntity.setDelivery(smallPackingRecord.delivery());
                smallPackingEntity.setProduction(smallPackingRecord.production());
                smallPackingEntity.setClosing(BigDecimal.ZERO.add(smallPackingRecord.delivery()).subtract(smallPackingRecord.production()));
                smallPackingEntity = smallPackingRepo.save(smallPackingEntity);

                totalSmallPackingEntity.setProduction(totalSmallPackingEntity.getProduction().add(smallPackingRecord.production()));
                totalSmallPackingEntity.setDelivery(totalSmallPackingEntity.getDelivery().add(smallPackingRecord.delivery()));
                totalSmallPackingEntity.setClosing(totalSmallPackingEntity.getOpening().add(totalSmallPackingEntity.getProduction()).subtract(totalSmallPackingEntity.getDelivery()));
                totalSmallPackingRepo.save(totalSmallPackingEntity);
            } else {
                smallPackingEntity = existingSmallPacking.get();
            }

            smallPackings.add(smallPackingEntity);
        }

        return smallPackings.stream().map(this::mapFromSmallPackingEntity).toList();

    }


    private SmallPackingDTO mapFromSmallPackingEntity(SmallPacking smallPacking) {
        ProductDTO products = productsRepo.findById(smallPacking.getProduct().getProduct().getId()).map(productService::mapFromProductEntity).orElseThrow();
        SmallPackingDTO smallPackingDTO = new SmallPackingDTO();
        modelMapper.map(smallPacking, smallPackingDTO);
        smallPackingDTO.setProducts(List.of(products));
        smallPackingDTO.setBagWeights(List.of(smallPacking.getProduct().getBagWeight()));
        return smallPackingDTO;
    }


}
