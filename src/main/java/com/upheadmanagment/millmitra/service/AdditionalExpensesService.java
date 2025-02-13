/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.AdditionalExpensesDTO;
import com.upheadmanagment.millmitra.dto.AdditionalExpensesResponse;
import com.upheadmanagment.millmitra.dto.records.ProductListForAdditionalExpenses;
import com.upheadmanagment.millmitra.dto.records.ResponseWithLastUpdate;
import com.upheadmanagment.millmitra.entity.AdditionalExpenses;
import com.upheadmanagment.millmitra.entity.Products;
import com.upheadmanagment.millmitra.entity.Region;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.AdditionalExpensesRepo;
import com.upheadmanagment.millmitra.repository.ProductsRepo;
import com.upheadmanagment.millmitra.repository.RegionRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AdditionalExpensesService {

    @Autowired
    private AdditionalExpensesRepo additionalExpensesRepo;
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private ProductsRepo productRepo;
    @Autowired
    private RegionRepo regionRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private StateService stateService;
    @Autowired
    private RegionService regionService;
    @Autowired
    private ProductService productService;
    @Autowired
    private MassagesUtil massagesUtil;


    @Transactional
    public AdditionalExpensesDTO createAdditionalExpenses(AdditionalExpensesDTO additionalExpensesDTO) throws EntityNotFoundException {
//        if (additionalExpensesDTO.getStateId() != null) {
//            stateRepo.findById(additionalExpensesDTO.getStateId())
//                    .orElseThrow(() -> {
//                        try {
//                            return new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.createAdditionalExpenses.StateNotFound.message", null));
//                        } catch (InvalidArgumentException e) {
//                            throw new RuntimeException(e);
//                        }
//                    });
//        }
        if (additionalExpensesDTO.getProductId() != null) {
            productRepo.findById(additionalExpensesDTO.getProductId())
                    .orElseThrow(() -> {
                        try {
                            return new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.createAdditionalExpenses.ProductNotFound.message", null));
                        } catch (InvalidArgumentException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }

        AdditionalExpenses savedAdditionalExpenses = additionalExpensesRepo.save(
                AdditionalExpenses.builder()
                        .pricePerQuintal(additionalExpensesDTO.getPricePerQuintal() == null ? BigDecimal.ZERO : additionalExpensesDTO.getPricePerQuintal())
                        .pricePerBag(additionalExpensesDTO.getPricePerBag() == null ? BigDecimal.ZERO : additionalExpensesDTO.getPricePerBag())
                        .percentage(additionalExpensesDTO.getPercentage())
//                        .stateId(additionalExpensesDTO.getStateId()) //TODO: changes for Region
                        .regionId(additionalExpensesDTO.getRegionId())
                        .productId(additionalExpensesDTO.getProductId())
                        .build()
        );

        return mapFromEntity(savedAdditionalExpenses);
    }

    @Transactional
    public AdditionalExpensesDTO updateAdditionalExpenses(AdditionalExpensesDTO additionalExpensesDTO) throws EntityNotFoundException {
        AdditionalExpenses additionalExpenses;
        if (additionalExpensesDTO.getId() != null) {
            additionalExpenses = additionalExpensesRepo.findByIdAndDeletedFalse(additionalExpensesDTO.getId())
                    .orElseThrow(() -> {
                        try {
                            return new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.updateAdditionalExpenses.EntityNotFound.message", null));
                        } catch (InvalidArgumentException e) {
                            throw new RuntimeException(e);
                        }
                    });
        } else {
            additionalExpenses = new AdditionalExpenses();
        }
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPricePerQuintal(), additionalExpenses::setPricePerQuintal);
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPricePerBag(), additionalExpenses::setPricePerBag);
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPercentage(), additionalExpenses::setPercentage);
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getRegionId(), additionalExpenses::setRegionId);
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getProductId(), additionalExpenses::setProductId);

        AdditionalExpenses updatedAdditionalExpenses = additionalExpensesRepo.save(additionalExpenses);
        return mapFromEntity(updatedAdditionalExpenses);
    }

    @Transactional
    public List<AdditionalExpensesDTO> updateGroupAdditionalExpenses(List<AdditionalExpensesDTO> additionalExpensesList) {
        List<AdditionalExpensesDTO> updatedList = new ArrayList<>();
        for (AdditionalExpensesDTO additionalExpensesDTO : additionalExpensesList) {
            AdditionalExpenses additionalExpenses;
            if (additionalExpensesDTO.getId() != null) {
                Optional<AdditionalExpenses> additionalExpensesOptional = additionalExpensesRepo.findByIdAndDeletedFalse(additionalExpensesDTO.getId());
                if (additionalExpensesOptional.isPresent()) {
                    additionalExpenses = additionalExpensesOptional.get();
                } else {
                    continue;
                }
            } else {
                additionalExpenses = new AdditionalExpenses();
                PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getRegionId(), additionalExpenses::setRegionId);
                PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getProductId(), additionalExpenses::setProductId);
            }
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPricePerQuintal(), additionalExpenses::setPricePerQuintal);
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPricePerBag(), additionalExpenses::setPricePerBag);
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPercentage(), additionalExpenses::setPercentage);
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getProductId(), additionalExpenses::setProductId);
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getRegionId(), additionalExpenses::setRegionId);
            additionalExpenses = additionalExpensesRepo.save(additionalExpenses);

            updatedList.add(mapFromEntity(additionalExpenses));
        }
        return updatedList;
    }

    public ResponseWithLastUpdate<AdditionalExpensesDTO> getAdditionalExpenses() {
        List<AdditionalExpensesDTO> additionalExpensesDTOS = additionalExpensesRepo.findAllByDeletedFalse().stream()
                .map(this::mapFromEntity)
                .collect(Collectors.toList());

        LocalDateTime lastUpdate = additionalExpensesRepo.findLastUpdateTime();

        return new ResponseWithLastUpdate<>(
                additionalExpensesDTOS,
                lastUpdate
        );
    }

    public List<AdditionalExpensesDTO> getAdditionalExpensesBaseOnState(Long stateId) {
        return additionalExpensesRepo.findAllByRegionIdAndDeletedFalse(stateId).stream()
                .map(this::mapFromEntity)
                .collect(Collectors.toList());
    }

    public ResponseWithLastUpdate<AdditionalExpensesResponse> getAllAdditionalExpenses() {
        List<AdditionalExpenses> additionalExpenses = additionalExpensesRepo.findAllByDeletedFalse();
        List<Products> products = productRepo.findAllByDeletedFalse();

        return new ResponseWithLastUpdate<>(regionRepo.findAllByDeletedFalse().stream().map(region ->
                AdditionalExpensesResponse.builder()
                        .regionId(region.getId())
                        .regionName(LanguageDetect.getFieldValue(region, "regionName"))
                        .products(products.stream()
                                .map(product -> {
                                    // Find the first matching expense for the region and product
                                    AdditionalExpenses expenses = additionalExpenses.stream()
                                            .filter(e -> e.getRegionId().equals(region.getId()) && e.getProductId().equals(product.getId()))
                                            .findFirst()
                                            .orElse(null);

                                    // Map product to ProductListForAdditionalExpenses
                                    return new ProductListForAdditionalExpenses(
                                            expenses != null ? expenses.getId() : null,
                                            product.getId(),
                                            LanguageDetect.getFieldValue(product, "productName"),
                                            expenses != null ? expenses.getPricePerQuintal() : null,
                                            expenses != null ? expenses.getPricePerBag() : null,
                                            expenses != null ? expenses.getPercentage() : null,
                                            null
                                    );
                                })
                                .collect(Collectors.toList()) // Collect the products into a list
                        )
                        .build()

        ).toList(), additionalExpensesRepo.findLastUpdateTime());
    }

    public ResponseWithLastUpdate<AdditionalExpensesResponse> getAllAdditionalExpensesHindi() {
        List<AdditionalExpenses> additionalExpenses = additionalExpensesRepo.findAllByDeletedFalse();
        List<Products> products = productRepo.findAllByDeletedFalse();

        return new ResponseWithLastUpdate<>(regionRepo.findAllByDeletedFalse().stream().map(region ->
                AdditionalExpensesResponse.builder()
                        .regionId(region.getId())
                        .regionName(LanguageDetect.getFieldValue(region, "regionName"))
                        .products(products.stream()
                                .map(product -> {
                                    // Find the first matching expense for the region and product
                                    AdditionalExpenses expenses = additionalExpenses.stream()
                                            .filter(e -> e.getRegionId().equals(region.getId()) && e.getProductId().equals(product.getId()))
                                            .findFirst()
                                            .orElse(null);

                                    // Map product to ProductListForAdditionalExpenses
                                    return new ProductListForAdditionalExpenses(
                                            expenses != null ? expenses.getId() : null,
                                            product.getId(),
                                            LanguageDetect.getFieldValue(product, "productName"),
                                            expenses != null ? expenses.getPricePerQuintal() : null,
                                            expenses != null ? expenses.getPricePerBag() : null,
                                            expenses != null ? expenses.getPercentage() : null,
                                            product.getProductNameHindi()
                                    );
                                })
                                .collect(Collectors.toList()) // Collect the products into a list
                        )
                        .build()

        ).toList(), additionalExpensesRepo.findLastUpdateTime());
    }

    @Transactional
    public AdditionalExpensesDTO deleteAdditionalExpenses(Long id) throws EntityNotFoundException {
        AdditionalExpenses additionalExpenses = additionalExpensesRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.deleteAdditionalExpenses.EntityNotFound.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        additionalExpenses.setDeleted(true);
        AdditionalExpenses updatedAdditionalExpenses = additionalExpensesRepo.save(additionalExpenses);
        return mapFromEntity(updatedAdditionalExpenses);
    }

    public AdditionalExpensesDTO getById(Long id) throws EntityNotFoundException {
        AdditionalExpenses additionalExpenses = additionalExpensesRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.getById.EntityNotFound.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        return mapFromEntity(additionalExpenses);
    }

    private AdditionalExpensesDTO mapFromEntity(AdditionalExpenses additionalExpenses) {
        AdditionalExpensesDTO response = modelMapper.map(additionalExpenses, AdditionalExpensesDTO.class);

        if (additionalExpenses.getRegionId() != null) {
            response.setRegion(regionService.mapFromEntity(regionRepo.findById(additionalExpenses.getRegionId()).orElse(Region.builder().build())));
        }
//
//        if (additionalExpenses.getStateId() != null) {
//            response.setState(stateService.mapFromEntity(stateRepo.findById(additionalExpenses.getStateId()).orElse(State.builder().build())));
//        }
        if (additionalExpenses.getProductId() != null) {
            response.setProduct(productService.mapFromProductEntity(productRepo.findById(additionalExpenses.getProductId()).orElse(Products.builder().build())));
        }

        return response;
    }
}
