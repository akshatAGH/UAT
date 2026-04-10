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
import com.upheadmanagment.millmitra.dto.request_response.inventory.PurchaseOrderItemDTO;
import com.upheadmanagment.millmitra.entity.inventory.*;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.inventory.InventoryRepo;
import com.upheadmanagment.millmitra.repository.inventory.InventoryRequestRepo;
import com.upheadmanagment.millmitra.repository.inventory.InventorySupplierRepo;
import com.upheadmanagment.millmitra.repository.inventory.PurchaseOrderRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PurchaseOrderService extends BaseService {

    @Autowired
    private PurchaseOrderRepo purchaseOrderRepo;


    @Autowired
    private InventorySupplierRepo inventorySupplierRepo;

    @Autowired
    private InventoryRepo inventoryRepo;

    @Autowired
    private InventoryRequestRepo inventoryRequestRepo;

    @Autowired
    private ModelMapper modelMapper;

    // ────────────────────────────────────────────────────────────────────────
    // Pre-fill helper — load requisition items as a PO template
    // ────────────────────────────────────────────────────────────────────────

    /**
     * Loads all approved InventoryRequest lines for a given requisitionId
     * and returns a pre-filled PurchaseOrderDTO ready for the frontend to
     * show in the "create PO" form.
     *
     * @param requisitionId the requisition group ID
     * @return pre-filled PurchaseOrderDTO (id is null — not yet saved)
     */
    public PurchaseOrderDTO buildFromRequisition(String requisitionId) throws EntityNotFoundException {
        log.info("Building PO template from requisitionId: {}", requisitionId);

        List<InventoryRequest> requests = inventoryRequestRepo
                .findAllByRequisitionID(requisitionId);

        if (requests.isEmpty()) {
            throw new EntityNotFoundException("No requisition items found for ID: " + requisitionId);
        }

        List<PurchaseOrderItemDTO> itemDTOs = requests.stream()
                .map(req -> {
                    PurchaseOrderItemDTO item = new PurchaseOrderItemDTO();
                    item.setInventoryRequestId(req.getId());
                    item.setRequisitionID(req.getRequisitionID());
                    item.setQuantity(req.getQuantity());
                    item.setQuantityUnit(req.getQuantityType() != null
                            ? req.getQuantityType().name() : null);
                    if (req.getInventory() != null) {
                        item.setInventoryId(req.getInventory().getId());
                        item.setInventoryName(req.getInventory().getName());
                        item.setStockKeepingUnit(req.getInventory().getStockKeepingUnit());
                    }
                    return item;
                })
                .collect(Collectors.toList());

        PurchaseOrderDTO dto = new PurchaseOrderDTO();
        dto.setRequisitionId(requisitionId);
        dto.setSgstPercentage(BigDecimal.ZERO);
        dto.setCgstPercentage(BigDecimal.ZERO);
        dto.setStatus(InventoryEnums.PurchaseOrderStatus.DRAFT);
        dto.setItems(itemDTOs);
        return dto;
    }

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
    @Transactional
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

        PurchaseOrder order = PurchaseOrder.builder()
                .invoiceNumber(dto.getInvoiceNumber())
                .requisitionId(dto.getRequisitionId())
                .supplier(supplier)
                .orderDate(dto.getOrderDate())
                .status(dto.getStatus() != null
                        ? dto.getStatus() : InventoryEnums.PurchaseOrderStatus.DRAFT)
                .sgstPercentage(nullSafe(dto.getSgstPercentage()))
                .cgstPercentage(nullSafe(dto.getCgstPercentage()))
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

    public Object getAllPurchaseOrders(int page, int size, String search) {
        log.info("Fetching purchase orders — page: {}, size: {}, search: {}", page, size, search);

        if (size > 0) {
            Pageable pageable = PageRequest.of(page, size);
            Page<PurchaseOrder> pageResult = StringUtils.hasText(search)
                    ? purchaseOrderRepo.searchAllByDeletedFalse(search, pageable)
                    : purchaseOrderRepo.findAllByDeletedFalse(pageable);

            List<PurchaseOrderDTO> content = pageResult.getContent().stream()
                    .map(this::toDTO).collect(Collectors.toList());

            return new ContainWithPageInformation(content,
                    new Pagination(pageResult.getNumber(),
                            pageResult.getTotalElements(),
                            pageResult.getTotalPages()));
        }

        List<PurchaseOrder> list = StringUtils.hasText(search)
                ? purchaseOrderRepo.searchAllByDeletedFalse(search)
                : purchaseOrderRepo.findAllByDeletedFalse();

        return list.stream().map(this::toDTO).collect(Collectors.toList());
    }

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
    @Transactional
    public PurchaseOrderDTO updatePurchaseOrder(PurchaseOrderDTO dto)
            throws EntityNotFoundException, AppException {

        log.info("Updating purchase order id: {}", dto.getId());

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
        PartialUpdateUtil.updateIfNotNull(dto.getRequisitionId(), order::setRequisitionId);
        PartialUpdateUtil.updateIfNotNull(dto.getOrderDate(), order::setOrderDate);
        PartialUpdateUtil.updateIfNotNull(dto.getStatus(), order::setStatus);
        PartialUpdateUtil.updateIfNotNull(dto.getNotes(), order::setNotes);
        PartialUpdateUtil.updateIfNotNull(dto.getSgstPercentage(), order::setSgstPercentage);
        PartialUpdateUtil.updateIfNotNull(dto.getCgstPercentage(), order::setCgstPercentage);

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

    @Transactional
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
    // Private helpers
    // ────────────────────────────────────────────────────────────────────────

    private PurchaseOrderItem buildItem(PurchaseOrderItemDTO itemDTO, PurchaseOrder order)
            throws EntityNotFoundException {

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
        BigDecimal total = qty.multiply(ppu).setScale(2, RoundingMode.HALF_UP);

        return PurchaseOrderItem.builder()
                .purchaseOrder(order)
                .inventory(inventory)
                .inventoryRequest(inventoryRequest)
                .quantity(qty)
                .pricePerUnit(ppu)
                .totalPrice(total)
                .quantityUnit(itemDTO.getQuantityUnit())
                .remarks(itemDTO.getRemarks())
                .build();
    }

    /** Applies GST percentages to a PurchaseOrder (mutates in place). */
    private void applyGst(PurchaseOrder order) {
        BigDecimal base = order.getTotalAmount() != null
                ? order.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal sgstPct = nullSafe(order.getSgstPercentage());
        BigDecimal cgstPct = nullSafe(order.getCgstPercentage());

        BigDecimal sgst = base.multiply(sgstPct)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal cgst = base.multiply(cgstPct)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        order.setSgstAmount(sgst);
        order.setCgstAmount(cgst);
        order.setTotalWithGst(base.add(sgst).add(cgst));
    }

    private BigDecimal nullSafe(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    /** Maps entity → DTO (full nested structure). */
    private PurchaseOrderDTO toDTO(PurchaseOrder order) {
        PurchaseOrderDTO dto = new PurchaseOrderDTO();
        dto.setId(order.getId());
        dto.setCreatedAt(order.getCreatedAt());
        dto.setUpdatedAt(order.getUpdatedAt());
        dto.setCreatedBy(order.getCreatedBy());
        dto.setUpdatedBy(order.getUpdatedBy());
        dto.setAssociatedMillIds(order.getAssociatedMillIds());
        dto.setInvoiceNumber(order.getInvoiceNumber());
        dto.setRequisitionId(order.getRequisitionId());
        dto.setOrderDate(order.getOrderDate());
        dto.setStatus(order.getStatus());
        dto.setNotes(order.getNotes());
        dto.setTotalAmount(order.getTotalAmount());
        dto.setSgstPercentage(order.getSgstPercentage());
        dto.setCgstPercentage(order.getCgstPercentage());
        dto.setSgstAmount(order.getSgstAmount());
        dto.setCgstAmount(order.getCgstAmount());
        dto.setTotalWithGst(order.getTotalWithGst());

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
}

