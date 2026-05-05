/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.production;

import com.upheadmanagment.millmitra.dto.request_response.production.RepackagingDTO;
import com.upheadmanagment.millmitra.entity.inventory.StockStatement;
import com.upheadmanagment.millmitra.entity.production.Repackaging;
import com.upheadmanagment.millmitra.entity.settings.OutsourceMainProduct;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.inventory.StockStatementRepo;
import com.upheadmanagment.millmitra.repository.production.RepackagingRepo;
import com.upheadmanagment.millmitra.repository.setting.OutsourceMainProductRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.inventory.OutsourceProductStockService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * RepackagingService
 * Service for managing repackaging operations for outsourced products
 *
 * @author SUNIT MAL
 * @since 13-01-26
 */
@Service
@RequiredArgsConstructor
public class RepackagingService extends BaseService {

    private final MassagesUtil massagesUtil;
    private final RepackagingRepo repackagingRepo;
    private final OutsourceMainProductRepo outsourceMainProductRepo;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final StockStatementRepo stockStatementRepo;
    private final OutsourceProductStockService outsourceProductStockService;

    /**
     * createRepackaging - Creates a new repackaging record.
     * <p>
     * Logic:
     * This method creates a new Repackaging entity to capture the repacked quantity
     * of outsourced products (like dalia, pasta, poha) that are produced outside
     * and only repacked in the factory.
     *
     * @param request The DTO containing the details of the repackaging operation
     * @return The created repackaging record as a RepackagingDTO
     * @throws EntityNotFoundException If the outsource product or target product is not found
     */
    @Transactional
    public RepackagingDTO createRepackaging(RepackagingDTO request) throws EntityNotFoundException {
        SourceReferences sourceReferences = resolveSourceReferences(request);
        BigDecimal mainProductQuantity = resolveMainProductQuantity(request);
        BigDecimal repackagedQuantity = resolveRepackagedQuantity(request, mainProductQuantity);
        BigDecimal inventoryAdjustment = resolveInventoryAdjustment(request);

        ProductBagMapping toProductBagMapping = productBagMappingRepo
                .findByIdAndDeletedFalse(request.getToProductBagMapping().getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("RepackagingService.ToProduct.EntityNotFoundException.message", null)));

        Repackaging repackaging = Repackaging.builder()
                .outsourceMainProduct(sourceReferences.outsourceMainProduct())
                .fromProductBagMapping(sourceReferences.fromProductBagMapping())
                .toProductBagMapping(toProductBagMapping)
                .mainProductQuantity(mainProductQuantity)
                .repackagedQuantity(repackagedQuantity)
                .inventoryAdjustment(inventoryAdjustment)
                .quantity(repackagedQuantity)
                .build();

        repackaging = repackagingRepo.save(repackaging);

        LocalDateTime now = LocalDateTime.now();
        stockUpdate(toProductBagMapping, repackagedQuantity, now);
        stockReduce(sourceReferences.fromProductBagMapping(), mainProductQuantity, now);
        outsourceProductStockService.updateRepackagingConsumption(
                sourceReferences.outsourceMainProduct() != null ? sourceReferences.outsourceMainProduct().getId() : null,
                sourceReferences.fromProductBagMapping() != null ? sourceReferences.fromProductBagMapping().getId() : null,
                mainProductQuantity,
                inventoryAdjustment,
                now
        );
        return mapToDTO(repackaging);
    }

    /**
     * updateRepackaging - Updates an existing repackaging record.
     * <p>
     * Logic:
     * This method retrieves a repackaging record by its ID and updates its fields if they are not null.
     *
     * @param request The DTO containing the updated details of the repackaging operation
     * @return The updated repackaging record as a RepackagingDTO
     * @throws EntityNotFoundException If the repackaging record is not found
     */
    @Transactional
    public RepackagingDTO updateRepackaging(RepackagingDTO request) throws EntityNotFoundException {
        Repackaging repackaging = repackagingRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("RepackagingService.Global.EntityNotFoundException.message", null)));
        BigDecimal previousMainProductQuantity = resolveMainProductQuantity(repackaging);
        BigDecimal previousRepackagedQuantity = resolveRepackagedQuantity(repackaging);
        BigDecimal previousInventoryAdjustment = Objects.requireNonNullElse(repackaging.getInventoryAdjustment(), BigDecimal.ZERO);
        OutsourceMainProduct previousOutsource = repackaging.getOutsourceMainProduct();
        ProductBagMapping previousFromProduct = repackaging.getFromProductBagMapping();
        ProductBagMapping previousToProduct = repackaging.getToProductBagMapping();

        SourceReferences sourceReferences = resolveSourceReferences(request);

        repackaging.setOutsourceMainProduct(sourceReferences.outsourceMainProduct());
        repackaging.setFromProductBagMapping(sourceReferences.fromProductBagMapping());

        if (request.getOutsourceMainProduct() != null && request.getOutsourceMainProduct().getId() != null) {
            OutsourceMainProduct outsourceMainProduct = outsourceMainProductRepo
                    .findByIdAndDeletedFalse(request.getOutsourceMainProduct().getId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            massagesUtil.languageProcess("RepackagingService.OutsourceProduct.EntityNotFoundException.message", null)));
            repackaging.setOutsourceMainProduct(outsourceMainProduct);
        }

        if (request.getToProductBagMapping() != null && request.getToProductBagMapping().getId() != null) {
            ProductBagMapping toProductBagMapping = productBagMappingRepo
                    .findByIdAndDeletedFalse(request.getToProductBagMapping().getId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            massagesUtil.languageProcess("RepackagingService.ToProduct.EntityNotFoundException.message", null)));
            repackaging.setToProductBagMapping(toProductBagMapping);
        }

        PartialUpdateUtil.updateIfNotNull(request.getMainProductQuantity(), repackaging::setMainProductQuantity);
        PartialUpdateUtil.updateIfNotNull(request.getRepackagedQuantity(), repackaging::setRepackagedQuantity);
        PartialUpdateUtil.updateIfNotNull(request.getInventoryAdjustment(), repackaging::setInventoryAdjustment);
        if (request.getQuantity() != null) {
            repackaging.setQuantity(request.getQuantity());
            if (request.getRepackagedQuantity() == null) {
                repackaging.setRepackagedQuantity(request.getQuantity());
            }
        }
        if (repackaging.getRepackagedQuantity() == null) {
            repackaging.setRepackagedQuantity(Objects.requireNonNullElse(repackaging.getQuantity(), BigDecimal.ZERO));
        }
        if (repackaging.getQuantity() == null) {
            repackaging.setQuantity(repackaging.getRepackagedQuantity());
        }
        if (repackaging.getMainProductQuantity() == null) {
            repackaging.setMainProductQuantity(repackaging.getRepackagedQuantity());
        }
        if (repackaging.getInventoryAdjustment() == null) {
            repackaging.setInventoryAdjustment(BigDecimal.ZERO);
        }
        repackaging = repackagingRepo.save(repackaging);

        LocalDateTime eventTime = Objects.requireNonNullElse(repackaging.getCreatedAt(), LocalDateTime.now());
        stockUpdate(previousToProduct, previousRepackagedQuantity.negate(), eventTime);
        stockReduce(previousFromProduct, previousMainProductQuantity.negate(), eventTime);
        outsourceProductStockService.updateRepackagingConsumption(
                previousOutsource != null ? previousOutsource.getId() : null,
                previousFromProduct != null ? previousFromProduct.getId() : null,
                previousMainProductQuantity.negate(),
                previousInventoryAdjustment.negate(),
                eventTime
        );

        BigDecimal currentMainProductQuantity = resolveMainProductQuantity(repackaging);
        BigDecimal currentRepackagedQuantity = resolveRepackagedQuantity(repackaging);
        BigDecimal currentInventoryAdjustment = Objects.requireNonNullElse(repackaging.getInventoryAdjustment(), BigDecimal.ZERO);

        stockUpdate(repackaging.getToProductBagMapping(), currentRepackagedQuantity, eventTime);
        stockReduce(repackaging.getFromProductBagMapping(), currentMainProductQuantity, eventTime);
        outsourceProductStockService.updateRepackagingConsumption(
                repackaging.getOutsourceMainProduct() != null ? repackaging.getOutsourceMainProduct().getId() : null,
                repackaging.getFromProductBagMapping() != null ? repackaging.getFromProductBagMapping().getId() : null,
                currentMainProductQuantity,
                currentInventoryAdjustment,
                eventTime
        );
        return mapToDTO(repackaging);
    }

    /**
     * bulkUpdateRepackaging - Updates multiple repackaging records in bulk.
     * <p>
     * Logic:
     * This method iterates through a list of repackaging DTOs and updates each one.
     *
     * @param repackagingList The list of repackaging DTOs to be updated
     * @return A list of updated repackaging records as RepackagingDTOs
     */
    @Transactional
    public List<RepackagingDTO> bulkUpdateRepackaging(List<RepackagingDTO> repackagingList) {
        List<RepackagingDTO> updatedRepackaging = new ArrayList<>();
        for (RepackagingDTO repackagingDTO : repackagingList) {
            try {
                updatedRepackaging.add(updateRepackaging(repackagingDTO));
            } catch (EntityNotFoundException e) {
                throw new RuntimeException(e);
            }
        }
        return updatedRepackaging;
    }

    /**
     * getAllRepackaging - Retrieves all repackaging records.
     * <p>
     * Logic:
     * This method retrieves all repackaging records that are not deleted.
     *
     * @return A list of repackaging records as RepackagingDTOs
     */
    public List<RepackagingDTO> getAllRepackaging() {
        List<Repackaging> repackagingList = repackagingRepo.findAllByDeletedFalse();
        return repackagingList.stream().map(this::mapToDTO).toList();
    }

    /**
     * getRepackagingById - Retrieves a repackaging record by its ID.
     * <p>
     * Logic:
     * This method fetches a repackaging record by its ID and ensures it is not marked as deleted.
     *
     * @param id The ID of the repackaging record to be retrieved
     * @return The repackaging record as a RepackagingDTO
     * @throws EntityNotFoundException If the repackaging record is not found
     */
    public RepackagingDTO getRepackagingById(Long id) throws EntityNotFoundException {
        Repackaging repackaging = repackagingRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("RepackagingService.Global.EntityNotFoundException.message", null)));
        return mapToDTO(repackaging);
    }

    /**
     * getRepackagingByOutsourceProductId - Retrieves repackaging records by outsource product ID.
     * <p>
     * Logic:
     * This method fetches all repackaging records for a specific outsource product.
     *
     * @param productId The ID of the outsource product
     * @return A list of repackaging records as RepackagingDTOs
     */
    public List<RepackagingDTO> getRepackagingByOutsourceProductId(Long productId) {
        List<Repackaging> repackagingList = repackagingRepo.findAllByOutsourceMainProductIdAndDeletedFalse(productId);
        return repackagingList.stream().map(this::mapToDTO).toList();
    }

    /**
     * getRepackagingByDateRange - Retrieves repackaging records within a date range.
     * <p>
     * Logic:
     * This method fetches all repackaging records created within the specified date range.
     *
     * @param startDate The start date of the range
     * @param endDate   The end date of the range
     * @return A list of repackaging records as RepackagingDTOs
     */
    public List<RepackagingDTO> getRepackagingByDateRange(LocalDateTime startDate, LocalDateTime endDate) {
        List<Repackaging> repackagingList = repackagingRepo.findAllByDateRangeAndDeletedFalse(startDate, endDate);
        return repackagingList.stream().map(this::mapToDTO).toList();
    }

    /**
     * deleteRepackaging - Deletes a repackaging record by marking it as deleted.
     * <p>
     * Logic:
     * This method retrieves a repackaging record by its ID and marks it as deleted (soft delete).
     *
     * @param id The ID of the repackaging record to be deleted
     * @return The deleted repackaging record as a RepackagingDTO
     * @throws EntityNotFoundException If the repackaging record is not found
     */
    @Transactional
    public RepackagingDTO deleteRepackaging(Long id) throws EntityNotFoundException {
        Repackaging repackaging = repackagingRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("RepackagingService.Global.EntityNotFoundException.message", null)));

        BigDecimal existingMainProductQuantity = resolveMainProductQuantity(repackaging);
        BigDecimal existingRepackagedQuantity = resolveRepackagedQuantity(repackaging);
        BigDecimal existingInventoryAdjustment = Objects.requireNonNullElse(repackaging.getInventoryAdjustment(), BigDecimal.ZERO);
        LocalDateTime eventTime = Objects.requireNonNullElse(repackaging.getCreatedAt(), LocalDateTime.now());
        stockUpdate(repackaging.getToProductBagMapping(), existingRepackagedQuantity.negate(), eventTime);
        stockReduce(repackaging.getFromProductBagMapping(), existingMainProductQuantity.negate(), eventTime);
        outsourceProductStockService.updateRepackagingConsumption(
                repackaging.getOutsourceMainProduct() != null ? repackaging.getOutsourceMainProduct().getId() : null,
                repackaging.getFromProductBagMapping() != null ? repackaging.getFromProductBagMapping().getId() : null,
                existingMainProductQuantity.negate(),
                existingInventoryAdjustment.negate(),
                eventTime
        );

        repackaging.setDeleted(true);
        repackaging = repackagingRepo.save(repackaging);
        return mapToDTO(repackaging);
    }

    /**
     * stockUpdate - Updates the stock statement for a product.
     * Logic: Adds the production quantity to the stock statement for the shift.
     *
     * @param productBagMapping The product bag mapping entity.
     * @param amount            The production quantity.
     * @param localDateTime     The date and time of the production.
     */
    private void stockUpdate(ProductBagMapping productBagMapping, BigDecimal amount, LocalDateTime localDateTime) {
        if (productBagMapping == null || amount == null || BigDecimal.ZERO.compareTo(amount) == 0) {
            return;
        }
        StockStatement stockStatement = stockStatementRepo.findByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalse(
                productBagMapping.getId(), localDateTime.toLocalDate().atStartOfDay(), localDateTime.withHour(23).withMinute(59).withSecond(59)
        ).orElseGet(() -> {
            StockStatement stockStatements = stockStatementRepo.findLatestByProductBagMappingIdAndDeletedFalse(productBagMapping.getId()).orElse(
                    StockStatement.builder().opening(BigDecimal.ZERO).build()
            );
            BigDecimal openingStock = Objects.requireNonNullElse(stockStatements.getOpening(), BigDecimal.ZERO)
                    .add(Objects.requireNonNullElse(stockStatements.getProduction(), BigDecimal.ZERO))
                    .add(Objects.requireNonNullElse(stockStatements.getRepackagingIn(), BigDecimal.ZERO))
                    .subtract(Objects.requireNonNullElse(stockStatements.getDispatch(), BigDecimal.ZERO))
                    .add(Objects.requireNonNullElse(stockStatements.getAdjustment(), BigDecimal.ZERO));

            return StockStatement.builder()
                    .opening(openingStock)
                    .productBagMappingId(productBagMapping.getId())
                    .repackagingIn(BigDecimal.ZERO)
                    .build();
        });
        stockStatement.setRepackagingIn(stockStatement.getRepackagingIn().add(amount));
        stockStatementRepo.save(stockStatement);
    }


    /**
     * stockReduce - Reduces the stock statement for a source ProductBagMapping used in repackaging.
     * Logic: Increases the dispatch field (which reduces closing stock) for the fromProductBagMapping
     * on the given date. Pass a negated amount to reverse a previous reduction.
     *
     * @param fromProductBagMapping The source product bag mapping entity.
     * @param amount                The quantity to deduct (positive = reduce stock, negative = restore stock).
     * @param localDateTime         The date and time of the repackaging event.
     */
    private void stockReduce(ProductBagMapping fromProductBagMapping, BigDecimal amount, LocalDateTime localDateTime) {
        if (fromProductBagMapping == null || amount == null || BigDecimal.ZERO.compareTo(amount) == 0) {
            return;
        }
        StockStatement stockStatement = stockStatementRepo.findByProductBagMappingIdAndCreatedAtBetweenAndDeletedFalse(
                fromProductBagMapping.getId(), localDateTime.toLocalDate().atStartOfDay(), localDateTime.withHour(23).withMinute(59).withSecond(59)
        ).orElseGet(() -> {
            StockStatement latest = stockStatementRepo.findLatestByProductBagMappingIdAndDeletedFalse(fromProductBagMapping.getId()).orElse(
                    StockStatement.builder().opening(BigDecimal.ZERO).build()
            );
            BigDecimal openingStock = Objects.requireNonNullElse(latest.getOpening(), BigDecimal.ZERO)
                    .add(Objects.requireNonNullElse(latest.getProduction(), BigDecimal.ZERO))
                    .add(Objects.requireNonNullElse(latest.getRepackagingIn(), BigDecimal.ZERO))
                    .subtract(Objects.requireNonNullElse(latest.getDispatch(), BigDecimal.ZERO))
                    .add(Objects.requireNonNullElse(latest.getAdjustment(), BigDecimal.ZERO));
            return StockStatement.builder()
                    .opening(openingStock)
                    .productBagMappingId(fromProductBagMapping.getId())
                    .dispatch(BigDecimal.ZERO)
                    .build();
        });
        BigDecimal currentDispatch = Objects.requireNonNullElse(stockStatement.getDispatch(), BigDecimal.ZERO);
        stockStatement.setDispatch(currentDispatch.add(amount));
        stockStatementRepo.save(stockStatement);
    }

    private SourceReferences resolveSourceReferences(RepackagingDTO request) throws EntityNotFoundException {
        OutsourceMainProduct outsourceMainProduct = null;
        ProductBagMapping fromProductBagMapping = null;

        if (request.getOutsourceMainProduct() != null && request.getOutsourceMainProduct().getId() != null) {
            outsourceMainProduct = outsourceMainProductRepo
                    .findByIdAndDeletedFalse(request.getOutsourceMainProduct().getId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            massagesUtil.languageProcess("RepackagingService.OutsourceProduct.EntityNotFoundException.message", null)));
        }

        if (request.getFromProductBagMapping() != null && request.getFromProductBagMapping().getId() != null) {
            fromProductBagMapping = productBagMappingRepo
                    .findByIdAndDeletedFalse(request.getFromProductBagMapping().getId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            massagesUtil.languageProcess("RepackagingService.ToProduct.EntityNotFoundException.message", null)));
        }

        if (outsourceMainProduct == null && fromProductBagMapping == null) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }

        return new SourceReferences(outsourceMainProduct, fromProductBagMapping);
    }

    private BigDecimal resolveMainProductQuantity(RepackagingDTO request) {
        if (request.getMainProductQuantity() != null) {
            return request.getMainProductQuantity();
        }
        if (request.getQuantity() != null) {
            return request.getQuantity();
        }
        return Objects.requireNonNullElse(request.getRepackagedQuantity(), BigDecimal.ZERO);
    }

    private BigDecimal resolveRepackagedQuantity(RepackagingDTO request, BigDecimal fallback) {
        if (request.getRepackagedQuantity() != null) {
            return request.getRepackagedQuantity();
        }
        if (request.getQuantity() != null) {
            return request.getQuantity();
        }
        return Objects.requireNonNullElse(fallback, BigDecimal.ZERO);
    }

    private BigDecimal resolveInventoryAdjustment(RepackagingDTO request) {
        return Objects.requireNonNullElse(request.getInventoryAdjustment(), BigDecimal.ZERO);
    }

    private BigDecimal resolveMainProductQuantity(Repackaging repackaging) {
        if (repackaging.getMainProductQuantity() != null) {
            return repackaging.getMainProductQuantity();
        }
        if (repackaging.getQuantity() != null) {
            return repackaging.getQuantity();
        }
        return Objects.requireNonNullElse(repackaging.getRepackagedQuantity(), BigDecimal.ZERO);
    }

    private BigDecimal resolveRepackagedQuantity(Repackaging repackaging) {
        if (repackaging.getRepackagedQuantity() != null) {
            return repackaging.getRepackagedQuantity();
        }
        return Objects.requireNonNullElse(repackaging.getQuantity(), BigDecimal.ZERO);
    }

    private record SourceReferences(OutsourceMainProduct outsourceMainProduct, ProductBagMapping fromProductBagMapping) {
    }
}
