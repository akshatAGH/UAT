/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.upheadmanagment.millmitra.dto.request_response.inventory.RepackagingSourceStockStatementDTO;
import com.upheadmanagment.millmitra.entity.inventory.RepackagingSourceStockStatement;
import com.upheadmanagment.millmitra.entity.settings.OutsourceMainProduct;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.inventory.RepackagingSourceStockStatementRepo;
import com.upheadmanagment.millmitra.repository.setting.OutsourceMainProductRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * OutsourceProductStockService
 *
 * <p>Manages the stock ledger for outsourced products (e.g. dalia, pasta, poha) that are
 * purchased externally and consumed during the repackaging process inside the factory.
 *
 * <p><b>Stock formula:</b>
 * <pre>closing = opening + purchase - repackagingIn + adjustment</pre>
 * <ul>
 *   <li>{@code opening}      – carried forward from the previous day's closing balance.</li>
 *   <li>{@code purchase}     – quantity received via inward purchase (increases stock).</li>
 *   <li>{@code repackagingIn}– quantity consumed as a repackaging source (reduces stock).</li>
 *   <li>{@code adjustment}   – manual inventory correction (positive or negative).</li>
 *   <li>{@code closing}      – auto-calculated by {@link com.upheadmanagment.millmitra.entity.inventory.RepackagingSourceStockStatement#calculateClosing()}.</li>
 * </ul>
 *
 * <p><b>Day-boundary behaviour:</b> Each calendar day gets its own
 * {@link com.upheadmanagment.millmitra.entity.inventory.RepackagingSourceStockStatement} row.
 * {@link #getOrCreateStockStatement(Long, LocalDateTime)} will create a new row carrying forward
 * the latest available closing balance when no row exists for the requested date.
 *
 * @author SUNIT MAL
 * @since 13-01-26
 */
@Service
@RequiredArgsConstructor
public class OutsourceProductStockService extends BaseService {

    private final RepackagingSourceStockStatementRepo repackagingSourceStockStatementRepo;
    private final OutsourceMainProductRepo outsourceMainProductRepo;
    private final MassagesUtil massagesUtil;

    /**
     * updatePurchaseInward – Records an inward purchase of an outsourced product.
     *
     * <p>Increments the {@code purchase} field of today's (or {@code dateTime}'s) stock statement,
     * which in turn increases the closing balance.
     *
     * <p><b>Early-exit conditions (returns {@code null}):</b>
     * <ul>
     *   <li>{@code outsourceMainProductId} is {@code null}.</li>
     *   <li>{@code quantity} is {@code null} or zero.</li>
     * </ul>
     *
     * @param outsourceMainProductId the ID of the {@link com.upheadmanagment.millmitra.entity.settings.OutsourceMainProduct}
     * @param quantity               the inward quantity (must be &gt; 0)
     * @param dateTime               the event date/time; defaults to {@code LocalDateTime.now()} when {@code null}
     * @return the updated stock statement as a {@link RepackagingSourceStockStatementDTO}, or {@code null} on early-exit
     * @throws EntityNotFoundException if the outsource product does not exist or is soft-deleted
     */
    @Transactional
    public RepackagingSourceStockStatementDTO updatePurchaseInward(Long outsourceMainProductId,
                                                                    BigDecimal quantity,
                                                                    LocalDateTime dateTime) throws EntityNotFoundException {
        if (outsourceMainProductId == null || quantity == null || BigDecimal.ZERO.compareTo(quantity) == 0) {
            return null;
        }
        validateOutsourceProduct(outsourceMainProductId);
        LocalDateTime eventTime = Objects.requireNonNullElse(dateTime, LocalDateTime.now());
        RepackagingSourceStockStatement stock = getOrCreateStockStatement(outsourceMainProductId, eventTime);
        BigDecimal current = Objects.requireNonNullElse(stock.getPurchase(), BigDecimal.ZERO);
        stock.setPurchase(current.add(quantity));
        return mapSourceStockToDTO(repackagingSourceStockStatementRepo.save(stock));
    }

    /**
     * updateRepackagingConsumption – Records the quantity of an outsourced product consumed during repackaging.
     *
     * <p>Increments the {@code repackagingIn} field (reducing closing stock) and optionally applies
     * an inventory adjustment on the same stock statement row.
     *
     * <p><b>Stock formula impact:</b>
     * <pre>closing = opening + purchase - repackagingIn - adjustment</pre>
     * Passing a <em>negated</em> quantity reverses a previous consumption (used during update/delete flows).
     *
     * <p><b>Early-exit conditions (returns {@code null}):</b>
     * <ul>
     *   <li>{@code outsourceMainProductId} is {@code null}.</li>
     *   <li>Both {@code usedQuantity} and {@code inventoryAdjustment} are zero/null.</li>
     * </ul>
     *
     * @param outsourceMainProductId the ID of the outsource product whose stock is being consumed
     * @param usedQuantity           the quantity consumed in repackaging (positive = consume, negative = reverse)
     * @param inventoryAdjustment    optional manual adjustment applied to the same row (may be {@code null} or zero)
     * @param dateTime               the event date/time; defaults to {@code LocalDateTime.now()} when {@code null}
     * @return the updated stock statement as a {@link RepackagingSourceStockStatementDTO}, or {@code null} on early-exit
     */
    @Transactional
    public RepackagingSourceStockStatementDTO updateRepackagingConsumption(Long outsourceMainProductId,
                                                                            BigDecimal usedQuantity,
                                                                            BigDecimal inventoryAdjustment,
                                                                            LocalDateTime dateTime) {
        boolean hasUsed = usedQuantity != null && BigDecimal.ZERO.compareTo(usedQuantity) != 0;
        boolean hasAdjustment = inventoryAdjustment != null && BigDecimal.ZERO.compareTo(inventoryAdjustment) != 0;
        if (outsourceMainProductId == null || (!hasUsed && !hasAdjustment)) {
            return null;
        }
        LocalDateTime eventTime = Objects.requireNonNullElse(dateTime, LocalDateTime.now());
        RepackagingSourceStockStatement stock = getOrCreateStockStatement(outsourceMainProductId, eventTime);
        if (hasUsed) {
            BigDecimal current = Objects.requireNonNullElse(stock.getRepackagingIn(), BigDecimal.ZERO);
            stock.setRepackagingIn(current.add(usedQuantity));
        }
        if (hasAdjustment) {
            BigDecimal currentAdjustment = Objects.requireNonNullElse(stock.getAdjustment(), BigDecimal.ZERO);
            stock.setAdjustment(currentAdjustment.add(inventoryAdjustment));
        }
        return mapSourceStockToDTO(repackagingSourceStockStatementRepo.save(stock));
    }

    /**
     * updateRepackagingConsumption – Convenience overload without an inventory adjustment.
     *
     * <p>Delegates to {@link #updateRepackagingConsumption(Long, BigDecimal, BigDecimal, LocalDateTime)}
     * with {@code inventoryAdjustment = BigDecimal.ZERO}.
     *
     * @param outsourceMainProductId the ID of the outsource product
     * @param usedQuantity           the quantity consumed in repackaging
     * @param dateTime               the event date/time
     * @return the updated stock statement as a {@link RepackagingSourceStockStatementDTO}, or {@code null} on early-exit
     */
    @Transactional
    public RepackagingSourceStockStatementDTO updateRepackagingConsumption(Long outsourceMainProductId,
                                                                            BigDecimal usedQuantity,
                                                                            LocalDateTime dateTime) {
        return updateRepackagingConsumption(outsourceMainProductId, usedQuantity, BigDecimal.ZERO, dateTime);
    }

    /**
     * getCurrentStock – Returns the current (today's) stock snapshot for a single outsource product.
     *
     * <p>Calls {@link #getOrCreateStockStatement(Long, LocalDateTime)} with {@code LocalDateTime.now()}.
     * If no row exists for today a new one is created carrying forward the latest closing balance.
     *
     * @param outsourceMainProductId the ID of the outsource product
     * @return the current stock statement as a {@link RepackagingSourceStockStatementDTO}
     * @throws EntityNotFoundException if the outsource product does not exist or is soft-deleted
     */
    public RepackagingSourceStockStatementDTO getCurrentStock(Long outsourceMainProductId) throws EntityNotFoundException {
        validateOutsourceProduct(outsourceMainProductId);
        RepackagingSourceStockStatement stock = getOrCreateStockStatement(outsourceMainProductId, LocalDateTime.now());
        return mapSourceStockToDTO(stock);
    }

    /**
     * getAllCurrentStocks – Returns today's stock snapshot for every active outsource product.
     *
     * <p>Iterates over all non-deleted {@link com.upheadmanagment.millmitra.entity.settings.OutsourceMainProduct}
     * records and calls {@link #getOrCreateStockStatement(Long, LocalDateTime)} for each one.
     *
     * @return list of current stock statements (one per outsource product); never {@code null}
     */
    public List<RepackagingSourceStockStatementDTO> getAllCurrentStocks() {
        List<RepackagingSourceStockStatementDTO> response = new ArrayList<>();
        for (OutsourceMainProduct product : outsourceMainProductRepo.findAllByDeletedFalse()) {
            RepackagingSourceStockStatement stock = getOrCreateStockStatement(product.getId(), LocalDateTime.now());
            response.add(mapSourceStockToDTO(stock));
        }
        return response;
    }

    /**
     * getStockByProduct – Returns the full historical stock ledger for an outsource product.
     *
     * <p>Fetches all non-deleted {@link com.upheadmanagment.millmitra.entity.inventory.RepackagingSourceStockStatement}
     * rows for the given product, ordered newest-first.
     *
     * @param outsourceMainProductId the ID of the outsource product
     * @return list of stock statements in descending creation order; never {@code null}
     * @throws EntityNotFoundException if the outsource product does not exist or is soft-deleted
     */
    public List<RepackagingSourceStockStatementDTO> getStockByProduct(Long outsourceMainProductId) throws EntityNotFoundException {
        validateOutsourceProduct(outsourceMainProductId);
        return repackagingSourceStockStatementRepo.findAllByOutsourceMainProductIdAndDeletedFalseOrderByCreatedAtDesc(outsourceMainProductId)
                .stream()
                .map(this::mapSourceStockToDTO)
                .toList();
    }

    /**
     * getOrCreateStockStatement – Finds or lazily creates the stock statement row for the given date.
     *
     * <p><b>Algorithm:</b>
     * <ol>
     *   <li>Query for an existing row whose {@code createdAt} falls within the calendar day of {@code dateTime}.</li>
     *   <li>If found, return it.</li>
     *   <li>Otherwise retrieve the latest available closing balance via {@link #getPreviousClosing(Long)}
     *       and persist a new row with that value as {@code opening} and all movement fields zeroed.</li>
     * </ol>
     *
     * @param outsourceMainProductId the ID of the outsource product
     * @param dateTime               the target date; defaults to {@code LocalDateTime.now()} when {@code null}
     * @return the existing or newly created {@link com.upheadmanagment.millmitra.entity.inventory.RepackagingSourceStockStatement}
     */
    @Transactional
    public RepackagingSourceStockStatement getOrCreateStockStatement(Long outsourceMainProductId,
                                                                      LocalDateTime dateTime) {
        LocalDate stockDate = Objects.requireNonNullElse(dateTime, LocalDateTime.now()).toLocalDate();
        LocalDateTime startOfDay = stockDate.atStartOfDay();
        LocalDateTime endOfDay = stockDate.atTime(LocalTime.MAX);

        Optional<RepackagingSourceStockStatement> existing =
                repackagingSourceStockStatementRepo.findFirstByOutsourceMainProductIdAndCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDesc(
                        outsourceMainProductId, startOfDay, endOfDay);

        if (existing.isPresent()) {
            return existing.get();
        }

        BigDecimal openingStock = getPreviousClosing(outsourceMainProductId);
        RepackagingSourceStockStatement newStock = RepackagingSourceStockStatement.builder()
                .outsourceMainProductId(outsourceMainProductId)
                .opening(openingStock)
                .purchase(BigDecimal.ZERO)
                .repackagingIn(BigDecimal.ZERO)
                .adjustment(BigDecimal.ZERO)
                .closing(openingStock)
                .build();
        return repackagingSourceStockStatementRepo.save(newStock);
    }

    /**
     * getPreviousClosing – Resolves the carry-forward opening balance for a new stock row.
     *
     * <p>Looks up the most recent non-deleted stock statement and returns its {@code closing} value.
     * If no previous row exists, returns {@code BigDecimal.ZERO}.
     * If the latest row's {@code closing} is {@code null} the balance is computed inline:
     * {@code opening + purchase - repackagingIn + adjustment}.
     *
     * @param outsourceMainProductId the ID of the outsource product
     * @return the carry-forward opening balance; never {@code null}
     */
    private BigDecimal getPreviousClosing(Long outsourceMainProductId) {
        Optional<RepackagingSourceStockStatement> latest =
                repackagingSourceStockStatementRepo.findFirstByOutsourceMainProductIdAndDeletedFalseOrderByCreatedAtDesc(outsourceMainProductId);

        if (latest.isEmpty()) {
            return BigDecimal.ZERO;
        }

        RepackagingSourceStockStatement stock = latest.get();
        if (stock.getClosing() != null) {
            return stock.getClosing();
        }

        return Objects.requireNonNullElse(stock.getOpening(), BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(stock.getPurchase(), BigDecimal.ZERO))
                .subtract(Objects.requireNonNullElse(stock.getRepackagingIn(), BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(stock.getAdjustment(), BigDecimal.ZERO));
    }

    /**
     * validateOutsourceProduct – Guards against invalid or missing outsource product references.
     *
     * @param outsourceMainProductId the ID to validate
     * @throws EntityNotFoundException if {@code outsourceMainProductId} is {@code null}
     *                                  or the product is not found / soft-deleted
     */
    private void validateOutsourceProduct(Long outsourceMainProductId) throws EntityNotFoundException {
        if (outsourceMainProductId == null) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }
        if (outsourceMainProductRepo.findByIdAndDeletedFalse(outsourceMainProductId).isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("RepackagingService.OutsourceProduct.EntityNotFoundException.message", null));
        }
    }

    /**
     * mapSourceStockToDTO – Converts a {@link com.upheadmanagment.millmitra.entity.inventory.RepackagingSourceStockStatement}
     * entity into a {@link RepackagingSourceStockStatementDTO}.
     *
     * <p>In addition to ModelMapper field mapping, this method:
     * <ul>
     *   <li>Populates the {@code READ_ONLY} alias fields ({@code openingQuantity}, {@code purchaseQuantity},
     *       {@code inventoryAdjustmentQuantity}, {@code closeQuantity}).</li>
     *   <li>Eagerly resolves {@code outsourceMainProduct} details and derives {@code productName} / {@code productSKU}.</li>
     * </ul>
     *
     * @param entity the entity to convert
     * @return populated DTO; never {@code null}
     */
    private RepackagingSourceStockStatementDTO mapSourceStockToDTO(RepackagingSourceStockStatement entity) {
        RepackagingSourceStockStatementDTO dto = modelMapper.map(entity, RepackagingSourceStockStatementDTO.class);
        dto.setOpeningQuantity(entity.getOpening());
        dto.setPurchaseQuantity(entity.getPurchase());
        dto.setInventoryAdjustmentQuantity(entity.getAdjustment());
        dto.setCloseQuantity(entity.getClosing());
        if (entity.getOutsourceMainProductId() != null) {
            outsourceMainProductRepo.findByIdAndDeletedFalse(entity.getOutsourceMainProductId())
                    .ifPresent(product -> {
                        dto.setOutsourceMainProduct(mapToDTO(product));
                        if (product.getProduct() != null) {
                            dto.setProductName(product.getProduct().getProductName());
                            dto.setProductSKU(product.getProduct().getProductName() + " " + product.getBagWeight() + " KG");
                        }
                    });
        }
        return dto;
    }
}
