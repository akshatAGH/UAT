/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventorySupplierDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.PurchaseOrderDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.PurchaseOrderInventoryReportDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.PurchaseOrderItemDTO;
import com.upheadmanagment.millmitra.dto.request_response.tally.InventoryTallyProduct;
import com.upheadmanagment.millmitra.dto.request_response.tally.TallyInventoryPurchaseRequest;
import com.upheadmanagment.millmitra.entity.inventory.*;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.inventory.InventoryRepo;
import com.upheadmanagment.millmitra.repository.inventory.InventoryRequestRepo;
import com.upheadmanagment.millmitra.repository.inventory.InventorySupplierRepo;
import com.upheadmanagment.millmitra.repository.inventory.PurchaseOrderItemRepo;
import com.upheadmanagment.millmitra.repository.inventory.PurchaseOrderRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PurchaseOrderService extends BaseService {

    @Autowired
    private PurchaseOrderRepo purchaseOrderRepo;

    @Autowired
    private PurchaseOrderItemRepo purchaseOrderItemRepo;

    @Autowired
    private InventorySupplierRepo inventorySupplierRepo;

    @Autowired
    private InventoryRepo inventoryRepo;

    @Autowired
    private InventoryRequestRepo inventoryRequestRepo;

    @Autowired
    private ModelMapper modelMapper;

    // ────────────────────────────────────────────────────────────────────────
    // Create
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Creates a new Purchase Order.
     * Billing totals (totalAmount, sgst, cgst, totalWithGst) are computed
     * server-side from the line items and GST percentages.
     *
     * @param dto purchase order data
     * @return saved PurchaseOrderDTO
     * @throws AppException            if invoice number already exists
     * @throws EntityNotFoundException if supplier or inventory item not found
     */
    @jakarta.transaction.Transactional
    public PurchaseOrderDTO createPurchaseOrder(PurchaseOrderDTO dto)
            throws AppException, EntityNotFoundException {

        log.info("Creating purchase order with invoice: {}", dto.getInvoiceNumber());

        if (purchaseOrderRepo.existsByInvoiceNumberAndDeletedFalse(dto.getInvoiceNumber())) {
            throw new AppException("Purchase order with invoice number '"
                    + dto.getInvoiceNumber() + "' already exists.");
        }

        InventorySupplier supplier = inventorySupplierRepo
                .findByIdAndDeletedFalse(dto.getSupplierId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Supplier not found with id: " + dto.getSupplierId()));

        List<String> effectiveRequisitionIds = resolveAndValidateRequisitionIds(dto);

        PurchaseOrder order = PurchaseOrder.builder()
                .invoiceNumber(dto.getInvoiceNumber())
                .poNumber(dto.getPoNumber())
                .poDate(dto.getPoDate())
                .requisitionId(effectiveRequisitionIds.isEmpty() ? null : effectiveRequisitionIds.get(0))
                .supplier(supplier)
                .orderDate(dto.getOrderDate())
                .status(dto.getStatus() != null
                        ? dto.getStatus() : InventoryEnums.PurchaseOrderStatus.DRAFT)
                .sgstPercentage(nullSafe(dto.getSgstPercentage()))
                .cgstPercentage(nullSafe(dto.getCgstPercentage()))
                .igstPercentage(nullSafe(dto.getIgstPercentage()))
                .notes(dto.getNotes())
                .items(new ArrayList<>())
                .build();

        // Build line items and accumulate totalAmount
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (PurchaseOrderItemDTO itemDTO : dto.getItems()) {
            PurchaseOrderItem item = buildItem(itemDTO, order);
            order.getItems().add(item);
            totalAmount = totalAmount.add(item.getTotalPrice());
        }

        // Billing calculations
        order.setTotalAmount(totalAmount);
        applyGst(order);

        PurchaseOrder saved = purchaseOrderRepo.save(order);
        log.info("Purchase order created with id: {}", saved.getId());
        return toDTO(saved);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Read
    // ────────────────────────────────────────────────────────────────────────

    /**
     * @Transactional(readOnly = true) keeps the Hibernate session open during DTO mapping.
     * Without it, PurchaseOrder.supplier (LAZY) is a detached proxy when toDTO() runs →
     * LazyInitializationException on getAddress() / getName() etc.
     */
    @Transactional(readOnly = true)
    public Object getAllPurchaseOrders(int page, int size, String search,
                                       String date, String fromDate, String toDate, String status) {
        log.info("Fetching purchase orders — page: {}, size: {}, search: {}, date: {}, fromDate: {}, toDate: {}, status: {}",
                page, size, search, date, fromDate, toDate, status);

        String searchParam = StringUtils.hasText(search) ? search : null;
        LocalDate dateParam = StringUtils.hasText(date) ? LocalDate.parse(date) : null;
        LocalDate fromDateParam = StringUtils.hasText(fromDate) ? LocalDate.parse(fromDate) : null;
        LocalDate toDateParam = StringUtils.hasText(toDate) ? LocalDate.parse(toDate) : null;
        InventoryEnums.PurchaseOrderStatus statusParam = null;
        if (StringUtils.hasText(status)) {
            try {
                statusParam = InventoryEnums.PurchaseOrderStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                log.warn("Invalid status filter value: {}", status);
            }
        }

        if (size > 0) {
            Pageable pageable = PageRequest.of(page, size);
            Page<PurchaseOrder> pageResult = purchaseOrderRepo.filterAllByDeletedFalse(
                    searchParam, dateParam, fromDateParam, toDateParam, statusParam, pageable);

            List<PurchaseOrderDTO> content = pageResult.getContent().stream()
                    .map(this::toDTO).collect(Collectors.toList());

            return new ContainWithPageInformation(content,
                    new Pagination(pageResult.getNumber(),
                            pageResult.getTotalElements(),
                            pageResult.getTotalPages()));
        }

        List<PurchaseOrder> list = purchaseOrderRepo.filterAllByDeletedFalse(
                searchParam, dateParam, fromDateParam, toDateParam, statusParam);
        return list.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PurchaseOrderDTO getPurchaseOrderById(Long id) throws EntityNotFoundException {
        log.info("Fetching purchase order with id: {}", id);
        PurchaseOrder order = purchaseOrderRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Purchase order not found with id: " + id));
        return toDTO(order);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Update
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Updates an existing Purchase Order.
     * Replaces all line items if {@code items} is provided.
     * Recalculates billing totals.
     *
     * @param dto updated data (id required)
     * @return updated PurchaseOrderDTO
     */
    @jakarta.transaction.Transactional
    public PurchaseOrderDTO updatePurchaseOrder(PurchaseOrderDTO dto)
            throws EntityNotFoundException, AppException {

        log.info("Updating purchase order id: {}", dto.getId());

        List<String> effectiveRequisitionIds = resolveAndValidateRequisitionIds(dto);

        PurchaseOrder order = purchaseOrderRepo.findByIdAndDeletedFalse(dto.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Purchase order not found with id: " + dto.getId()));

        if (StringUtils.hasText(dto.getInvoiceNumber()) &&
                purchaseOrderRepo.existsByInvoiceNumberAndIdNotAndDeletedFalse(
                        dto.getInvoiceNumber(), dto.getId())) {
            throw new AppException("Invoice number '" + dto.getInvoiceNumber()
                    + "' is already used by another purchase order.");
        }

        PartialUpdateUtil.updateIfNotNull(dto.getInvoiceNumber(), order::setInvoiceNumber);
        PartialUpdateUtil.updateIfNotNull(dto.getPoNumber(), order::setPoNumber);
        PartialUpdateUtil.updateIfNotNull(dto.getPoDate(), order::setPoDate);
        PartialUpdateUtil.updateIfNotNull(
                effectiveRequisitionIds.isEmpty() ? null : effectiveRequisitionIds.get(0),
                order::setRequisitionId
        );
        PartialUpdateUtil.updateIfNotNull(dto.getOrderDate(), order::setOrderDate);
        PartialUpdateUtil.updateIfNotNull(dto.getStatus(), order::setStatus);
        PartialUpdateUtil.updateIfNotNull(dto.getNotes(), order::setNotes);
        PartialUpdateUtil.updateIfNotNull(dto.getTallyVoucherNumber(), order::setTallyVoucherNumber);
        PartialUpdateUtil.updateIfNotNull(dto.getSgstPercentage(), order::setSgstPercentage);
        PartialUpdateUtil.updateIfNotNull(dto.getCgstPercentage(), order::setCgstPercentage);
        PartialUpdateUtil.updateIfNotNull(dto.getIgstPercentage(), order::setIgstPercentage);

        if (dto.getSupplierId() != null) {
            InventorySupplier supplier = inventorySupplierRepo
                    .findByIdAndDeletedFalse(dto.getSupplierId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "Supplier not found with id: " + dto.getSupplierId()));
            order.setSupplier(supplier);
        }

        // Replace items if provided
        if (!CollectionUtils.isEmpty(dto.getItems())) {
            order.getItems().clear();
            BigDecimal totalAmount = BigDecimal.ZERO;
            for (PurchaseOrderItemDTO itemDTO : dto.getItems()) {
                PurchaseOrderItem item = buildItem(itemDTO, order);
                order.getItems().add(item);
                totalAmount = totalAmount.add(item.getTotalPrice());
            }
            order.setTotalAmount(totalAmount);
            applyGst(order);
        }

        PurchaseOrder saved = purchaseOrderRepo.save(order);
        log.info("Purchase order updated with id: {}", saved.getId());
        return toDTO(saved);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Delete (soft)
    // ────────────────────────────────────────────────────────────────────────

    @jakarta.transaction.Transactional
    public void deletePurchaseOrder(Long id) throws EntityNotFoundException {
        log.info("Soft-deleting purchase order with id: {}", id);
        PurchaseOrder order = purchaseOrderRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Purchase order not found with id: " + id));
        order.setDeleted(true);
        order.getItems().forEach(i -> i.setDeleted(true));
        purchaseOrderRepo.save(order);
        log.info("Purchase order soft-deleted with id: {}", id);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Report
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Returns one entry per distinct inventory item showing the details from the
     * <b>most recent</b> Purchase Order line for that item within the optional date range.
     * Supports keyword search (inventory name / supplier name) and pagination.
     *
     * <p>Fields returned per row: inventoryId, inventoryName, stockKeepingUnit,
     * lastPricePerUnit, quantity, quantityUnit, totalPrice, orderDate, supplier.</p>
     *
     * @param page      0-based page number (0 = first page); ignored when {@code size} = 0
     * @param size      page size; 0 = return all results without pagination
     * @param search    optional keyword (inventory name or supplier name)
     * @param fromDate  optional range start (yyyy-MM-dd)
     * @param toDate    optional range end (yyyy-MM-dd)
     * @return list or paginated wrapper of {@link PurchaseOrderInventoryReportDTO}
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/purchase-orders/report/stock}
     */
    @Transactional(readOnly = true)
    public Object getPurchaseOrderInventoryReport(int page, int size,
                                                   String search,
                                                   String fromDate, String toDate) {
        log.info("Fetching PO inventory report — page:{} size:{} search:{} from:{} to:{}",
                page, size, search, fromDate, toDate);

        LocalDate from   = StringUtils.hasText(fromDate) ? LocalDate.parse(fromDate) : null;
        LocalDate to     = StringUtils.hasText(toDate)   ? LocalDate.parse(toDate)   : null;
        String    keyword = StringUtils.hasText(search)  ? search                    : null;

        List<PurchaseOrderInventoryReportDTO> mapped = mapInventoryReportRows(
                fetchLatestItemsForReport(from, to, keyword));

        if (size > 0) {
            long total       = mapped.size();
            int  totalPages  = (int) Math.ceil((double) total / size);
            int  fromIndex   = Math.min(page * size, (int) total);
            int  toIndex     = Math.min(fromIndex + size, (int) total);
            List<PurchaseOrderInventoryReportDTO> pageContent = mapped.subList(fromIndex, toIndex);

            return new ContainWithPageInformation(pageContent,
                    new Pagination(page, total, totalPages));
        }

        return mapped;
    }

    /**
     * Builds a Tally-ready preview list using the same per-inventory latest-purchase
     * selection as {@link #getPurchaseOrderInventoryReport(int, int, String, String, String)}.
     *
     * @param fromDate optional range start (yyyy-MM-dd)
     * @param toDate   optional range end (yyyy-MM-dd)
     * @return list of {@link TallyInventoryPurchaseRequest} for Tally upload preview
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/purchase-orders/report/preview}
     */
    @Transactional(readOnly = true)
    public List<TallyInventoryPurchaseRequest> getPurchaseOrderInventoryTallyPreview(String fromDate, String toDate) {
        log.info("Fetching PO inventory tally preview — from:{} to:{}", fromDate, toDate);

        LocalDate from = StringUtils.hasText(fromDate) ? LocalDate.parse(fromDate) : null;
        LocalDate to   = StringUtils.hasText(toDate)   ? LocalDate.parse(toDate)   : null;

        return fetchLatestItemsForReport(from, to, null).stream()
                .map(this::mapToTallyInventoryPurchaseRequest)
                .collect(Collectors.toList());
    }

    private List<PurchaseOrderItem> fetchLatestItemsForReport(LocalDate from, LocalDate to, String keyword) {
        return purchaseOrderItemRepo.findLatestItemPerInventoryFiltered(from, to, keyword);
    }

    private List<PurchaseOrderInventoryReportDTO> mapInventoryReportRows(List<PurchaseOrderItem> latestItems) {
        return latestItems.stream()
                .map(item -> {
                    PurchaseOrderInventoryReportDTO dto = new PurchaseOrderInventoryReportDTO();

                    if (item.getInventory() != null) {
                        dto.setInventoryId(item.getInventory().getId());
                        dto.setInventoryName(item.getInventory().getName());
                        dto.setStockKeepingUnit(item.getInventory().getStockKeepingUnit());
                        dto.setTallyItemName(item.getInventory().getTallyItemName());
                        dto.setTallyPurchaseAccountName(item.getInventory().getTallyPurchaseAccountName());
                    }

                    dto.setLastPricePerUnit(item.getPricePerUnit());
                    dto.setQuantity(item.getQuantity());
                    dto.setQuantityUnit(item.getQuantityUnit());
                    dto.setTotalPrice(item.getTotalPrice());

                    if (item.getPurchaseOrder() != null) {
                        dto.setOrderDate(item.getPurchaseOrder().getOrderDate());

                        if (item.getPurchaseOrder().getSupplier() != null) {
                            dto.setSupplier(modelMapper.map(
                                    item.getPurchaseOrder().getSupplier(),
                                    InventorySupplierDTO.class));
                        }
                    }

                    return dto;
                })
                .collect(Collectors.toList());
    }

    private TallyInventoryPurchaseRequest mapToTallyInventoryPurchaseRequest(PurchaseOrderItem item) {
        PurchaseOrder order = item.getPurchaseOrder();
        Inventory inventory = item.getInventory();
        InventorySupplier supplier = order != null ? order.getSupplier() : null;

        String productName = null;
        String productPurchaseAccount = null;
        String hsnCode = null;
        Long inventoryId = null;

        if (inventory != null) {
            inventoryId = inventory.getId();
            productName = StringUtils.hasText(inventory.getTallyItemName())
                    ? inventory.getTallyItemName()
                    : inventory.getName();
            productPurchaseAccount = inventory.getTallyPurchaseAccountName();
            hsnCode = inventory.getHsnCode();
        }

        InventoryTallyProduct product = InventoryTallyProduct.builder()
                .productName(productName)
                .productPrice(item.getPricePerUnit())
                .productQuantity(item.getQuantity())
                .productPurchaseAccount(productPurchaseAccount)
                .hsnCode(hsnCode)
                .build();

        String defaultReference = order != null ? order.getInvoiceNumber() : null;
        String tallyVoucherNumber = order != null ? order.getTallyVoucherNumber() : null;

        return TallyInventoryPurchaseRequest.builder()
                .date(order != null ? order.getOrderDate() : null)
                .tallyVoucherNumber(tallyVoucherNumber)
                .reference(StringUtils.hasText(tallyVoucherNumber) ? tallyVoucherNumber : defaultReference)
                .partyName(supplier != null ? supplier.getName() : null)
                .partyState(supplier != null ? supplier.getState() : null)
                .partyGstin(supplier != null ? supplier.getGstNo() : null)
                .addressLine1(supplier != null ? supplier.getAddress() : null)
                .igstRate(order != null ? order.getIgstPercentage() : null)
                .sgstRate(order != null ? order.getSgstPercentage() : null)
                .cgstRate(order != null ? order.getCgstPercentage() : null)
                .products(List.of(product))
                .purchaseOrderId(order != null ? order.getId() : null)
                .purchaseOrderItemId(item.getId())
                .inventoryId(inventoryId)
                .build();
    }

    // ────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ────────────────────────────────────────────────────────────────────────

    private PurchaseOrderItem buildItem(PurchaseOrderItemDTO itemDTO, PurchaseOrder order)
            throws EntityNotFoundException, AppException {

        Inventory inventory = inventoryRepo.findByIdAndDeletedFalse(itemDTO.getInventoryId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Inventory item not found with id: " + itemDTO.getInventoryId()));

        InventoryRequest inventoryRequest = null;
        if (itemDTO.getInventoryRequestId() != null) {
            inventoryRequest = inventoryRequestRepo
                    .findById(itemDTO.getInventoryRequestId())
                    .orElse(null);
        }

        BigDecimal qty = itemDTO.getQuantity().setScale(3, RoundingMode.HALF_UP);
        BigDecimal ppu = itemDTO.getPricePerUnit().setScale(2, RoundingMode.HALF_UP);
        BigDecimal gross = qty.multiply(ppu).setScale(2, RoundingMode.HALF_UP);

        BigDecimal discountPercentage = nullSafe(itemDTO.getDiscountPercentage());
        BigDecimal discountAmount = nullSafe(itemDTO.getDiscountAmount());

        if (discountPercentage.compareTo(BigDecimal.ZERO) < 0
                || discountPercentage.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new AppException("Discount percentage must be between 0 and 100.");
        }
        if (discountAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new AppException("Discount amount cannot be negative.");
        }
        if (discountPercentage.compareTo(BigDecimal.ZERO) > 0 && discountAmount.compareTo(BigDecimal.ZERO) > 0) {
            throw new AppException("Provide either discount percentage or discount amount for an item, not both.");
        }
        if (discountPercentage.compareTo(BigDecimal.ZERO) > 0) {
            discountAmount = gross.multiply(discountPercentage)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        if (discountAmount.compareTo(gross) > 0) {
            throw new AppException("Discount amount cannot exceed line gross amount.");
        }
        discountAmount = discountAmount.setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = gross.subtract(discountAmount).setScale(2, RoundingMode.HALF_UP);

        return PurchaseOrderItem.builder()
                .purchaseOrder(order)
                .inventory(inventory)
                .inventoryRequest(inventoryRequest)
                .quantity(qty)
                .pricePerUnit(ppu)
                .discountPercentage(discountPercentage.setScale(2, RoundingMode.HALF_UP))
                .discountAmount(discountAmount)
                .totalPrice(total)
                .quantityUnit(itemDTO.getQuantityUnit())
                .remarks(itemDTO.getRemarks())
                .build();
    }

    /**
     * Applies GST percentages to a PurchaseOrder (mutates in place).
     */
    private void applyGst(PurchaseOrder order) {
        BigDecimal base = order.getTotalAmount() != null
                ? order.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal sgstPct = nullSafe(order.getSgstPercentage());
        BigDecimal cgstPct = nullSafe(order.getCgstPercentage());
        BigDecimal igstPct = nullSafe(order.getIgstPercentage());

        BigDecimal sgst = base.multiply(sgstPct)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal cgst = base.multiply(cgstPct)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal igst = base.multiply(igstPct)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        order.setSgstAmount(sgst);
        order.setCgstAmount(cgst);
        order.setIgstAmount(igst);
        order.setTotalWithGst(base.add(sgst).add(cgst).add(igst));
    }

    private BigDecimal nullSafe(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    /**
     * Maps entity → DTO (full nested structure).
     */
    private PurchaseOrderDTO toDTO(PurchaseOrder order) {
        PurchaseOrderDTO dto = new PurchaseOrderDTO();
        dto.setId(order.getId());
        dto.setCreatedAt(order.getCreatedAt());
        dto.setUpdatedAt(order.getUpdatedAt());
        dto.setCreatedBy(order.getCreatedBy());
        dto.setUpdatedBy(order.getUpdatedBy());
        dto.setAssociatedMillIds(order.getAssociatedMillIds());
        dto.setInvoiceNumber(order.getInvoiceNumber());
        dto.setPoNumber(order.getPoNumber());
        dto.setPoDate(order.getPoDate());
        dto.setRequisitionId(order.getRequisitionId());
        dto.setRequisitionIds(resolveRequisitionIdsForResponse(order));
        dto.setOrderDate(order.getOrderDate());
        dto.setStatus(order.getStatus());
        dto.setNotes(order.getNotes());
        dto.setTotalAmount(order.getTotalAmount());
        dto.setSgstPercentage(order.getSgstPercentage());
        dto.setCgstPercentage(order.getCgstPercentage());
        dto.setIgstPercentage(order.getIgstPercentage());
        dto.setSgstAmount(order.getSgstAmount());
        dto.setCgstAmount(order.getCgstAmount());
        dto.setIgstAmount(order.getIgstAmount());
        dto.setTotalWithGst(order.getTotalWithGst());
        dto.setTallyVoucherNumber(order.getTallyVoucherNumber());

        if (order.getSupplier() != null) {
            dto.setSupplierId(order.getSupplier().getId());
            dto.setSupplier(modelMapper.map(order.getSupplier(), InventorySupplierDTO.class));
        }

        if (!CollectionUtils.isEmpty(order.getItems())) {
            List<PurchaseOrderItemDTO> itemDTOs = order.getItems().stream()
                    .filter(i -> !i.isDeleted())
                    .map(this::toItemDTO)
                    .collect(Collectors.toList());
            dto.setItems(itemDTOs);
        }

        return dto;
    }

    private PurchaseOrderItemDTO toItemDTO(PurchaseOrderItem item) {
        PurchaseOrderItemDTO dto = new PurchaseOrderItemDTO();
        dto.setId(item.getId());
        dto.setQuantity(item.getQuantity());
        dto.setPricePerUnit(item.getPricePerUnit());
        dto.setDiscountPercentage(item.getDiscountPercentage());
        dto.setDiscountAmount(item.getDiscountAmount());
        dto.setTotalPrice(item.getTotalPrice());
        dto.setQuantityUnit(item.getQuantityUnit());
        dto.setRemarks(item.getRemarks());

        if (item.getInventory() != null) {
            dto.setInventoryId(item.getInventory().getId());
            dto.setInventoryName(item.getInventory().getName());
            dto.setStockKeepingUnit(item.getInventory().getStockKeepingUnit());
        }

        if (item.getInventoryRequest() != null) {
            dto.setInventoryRequestId(item.getInventoryRequest().getId());
            dto.setRequisitionID(item.getInventoryRequest().getRequisitionID());
        }

        return dto;
    }

    private List<String> resolveAndValidateRequisitionIds(PurchaseOrderDTO dto) {
        LinkedHashSet<String> requisitionIds = new LinkedHashSet<>();

        if (StringUtils.hasText(dto.getRequisitionId())) {
            requisitionIds.add(dto.getRequisitionId().trim());
        }

        if (!CollectionUtils.isEmpty(dto.getRequisitionIds())) {
            dto.getRequisitionIds().stream()
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .forEach(requisitionIds::add);
        }

        if (!CollectionUtils.isEmpty(dto.getItems())) {
            dto.getItems().stream()
                    .map(PurchaseOrderItemDTO::getInventoryRequestId)
                    .filter(Objects::nonNull)
                    .map(this::findRequisitionIdByInventoryRequestId)
                    .filter(StringUtils::hasText)
                    .forEach(requisitionIds::add);
        }

        return new ArrayList<>(requisitionIds);
    }

    private String findRequisitionIdByInventoryRequestId(Long inventoryRequestId) {
        return inventoryRequestRepo.findById(inventoryRequestId)
                .map(InventoryRequest::getRequisitionID)
                .orElse(null);
    }

    private List<String> resolveRequisitionIdsForResponse(PurchaseOrder order) {
        Set<String> requisitionIds = new LinkedHashSet<>();
        if (StringUtils.hasText(order.getRequisitionId())) {
            requisitionIds.add(order.getRequisitionId().trim());
        }
        if (!CollectionUtils.isEmpty(order.getItems())) {
            order.getItems().stream()
                    .map(PurchaseOrderItem::getInventoryRequest)
                    .filter(Objects::nonNull)
                    .map(InventoryRequest::getRequisitionID)
                    .filter(StringUtils::hasText)
                    .map(String::trim)
                    .forEach(requisitionIds::add);
        }
        return new ArrayList<>(requisitionIds);
    }
}

