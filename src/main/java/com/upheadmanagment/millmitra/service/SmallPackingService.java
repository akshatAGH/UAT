/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductDTO;
import com.upheadmanagment.millmitra.dto.SmallPackingDTO;
import com.upheadmanagment.millmitra.dto.SmallPackingResponseDTO;
import com.upheadmanagment.millmitra.dto.records.SmallPackingRecord;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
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
    @Autowired
    private ModelMapper modelMapper;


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

            ProductBagMapping productBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(smallPackingRecord.productId()).orElseThrow(
                    () -> new EntityNotFoundException("Product SKU not found")
            );
            productBagMappingRepo.save(productBagMapping);

            List<TotalSmallPacking> totalSmallPacking = totalSmallPackingRepo.findByProductOrderByCreatedAtDesc(productBagMapping.getProduct());

            TotalSmallPacking totalSmallPackingEntity;
            if (totalSmallPacking.isEmpty()) {
                totalSmallPackingEntity = new TotalSmallPacking();
                totalSmallPackingEntity.setProduct(productBagMapping.getProduct());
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
                smallPackingEntity.setDelivery(Objects.requireNonNullElse(smallPackingRecord.delivery(), BigDecimal.ZERO));
                smallPackingEntity.setProduction(Objects.requireNonNullElse(smallPackingRecord.production(), BigDecimal.ZERO));
                smallPackingEntity.setClosing(Objects.requireNonNullElse(smallPackingEntity.getOpening(), BigDecimal.ZERO).add(Objects.requireNonNullElse(smallPackingEntity.getProduction(), BigDecimal.ZERO)).subtract(Objects.requireNonNullElse(smallPackingEntity.getDelivery(), BigDecimal.ZERO)));
                smallPackingEntity = smallPackingRepo.save(smallPackingEntity);

                totalSmallPackingEntity.setProduction(Objects.requireNonNullElse(totalSmallPackingEntity.getProduction(), BigDecimal.ZERO).add(Objects.requireNonNullElse(smallPackingRecord.production(), BigDecimal.ZERO)));
                totalSmallPackingEntity.setDelivery(Objects.requireNonNullElse(totalSmallPackingEntity.getDelivery(), BigDecimal.ZERO).add(Objects.requireNonNullElse(smallPackingRecord.delivery(), BigDecimal.ZERO)));
                totalSmallPackingEntity.setClosing(Objects.requireNonNullElse(totalSmallPackingEntity.getOpening(), BigDecimal.ZERO)
                        .add(Objects.requireNonNullElse(totalSmallPackingEntity.getProduction(), BigDecimal.ZERO))
                        .subtract(Objects.requireNonNullElse(totalSmallPackingEntity.getDelivery(), BigDecimal.ZERO)));
                totalSmallPackingRepo.save(totalSmallPackingEntity);
            } else {
                smallPackingEntity = existingSmallPacking.get();
            }

            smallPackings.add(smallPackingEntity);
        }

        return smallPackings.stream().map(this::mapFromSmallPackingEntity).toList();

    }

    @Transactional
    public SmallPackingResponseDTO updateSmallPacking(SmallPackingResponseDTO smallPacking) throws EntityNotFoundException {
        SmallPacking smallPackingEntity = smallPackingRepo.findByIdAndDeletedFalse(smallPacking.getId()).orElseThrow(
                () -> new EntityNotFoundException("Small Packing not found")
        );
        PartialUpdateUtil.updateIfNotNull(smallPacking.getOpening(), smallPackingEntity::setOpening);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getDelivery(), smallPackingEntity::setDelivery);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getProduction(), smallPackingEntity::setProduction);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getClosing(), smallPackingEntity::setClosing);
        smallPackingRepo.save(smallPackingEntity);
        TotalSmallPacking totalSmallPackingEntity = totalSmallPackingRepo.findById(smallPackingEntity.getTotalSmallPackingId()).orElseThrow(
                () -> new EntityNotFoundException("Total Small Packing not found")
        );
        PartialUpdateUtil.updateIfNotNull(smallPacking.getOpening(), totalSmallPackingEntity::setOpening);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getDelivery(), totalSmallPackingEntity::setDelivery);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getProduction(), totalSmallPackingEntity::setProduction);
        PartialUpdateUtil.updateIfNotNull(smallPacking.getClosing(), totalSmallPackingEntity::setClosing);
        totalSmallPackingRepo.save(totalSmallPackingEntity);
        return mapToSmallPackingResponseDTO(smallPackingEntity);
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

    public SmallPackingResponseDTO mapToSmallPackingResponseDTO(SmallPacking smallPacking) {
        return modelMapper.map(smallPacking, SmallPackingResponseDTO.class);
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
