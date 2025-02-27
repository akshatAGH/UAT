/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductDTO;
import com.upheadmanagment.millmitra.dto.SmallPackingDTO;
import com.upheadmanagment.millmitra.dto.records.SmallPackingRecord;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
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
    private ShiftIdLogRepo shiftIdLogRepo;
    @Autowired
    private ShiftPropertiesRepo shiftPropertiesRepo;


    public SmallPackingDTO getSmallPacking() {
        List<ProductDTO> products = productsRepo.findAllByInternalBrandTrueAndDeletedFalse().stream().map(productService::mapFromProductEntity).toList();
        Set<Double> bagWeights = productBagMappingRepo.findAllByInternalBrandTrueAndDeletedFalse().stream().map(ProductBagMapping::getBagWeight).collect(Collectors.toSet());
        SmallPackingDTO smallPackingDTO = new SmallPackingDTO();
        smallPackingDTO.setProducts(products);
        smallPackingDTO.setBagWeights(bagWeights.stream().toList());
        smallPackingDTO.setSmallPackings(null);
        smallPackingDTO.setId(1L);
        smallPackingDTO.setCreatedAt(LocalDateTime.now());
        smallPackingDTO.setUpdatedAt(LocalDateTime.now());
        smallPackingDTO.setCreatedBy(1L);
        smallPackingDTO.setUpdatedBy(1L);
        return smallPackingDTO;
    }

    @Transactional
    public List<SmallPackingRecord> createSmallPacking(SmallPackingDTO smallPacking) throws EntityNotFoundException {
        String shiftId = getShiftIdFromTime(LocalDateTime.now());
        if (StringUtils.hasLength(shiftId))
            smallPacking.setShiftId(shiftId);
        ArrayList<SmallPacking> smallPackings = new ArrayList<>();
        for (SmallPackingRecord smallPackingRecord : smallPacking.getSmallPackings()) {
            Products product = productsRepo.findByIdAndInternalBrandTrueAndDeletedFalse(smallPackingRecord.productId()).orElseThrow(
                    () -> new EntityNotFoundException("Internal Product not found")
            );
            ProductBagMapping productBagMapping = productBagMappingRepo.findByProductIdAndBagWeight(product.getId(), smallPackingRecord.bagWeight()).orElse(
                    ProductBagMapping.builder()
                            .product(product)
                            .bagWeight(smallPackingRecord.bagWeight())
                            .internalBrand(true)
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
                totalSmallPackingEntity.setShiftId(smallPacking.getShiftId());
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
                smallPackingEntity.setClosing(smallPackingEntity.getOpening().add(smallPackingEntity.getProduction()).subtract(smallPackingEntity.getDelivery()));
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


    public SmallPackingRecord mapFromSmallPackingEntity(SmallPacking smallPacking) {
        ProductDTO products = productService.mapFromProductEntity(smallPacking.getProduct().getProduct());
        return new SmallPackingRecord(
                products.getId(),
                products,
                smallPacking.getProduct().getBagWeight(),
                smallPacking.getOpening(),
                Objects.requireNonNullElse(smallPacking.getOpening(), BigDecimal.ZERO)
                        .add(Objects.requireNonNullElse(smallPacking.getProduction(), BigDecimal.ZERO))
                        .subtract(Objects.requireNonNullElse(smallPacking.getDelivery(), BigDecimal.ZERO)),
                smallPacking.getProduction(),
                smallPacking.getDelivery()
        );
    }

    private String getShiftIdFromTime(LocalDateTime localDateTime) {
        ShiftProperties shiftProperties = shiftPropertiesRepo.findByStatingShiftFalseAndDeletedFalse().orElse(null);
        if (shiftProperties == null) {
            return null;
        }
        localDateTime = localDateTime.toLocalDate().atTime(shiftProperties.getToHour()).minusSeconds(1);
        return shiftIdLogRepo.findShiftLogByTime(localDateTime).map(ShiftIdLog::getShiftId).orElse(null);
    }
}
