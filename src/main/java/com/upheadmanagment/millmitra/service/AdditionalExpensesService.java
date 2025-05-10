/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.AdditionalExpensesDTO;
import com.upheadmanagment.millmitra.dto.AdditionalExpensesResponse;
import com.upheadmanagment.millmitra.dto.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.records.AdditionalExpensesFormatResponse;
import com.upheadmanagment.millmitra.dto.records.ProductListForAdditionalExpenses;
import com.upheadmanagment.millmitra.dto.records.ResponseWithLastUpdate;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.Language;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AdditionalExpensesService extends BaseService {

    @Autowired
    private AdditionalExpensesRepo additionalExpensesRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private RegionRepo regionRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ExMillPriceRepo exMillPriceRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private MessageSource messageSource;
    @Autowired
    private FirebaseService firebaseService;

    @Transactional
    public AdditionalExpensesDTO createAdditionalExpenses(AdditionalExpensesDTO dto)
            throws EntityNotFoundException, InvalidArgumentException {
        Mill mill = millRepo.findByIdAndDeletedFalse(dto.getMillId())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("global.mill.notFound.message", null)
                ));

        Optional<ProductBagMapping> productBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(dto.getProductId());
        if (productBagMapping.isEmpty()) {
            throw new EntityNotFoundException(
                    massagesUtil.languageProcess("AdditionalExpensesService.createAdditionalExpenses.ProductNotFound.message", null)
            );
        }

        Optional<AdditionalExpenses> optionalExpense = additionalExpensesRepo.findByProductIdAndRegionIdAndMillId(dto.getProductId(), dto.getRegionId(), mill.getId());
        AdditionalExpenses expense;

        if (optionalExpense.isPresent()) {
            expense = optionalExpense.get();
            if (!expense.isDeleted()) {
                throw new InvalidArgumentException(
                        massagesUtil.languageProcess("AdditionalExpensesService.createAdditionalExpenses.AlreadyExists.message", null)
                );
            }
            expense.setDeleted(false);
        } else {
            expense = new AdditionalExpenses();
            expense.setRegionId(dto.getRegionId());
            expense.setProductId(dto.getProductId());
            expense.setMillId(mill.getId());
        }
        if (Objects.isNull(dto.getPricePerQuintal()) && Objects.isNull(dto.getPricePerBag())) {
            ExMillPrice exMillPrice = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdAndDeletedFalse(dto.getProductId(), mill.getId()).orElse(ExMillPrice.builder().build());
            dto.setPricePerQuintal(calculateFromPercentage(Objects.requireNonNullElse(dto.getPercentage(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(exMillPrice.getUnitPricePerQuintal(), BigDecimal.ZERO)));
        }

        expense.setPricePerQuintal(Objects.requireNonNullElse(dto.getPricePerQuintal(),
                BigDecimal.valueOf(super.calculatePerQuintalPrice(Objects.requireNonNullElse(dto.getPricePerBag(), BigDecimal.ZERO).doubleValue(), productBagMapping.get().getBagWeight()))));
        expense.setPricePerBag(Objects.requireNonNullElse(dto.getPricePerBag(),
                BigDecimal.valueOf(super.calculatePerBagPrice(expense.getPricePerQuintal().doubleValue(), productBagMapping.get().getBagWeight()))));
        if (dto.getPercentage() != null && dto.getPercentage().compareTo(BigDecimal.ZERO) > 0) { // If percentage is provided and greater than 0
            expense.setPercentage(dto.getPercentage());
        } else {
            ExMillPrice exMillPrice = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdAndDeletedFalse(dto.getProductId(), mill.getId()).orElse(ExMillPrice.builder().build());
            expense.setPercentage(calculatePercentage(expense.getPricePerQuintal(), Objects.requireNonNullElse(exMillPrice.getUnitPricePerQuintal(), BigDecimal.ZERO)));
        }
        expense = additionalExpensesRepo.save(expense);
        return mapFromAdditionalExpensesEntity(expense);
    }

    @Transactional
    public AdditionalExpensesDTO updateAdditionalExpenses(AdditionalExpensesDTO additionalExpensesDTO) throws EntityNotFoundException {
        AdditionalExpenses additionalExpenses;
        if (additionalExpensesDTO.getId() != null) {
            additionalExpenses = additionalExpensesRepo.findByIdAndDeletedFalse(additionalExpensesDTO.getId())
                    .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.updateAdditionalExpenses.EntityNotFound.message", null)));
        } else {
            additionalExpenses = new AdditionalExpenses();
        }
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getRegionId(), additionalExpenses::setRegionId);
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getProductId(), additionalExpenses::setProductId);
        PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getMillId(), additionalExpenses::setMillId);

        Optional<ProductBagMapping> productBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(additionalExpenses.getProductId());
        if (productBagMapping.isPresent()) {
            if (additionalExpenses.getPricePerQuintal().compareTo(additionalExpensesDTO.getPricePerQuintal()) == 0) {
                additionalExpenses.setPricePerQuintal(BigDecimal.valueOf(super.calculatePerQuintalPrice(Objects.requireNonNullElse(additionalExpensesDTO.getPricePerBag(), BigDecimal.ZERO).doubleValue(), productBagMapping.get().getBagWeight())));
                additionalExpenses.setPricePerBag(Objects.requireNonNullElse(additionalExpensesDTO.getPricePerBag(),
                        BigDecimal.valueOf(super.calculatePerBagPrice(additionalExpenses.getPricePerQuintal().doubleValue(), productBagMapping.get().getBagWeight()))));
            } else {
                additionalExpenses.setPricePerQuintal(Objects.requireNonNullElse(additionalExpensesDTO.getPricePerQuintal(),
                        BigDecimal.valueOf(super.calculatePerQuintalPrice(Objects.requireNonNullElse(additionalExpensesDTO.getPricePerBag(), BigDecimal.ZERO).doubleValue(), productBagMapping.get().getBagWeight()))));
                additionalExpenses.setPricePerBag(BigDecimal.valueOf(super.calculatePerBagPrice(additionalExpenses.getPricePerQuintal().doubleValue(), productBagMapping.get().getBagWeight())));
            }

            ExMillPrice exMillPrice = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdAndDeletedFalse(additionalExpenses.getProductId(), additionalExpenses.getId()).orElse(ExMillPrice.builder().build());
            additionalExpenses.setPercentage(calculatePercentage(additionalExpenses.getPricePerQuintal(), Objects.requireNonNullElse(exMillPrice.getUnitPricePerQuintal(), BigDecimal.ZERO)));

        } else {
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPricePerQuintal(), additionalExpenses::setPricePerQuintal);
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPricePerBag(), additionalExpenses::setPricePerBag);
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPercentage(), additionalExpenses::setPercentage);
        }

        if (additionalExpensesDTO.getPercentage() != null) {
            additionalExpenses.setPercentage(additionalExpensesDTO.getPercentage());
        } else {
            ExMillPrice exMillPrice = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdAndDeletedFalse(additionalExpenses.getProductId(), additionalExpenses.getMillId()).orElse(ExMillPrice.builder().build());
            additionalExpenses.setPercentage(calculatePercentage(additionalExpenses.getPricePerQuintal(), Objects.requireNonNullElse(exMillPrice.getUnitPricePerQuintal(), BigDecimal.ZERO)));
        }

        AdditionalExpenses updatedAdditionalExpenses = additionalExpensesRepo.save(additionalExpenses);
        return mapFromAdditionalExpensesEntity(updatedAdditionalExpenses);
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
            }
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getPercentage(), additionalExpenses::setPercentage);
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getProductId(), additionalExpenses::setProductId);
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getRegionId(), additionalExpenses::setRegionId);
            PartialUpdateUtil.updateIfNotNull(additionalExpensesDTO.getMillId(), additionalExpenses::setMillId);
            additionalExpenses.setPricePerBag(Objects.requireNonNullElse(additionalExpensesDTO.getPricePerBag(),
                    Objects.requireNonNullElse(additionalExpenses.getPricePerQuintal(), BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN)));
            additionalExpenses.setPricePerQuintal(Objects.requireNonNullElse(additionalExpensesDTO.getPricePerQuintal(),
                    Objects.requireNonNullElse(additionalExpenses.getPricePerBag(), BigDecimal.ZERO).multiply(BigDecimal.valueOf(100))));
            if (additionalExpensesDTO.getPercentage() != null) {
                additionalExpenses.setPercentage(additionalExpensesDTO.getPercentage());
            } else {
                ExMillPrice exMillPrice = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdAndDeletedFalse(additionalExpenses.getProductId(), additionalExpenses.getMillId()).orElse(ExMillPrice.builder().build());
                additionalExpenses.setPercentage(calculatePercentage(additionalExpenses.getPricePerQuintal(), Objects.requireNonNullElse(exMillPrice.getUnitPricePerQuintal(), BigDecimal.ZERO)));
            }

            additionalExpenses = additionalExpensesRepo.save(additionalExpenses);

            updatedList.add(mapFromAdditionalExpensesEntity(additionalExpenses));
        }
        sendAdditionalExpenseUpdateMessage(updatedList);
        return updatedList;
    }

    public ResponseWithLastUpdate<AdditionalExpensesDTO> getAdditionalExpenses() {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        List<AdditionalExpensesDTO> additionalExpensesDTOS = additionalExpensesRepo.findAllByMillIdInAndDeletedFalse(authUserDetails.getMills()).stream()
                .map(this::mapFromAdditionalExpensesEntity)
                .collect(Collectors.toList());

        LocalDateTime lastUpdate = additionalExpensesRepo.findLastUpdateTime();

        return new ResponseWithLastUpdate<>(
                additionalExpensesDTOS,
                lastUpdate
        );
    }

    public List<AdditionalExpensesDTO> getAdditionalExpensesBaseOnRegion(Long regionId) {
        return additionalExpensesRepo.findAllByRegionIdAndDeletedFalse(regionId).stream()
                .map(this::mapFromAdditionalExpensesEntity)
                .collect(Collectors.toList());
    }

    public ResponseWithLastUpdate<AdditionalExpensesResponse> getAllAdditionalExpenses() throws InvalidArgumentException {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        if (authUserDetails.getMills().isEmpty()) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.user.mill.not.associated.message", null));
        }
        List<AdditionalExpenses> additionalExpenses = additionalExpensesRepo.findAllByMillIdInAndDeletedFalse(authUserDetails.getMills());
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse();
        AtomicInteger index = new AtomicInteger(1);
        return new ResponseWithLastUpdate<>(regionRepo.findAllByDeletedFalse().stream().map(region ->
                AdditionalExpensesResponse.builder()
                        .regionId(region.getId())
                        .regionName(LanguageDetect.getFieldValue(region, "regionName"))
                        .products(productBagMappings.stream()
                                .map(product -> {
                                    // Find the additional expenses for the current product and region
                                    AdditionalExpenses expenses = additionalExpenses.stream()
                                            .filter(e -> e.getRegionId().equals(region.getId()) && e.getProductId().equals(product.getId()))
                                            .findFirst()
                                            .orElse(null);
                                    List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(product.getId(), authUserDetails.getMills());

                                    // Map product to ProductListForAdditionalExpenses
                                    return new ProductListForAdditionalExpenses(
                                            index.getAndIncrement(),
                                            expenses != null ? expenses.getId() : null,
                                            region.getId(),
                                            authUserDetails.getMills().isEmpty() ? null : authUserDetails.getMills().get(0),
                                            product.getId(),
                                            LanguageDetect.getFieldValue(product.getProduct(), "productName") + " " + product.getBagWeight() + " " + massagesUtil.languageProcess("global.weight.name", null),
                                            expenses != null ? expenses.getPricePerQuintal() : null,
                                            expenses != null ? expenses.getPricePerBag() : null,
                                            expenses != null ? expenses.getPercentage() : null,
                                            exMillPrices.stream()
                                                    .map(ExMillPrice::getUnitPricePerQuintal)
                                                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                                                    .divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), 3, RoundingMode.DOWN),
                                            exMillPrices.stream()
                                                    .map(ExMillPrice::getUnitPricePerBag)
                                                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                                                    .divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), 3, RoundingMode.DOWN),
                                            product.getProduct().getProductNameHindi()
                                    );
                                })
                                .collect(Collectors.toList()) // Collect the products into a list
                        )
                        .build()

        ).toList(), additionalExpensesRepo.findLastUpdateTime());
    }

    public ResponseWithLastUpdate<AdditionalExpensesFormatResponse> getAllAdditionalExpensesHindi() {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse();
        List<Mill> mills;
        if (authUserDetails.getRoles().contains(Roles.ADMIN.name())) {
            mills = millRepo.findAllByDeletedFalse();
        } else {
            mills = millRepo.findAllByIdInAndDeletedFalse(authUserDetails.getMills());
        }
        List<Region> regions = regionRepo.findAllByDeletedFalse();
        AtomicInteger index = new AtomicInteger(1);
        return new ResponseWithLastUpdate<>(
                mills.stream().map(mill -> new AdditionalExpensesFormatResponse(
                        mill.getId(),
                        LanguageDetect.getFieldValue(mill, "millName"),
                        regions.stream().map(region ->
                                AdditionalExpensesResponse.builder()
                                        .regionId(region.getId())
                                        .regionName(LanguageDetect.getFieldValue(region, "regionName"))
                                        .products(productBagMappings.stream().map(product -> {
                                            AdditionalExpenses expenses = additionalExpensesRepo.findByProductIdAndRegionIdAndMillIdAndDeletedFalse(product.getId(), region.getId(), mill.getId()).orElse(AdditionalExpenses.builder().build());
                                            ExMillPrice exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdAndDeletedFalse(product.getId(), mill.getId()).orElse(ExMillPrice.builder().build());
                                            return new ProductListForAdditionalExpenses(
                                                    index.getAndIncrement(),
                                                    expenses.getId(),
                                                    region.getId(),
                                                    mill.getId(),
                                                    product.getId(),
                                                    LanguageDetect.getFieldValue(product.getProduct(), "productName") + " " + product.getBagWeight() + " " + massagesUtil.languageProcess("global.weight.name", null),
                                                    Objects.requireNonNullElse(expenses.getPricePerQuintal(), BigDecimal.ZERO),
                                                    Objects.requireNonNullElse(expenses.getPricePerBag(), BigDecimal.ZERO),
                                                    Objects.requireNonNullElse(expenses.getPercentage(), BigDecimal.ZERO),
                                                    Objects.requireNonNullElse(exMillPrices.getUnitPricePerQuintal(), BigDecimal.ZERO),
                                                    Objects.requireNonNullElse(exMillPrices.getUnitPricePerBag(), BigDecimal.ZERO),
                                                    product.getProduct().getProductNameHindi() + " " + product.getBagWeight() + " " + messageSource.getMessage("global.weight.name", null, Language.HINDI.getLocale())
                                            );
                                        }).collect(Collectors.toList()))
                                        .build()).toList())).toList(),
                additionalExpensesRepo.findLastUpdateTime());
    }

    @Transactional
    public AdditionalExpensesDTO deleteAdditionalExpenses(Long id) throws EntityNotFoundException {
        AdditionalExpenses additionalExpenses = additionalExpensesRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.deleteAdditionalExpenses.EntityNotFound.message", null)));

        additionalExpenses.setDeleted(true);
        AdditionalExpenses updatedAdditionalExpenses = additionalExpensesRepo.save(additionalExpenses);
        return mapFromAdditionalExpensesEntity(updatedAdditionalExpenses);
    }

    public AdditionalExpensesDTO getById(Long id) throws EntityNotFoundException {
        AdditionalExpenses additionalExpenses = additionalExpensesRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.getById.EntityNotFound.message", null)));

        return mapFromAdditionalExpensesEntity(additionalExpenses);
    }

    @Async
    protected void sendAdditionalExpenseUpdateMessage(List<AdditionalExpensesDTO> freightDTOList) {
        Set<Long> millIds = freightDTOList.stream()
                .map(AdditionalExpensesDTO::getMillId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<String> millNames = millRepo.findAllById(millIds).stream()
                .map(Mill::getMillName)
                .toList();
        firebaseService.sendNotification(
                "Additional expenses updated",
                String.format("Additional expenses prices have been updated for %s",
                        StringUtils.hasLength(String.join(", ", millNames)) ? String.join(", ", millNames) : "--"),
                "dashboard",
                Roles.SALE_MANAGER,
                Map.of(
                        "index", "0"
                )

        );
    }

    private BigDecimal calculatePercentage(BigDecimal amount, BigDecimal unitPrice) {
        return Objects.requireNonNullElse(amount, BigDecimal.ZERO)
                .divide(Objects.requireNonNullElse(Objects.equals(unitPrice, BigDecimal.ZERO) ? BigDecimal.ONE : unitPrice, BigDecimal.ONE), 3, RoundingMode.DOWN)
                .multiply(BigDecimal.valueOf(100));
    }

    private BigDecimal calculateFromPercentage(BigDecimal percentage, BigDecimal unitPrice) {
        return Objects.requireNonNullElse(unitPrice, BigDecimal.ZERO).multiply(Objects.requireNonNullElse(percentage, BigDecimal.ZERO)).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN);
    }
}
