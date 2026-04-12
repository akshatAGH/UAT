/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.prices;

import com.upheadmanagment.millmitra.dto.request_response.ResponseWithLastUpdate;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.prices.AdditionalExpensesDTO;
import com.upheadmanagment.millmitra.dto.request_response.prices.AdditionalExpensesResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.record.AdditionalExpensesFormatResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.record.ProductListForAdditionalExpenses;
import com.upheadmanagment.millmitra.entity.prices.AdditionalExpenses;
import com.upheadmanagment.millmitra.entity.prices.ExMillPrice;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.sales.Region;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.prices.AdditionalExpensesRepo;
import com.upheadmanagment.millmitra.repository.prices.ExMillPriceRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.setting.RegionRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import com.upheadmanagment.millmitra.utils.sauda.sales.ProductHelper;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Service class for managing additional expenses.
 * <p>
 * This class provides methods to create, update, retrieve, and delete additional expenses.
 * It also includes methods for calculating percentages and amounts, as well as sending notifications.
 */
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
    private FirebaseService firebaseService;
    @Autowired
    private ProductHelper productHelper;
    @Autowired
    private SalesSaudaHelper salesSaudaHelper;

    /**
     * Creates a new AdditionalExpenses entity or updates an existing one based on the provided DTO.
     * <p>
     * The method performs the following steps:
     * 1. Validates the existence of the associated Mill and ProductBagMapping entities.
     * 2. Checks if an AdditionalExpenses entity already exists for the given product, region, and mill.
     * - If it exists and is marked as deleted, it reactivates the entity.
     * - If it exists and is not deleted, it throws an exception.
     * 3. Calculates the price per quintal and price per bag based on the provided values or defaults.
     * 4. Calculates the percentage based on the price per quintal and the unit price from ExMillPrice.
     * 5. Saves the entity to the database and maps it to an AdditionalExpensesDTO.
     *
     * @param dto the AdditionalExpensesDTO containing the data for the entity
     * @return the mapped AdditionalExpensesDTO after saving the entity
     * @throws EntityNotFoundException  if the associated Mill or ProductBagMapping is not found
     * @throws InvalidArgumentException if the AdditionalExpenses entity already exists and is not deleted
     */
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
                salesSaudaHelper.getPricePerQuintal(
                        Objects.requireNonNullElse(dto.getPricePerBag(), BigDecimal.ZERO),
                        productBagMapping.map(p -> p.getBagWeight() != null ? BigDecimal.valueOf(p.getBagWeight()) : BigDecimal.ONE).orElse(BigDecimal.ONE),
                        productBagMapping.map(p -> p.getNoPerUnit() != null ? p.getNoPerUnit() : BigDecimal.ONE).orElse(BigDecimal.ONE))));
        expense.setPricePerBag(Objects.requireNonNullElse(dto.getPricePerBag(),
                salesSaudaHelper.getPricePerBag(
                        expense.getPricePerQuintal(),
                        productBagMapping.map(p -> p.getBagWeight() != null ? BigDecimal.valueOf(p.getBagWeight()) : BigDecimal.ONE).orElse(BigDecimal.ONE),
                        productBagMapping.map(p -> p.getNoPerUnit() != null ? p.getNoPerUnit() : BigDecimal.ONE).orElse(BigDecimal.ONE))));
        if (dto.getPercentage() != null && dto.getPercentage().compareTo(BigDecimal.ZERO) > 0) { // If percentage is provided and greater than 0
            expense.setPercentage(dto.getPercentage());
        } else {
            ExMillPrice exMillPrice = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdAndDeletedFalse(dto.getProductId(), mill.getId()).orElse(ExMillPrice.builder().build());
            expense.setPercentage(calculatePercentage(expense.getPricePerQuintal(), Objects.requireNonNullElse(exMillPrice.getUnitPricePerQuintal(), BigDecimal.ZERO)));
        }
        expense = additionalExpensesRepo.save(expense);
        return mapFromAdditionalExpensesEntity(expense);
    }

    /**
     * Updates an existing AdditionalExpenses entity or creates a new one if it does not exist.
     * <p>
     * The method performs the following:
     * - Retrieves the entity by ID if provided, or creates a new one.
     * - Updates the entity fields with the provided DTO values.
     * - Calculates price and percentage if necessary.
     * - Saves the updated entity to the database.
     *
     * @param additionalExpensesDTO the DTO containing the data for the entity
     * @return the updated or newly created AdditionalExpensesDTO
     * @throws EntityNotFoundException if the entity is not found
     */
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
            BigDecimal bw  = productBagMapping.get().getBagWeight()  != null ? BigDecimal.valueOf(productBagMapping.get().getBagWeight())  : BigDecimal.ONE;
            BigDecimal npu = productBagMapping.get().getNoPerUnit() != null ? productBagMapping.get().getNoPerUnit() : BigDecimal.ONE;
            additionalExpenses.setPricePerBag(Objects.requireNonNullElse(additionalExpensesDTO.getPricePerBag(),
                    salesSaudaHelper.getPricePerBag(
                            Objects.requireNonNullElse(additionalExpensesDTO.getPricePerQuintal(), BigDecimal.ZERO), bw, npu)));
            additionalExpenses.setPricePerQuintal(Objects.requireNonNullElse(additionalExpensesDTO.getPricePerQuintal(),
                    salesSaudaHelper.getPricePerQuintal(
                            Objects.requireNonNullElse(additionalExpensesDTO.getPricePerBag(), BigDecimal.ZERO), bw, npu)));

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

    /**
     * Updates a list of AdditionalExpenses entities in bulk.
     * <p>
     * The method performs the following:
     * - Iterates through the provided list of DTOs.
     * - Retrieves or creates entities for each DTO.
     * - Updates entity fields with provided values.
     * - Calculates price and percentage if necessary.
     * - Saves the updated entities to the database.
     * - Sends a notification after updating.
     *
     * @param additionalExpensesList the list of AdditionalExpensesDTOs to update
     * @return the list of updated AdditionalExpensesDTOs
     */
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
            // Look up product bag mapping to get correct bagWeight/noPerUnit for conversions
            Optional<ProductBagMapping> pbmOpt = productBagMappingRepo.findByIdAndDeletedFalse(additionalExpenses.getProductId());
            BigDecimal bw  = (pbmOpt.isPresent() && pbmOpt.get().getBagWeight()  != null) ? BigDecimal.valueOf(pbmOpt.get().getBagWeight())  : BigDecimal.ONE;
            BigDecimal npu = (pbmOpt.isPresent() && pbmOpt.get().getNoPerUnit() != null)  ? pbmOpt.get().getNoPerUnit() : BigDecimal.ONE;
            // Determine effective per-quintal and per-bag, auto-calculating the missing one
            BigDecimal effectiveQuintal = Objects.requireNonNullElse(additionalExpensesDTO.getPricePerQuintal(),
                    Objects.requireNonNullElse(additionalExpenses.getPricePerQuintal(), BigDecimal.ZERO));
            BigDecimal effectiveBag = Objects.requireNonNullElse(additionalExpensesDTO.getPricePerBag(),
                    Objects.requireNonNullElse(additionalExpenses.getPricePerBag(), BigDecimal.ZERO));
            additionalExpenses.setPricePerBag(additionalExpensesDTO.getPricePerBag() != null
                    ? additionalExpensesDTO.getPricePerBag()
                    : salesSaudaHelper.getPricePerBag(effectiveQuintal, bw, npu));
            additionalExpenses.setPricePerQuintal(additionalExpensesDTO.getPricePerQuintal() != null
                    ? additionalExpensesDTO.getPricePerQuintal()
                    : salesSaudaHelper.getPricePerQuintal(effectiveBag, bw, npu));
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

    /**
     * Converts an AdditionalExpenses entity into an AdditionalExpensesDTO.
     * <p>
     * The method extracts relevant fields from the entity and maps them to the DTO.
     * This includes fields such as region, product, mill, price details, and percentage.
     *
     * @return the mapped AdditionalExpensesDTO
     */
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

    /**
     * Retrieves additional expenses based on the provided region ID.
     * <p>
     * This method fetches all additional expenses associated with the given region ID
     * and maps them to DTOs for further processing or response.
     *
     * @param regionId the ID of the region for which additional expenses are to be retrieved
     * @return a list of AdditionalExpensesDTO objects representing the additional expenses
     */
    public List<AdditionalExpensesDTO> getAdditionalExpensesBaseOnRegion(Long regionId) {
        return additionalExpensesRepo.findAllByRegionIdAndDeletedFalse(regionId).stream()
                .map(this::mapFromAdditionalExpensesEntity)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves all additional expenses grouped by regions and products.
     * <p>
     * This method fetches additional expenses for all regions and maps them to a structured response
     * containing region details, product details, and associated expense information.
     *
     * @return a ResponseWithLastUpdate object containing grouped additional expenses
     * @throws InvalidArgumentException if the user is not associated with any mills
     */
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
                                            productHelper.buildSkuLanguageAwareSpaced(product),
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

    /**
     * Retrieves all additional expenses in Hindi format grouped by mills and regions.
     * <p>
     * This method fetches additional expenses for all mills and regions, maps them to a structured response
     * in Hindi, and includes details such as region, product, and expense information.
     *
     * @return a ResponseWithLastUpdate object containing grouped additional expenses in Hindi
     */
    public ResponseWithLastUpdate<AdditionalExpensesFormatResponse> getAllAdditionalExpensesHindi(String name) {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse();
        List<Mill> mills;
        if (authUserDetails.getRoles().contains(Roles.ADMIN.name())) {
            mills = millRepo.findAllByDeletedFalse();
        } else {
            mills = millRepo.findAllByIdInAndDeletedFalse(authUserDetails.getMills());
        }

        if (StringUtils.hasText(name)) {
            String search = name.toLowerCase();
            productBagMappings = productBagMappings.stream()
                    .filter(p -> (p.getProduct().getProductName() != null && p.getProduct().getProductName().toLowerCase().contains(search)) ||
                            (p.getProduct().getProductNameHindi() != null && p.getProduct().getProductNameHindi().toLowerCase().contains(search)))
                    .toList();
        }
        final List<ProductBagMapping> filteredMappings = productBagMappings;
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
                                        .products(filteredMappings.stream().map(product -> {
                                            AdditionalExpenses expenses = additionalExpensesRepo.findByProductIdAndRegionIdAndMillIdAndDeletedFalse(product.getId(), region.getId(), mill.getId()).orElse(AdditionalExpenses.builder().build());
                                            ExMillPrice exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdAndDeletedFalse(product.getId(), mill.getId()).orElse(ExMillPrice.builder().build());
                                            return new ProductListForAdditionalExpenses(
                                                    index.getAndIncrement(),
                                                    expenses.getId(),
                                                    region.getId(),
                                                    mill.getId(),
                                                    product.getId(),
                                                     productHelper.buildSkuLanguageAwareSpaced(product),
                                                     Objects.requireNonNullElse(expenses.getPricePerQuintal(), BigDecimal.ZERO),
                                                     Objects.requireNonNullElse(expenses.getPricePerBag(), BigDecimal.ZERO),
                                                     Objects.requireNonNullElse(expenses.getPercentage(), BigDecimal.ZERO),
                                                     Objects.requireNonNullElse(exMillPrices.getUnitPricePerQuintal(), BigDecimal.ZERO),
                                                     Objects.requireNonNullElse(exMillPrices.getUnitPricePerBag(), BigDecimal.ZERO),
                                                     productHelper.buildSkuHindiRaw(product)
                                            );
                                        }).collect(Collectors.toList()))
                                        .build()).toList())).toList(),
                additionalExpensesRepo.findLastUpdateTime());
    }

    /**
     * Deletes an AdditionalExpenses entity by marking it as deleted.
     * <p>
     * This method retrieves the entity by its ID, marks it as deleted, and saves the updated entity.
     *
     * @param id the ID of the AdditionalExpenses entity to delete
     * @return the updated AdditionalExpensesDTO after marking the entity as deleted
     * @throws EntityNotFoundException if the entity is not found
     */
    @Transactional
    public AdditionalExpensesDTO deleteAdditionalExpenses(Long id) throws EntityNotFoundException {
        AdditionalExpenses additionalExpenses = additionalExpensesRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.deleteAdditionalExpenses.EntityNotFound.message", null)));

        additionalExpenses.setDeleted(true);
        AdditionalExpenses updatedAdditionalExpenses = additionalExpensesRepo.save(additionalExpenses);
        return mapFromAdditionalExpensesEntity(updatedAdditionalExpenses);
    }

    /**
     * Retrieves an AdditionalExpensesDTO by its ID.
     * <p>
     * This method fetches the AdditionalExpenses entity by its ID, ensuring it is not marked as deleted,
     * and maps it to a DTO for further processing or response.
     *
     * @param id the ID of the AdditionalExpenses entity to retrieve
     * @return the mapped AdditionalExpensesDTO
     * @throws EntityNotFoundException if the entity is not found or marked as deleted
     */
    public AdditionalExpensesDTO getById(Long id) throws EntityNotFoundException {
        AdditionalExpenses additionalExpenses = additionalExpensesRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("AdditionalExpensesService.getById.EntityNotFound.message", null)));

        return mapFromAdditionalExpensesEntity(additionalExpenses);
    }

    /**
     * Sends a notification about updated additional expenses.
     * <p>
     * This method collects mill IDs and names from the provided list of freight DTOs,
     * and sends a notification to the relevant users about the updated additional expenses.
     *
     * @param freightDTOList the list of AdditionalExpensesDTOs containing updated expense details
     */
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

    /**
     * Calculates the percentage based on the given amount and unit price.
     * <p>
     * This method divides the amount by the unit price and multiplies by 100 to get the percentage.
     * If the unit price is zero, it defaults to 1 to avoid division by zero.
     *
     * @param amount    the amount to calculate the percentage for
     * @param unitPrice the unit price to use in the calculation
     * @return the calculated percentage
     */
    private BigDecimal calculatePercentage(BigDecimal amount, BigDecimal unitPrice) {
        return Objects.requireNonNullElse(amount, BigDecimal.ZERO)
                .divide(Objects.requireNonNullElse(Objects.equals(unitPrice, BigDecimal.ZERO) ? BigDecimal.ONE : unitPrice, BigDecimal.ONE), 3, RoundingMode.DOWN)
                .multiply(BigDecimal.valueOf(100));
    }

    /**
     * Calculates the amount based on the given percentage and unit price.
     * <p>
     * This method multiplies the unit price by the percentage and divides by 100 to get the calculated amount.
     * If the unit price or percentage is null, it defaults to zero.
     *
     * @param percentage the percentage to calculate the amount for
     * @param unitPrice  the unit price to use in the calculation
     * @return the calculated amount
     */
    private BigDecimal calculateFromPercentage(BigDecimal percentage, BigDecimal unitPrice) {
        return Objects.requireNonNullElse(unitPrice, BigDecimal.ZERO).multiply(Objects.requireNonNullElse(percentage, BigDecimal.ZERO)).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN);
    }
}
