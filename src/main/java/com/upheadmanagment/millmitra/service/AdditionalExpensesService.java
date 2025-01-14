/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.AdditionalExpensesDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.AdditionalExpenses;
import com.upheadmanagment.millmitra.entity.Products;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.AdditionalExpensesRepo;
import com.upheadmanagment.millmitra.repository.ProductsRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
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
    private ModelMapper modelMapper;

    @Autowired
    private StateService stateService;

    @Autowired
    private ProductService productService;

    @Autowired
    private MassagesUtil massagesUtil;


    @Transactional
    public AdditionalExpensesDTO createAdditionalExpenses(AdditionalExpensesDTO additionalExpensesDTO) throws EntityNotFoundException {
        if (additionalExpensesDTO.getStateId() != null) {
            stateRepo.findById(additionalExpensesDTO.getStateId())
                    .orElseThrow(() -> {
                        try {
                            return new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.createAdditionalExpenses.StateNotFound.message", null));
                        } catch (InvalidArgumentException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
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
                        .pricePerQuintal(additionalExpensesDTO.getPricePerQuintal())
                        .pricePerBag(additionalExpensesDTO.getPricePerBag())
                        .percentage(additionalExpensesDTO.getPercentage())
                        .stateId(additionalExpensesDTO.getStateId())
                        .productId(additionalExpensesDTO.getProductId())
                        .build()
        );

        return mapFromEntity(savedAdditionalExpenses);
    }

    @Transactional
    public AdditionalExpensesDTO updateAdditionalExpenses(AdditionalExpensesDTO additionalExpensesDTO) throws EntityNotFoundException {
        AdditionalExpenses additionalExpenses = additionalExpensesRepo.findByIdAndDeletedFalse(additionalExpensesDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.updateAdditionalExpenses.EntityNotFound.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPricePerQuintal(), additionalExpenses::setPricePerQuintal);
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPricePerBag(), additionalExpenses::setPricePerBag);
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPercentage(), additionalExpenses::setPercentage);
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getStateId(), additionalExpenses::setStateId);
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getProductId(), additionalExpenses::setProductId);

        AdditionalExpenses updatedAdditionalExpenses = additionalExpensesRepo.save(additionalExpenses);
        return mapFromEntity(updatedAdditionalExpenses);
    }

    public ContainWithPageInformation getAdditionalExpenses(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<AdditionalExpenses> additionalExpensesPage = additionalExpensesRepo.findByDeletedFalse(pageable);

        List<AdditionalExpensesDTO> additionalExpensesDTOS = additionalExpensesPage.getContent().stream()
                .map(additionalExpenses -> {
                    AdditionalExpensesDTO dto=mapFromEntity(additionalExpenses);
                    return dto;
                })
                .collect(Collectors.toList());

        return new ContainWithPageInformation(
                additionalExpensesDTOS,
                new Pagination(additionalExpensesPage.getNumber(), additionalExpensesPage.getTotalElements(), additionalExpensesPage.getTotalPages())
        );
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

        if (additionalExpenses.getStateId() != null) {
            response.setState(stateService.mapFromEntity(stateRepo.findById(additionalExpenses.getStateId()).orElse(State.builder().build())));
        }
        if (additionalExpenses.getProductId() != null) {
            response.setProduct(productService.mapFromProductEntity(productRepo.findById(additionalExpenses.getProductId()).orElse(Products.builder().build())));
        }

        return response;
    }
}
