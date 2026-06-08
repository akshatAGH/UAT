/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inventory;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inventory.PurchaseOrderDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.service.inventory.PurchaseOrderService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for Purchase Order management.
 *
 * <p>Base URL: {@code /api/v1/mill-mitra/inventory/purchase-orders}</p>
 *
 * <ul>
 *   <li>GET  /build-from-requisition?requisitionId={id} — pre-fill template</li>
 *   <li>GET  /get                                       — list all (pagination + search)</li>
 *   <li>GET  /get-by-id?id={id}                         — single PO by id</li>
 *   <li>POST /create                                    — create PO</li>
 *   <li>PUT  /update                                    — update PO</li>
 *   <li>DELETE /delete?id={id}                          — soft-delete PO</li>
 * </ul>
 *
 * @author SUNIT MAL
 * @since 10-04-26
 */
@RestController
@RequestMapping(BaseController.BASE_URL + "/inventory/purchase-orders")
public class PurchaseOrderController implements BaseController {

    @Autowired
    private PurchaseOrderService purchaseOrderService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Retrieve all Purchase Orders with optional pagination, keyword search, and date filters.
     *
     * @param page     0-based page number (default 0)
     * @param size     page size; 0 = no pagination
     * @param search   optional keyword (invoice number, requisition ID, supplier name)
     * @param date     optional exact date filter (yyyy-MM-dd)
     * @param fromDate optional range start date (yyyy-MM-dd)
     * @param toDate   optional range end date (yyyy-MM-dd)
     * @param status   optional status filter (e.g. ACTIVE, IN_ACTIVE)
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/purchase-orders/get}
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAll(
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "0", required = false) int size,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "date", required = false) String date,
            @RequestParam(name = "fromDate", required = false) String fromDate,
            @RequestParam(name = "toDate", required = false) String toDate,
            @RequestParam(name = "status", required = false) String status) {

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(purchaseOrderService.getAllPurchaseOrders(page, size, search, date, fromDate, toDate, status));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieve a single Purchase Order by ID.
     *
     * @param id purchase order ID
     * @throws EntityNotFoundException if not found
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/purchase-orders/get-by-id?id={id}}
     */
    @GetMapping("/get-by-id")
    public ResponseEntity<Object> getById(@RequestParam(name = "id") Long id)
            throws EntityNotFoundException {

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(purchaseOrderService.getPurchaseOrderById(id));
        return ResponseEntity.ok(response);
    }

    /**
     * Create a new Purchase Order.
     * Server computes: totalAmount, sgstAmount, cgstAmount, totalWithGst.
     *
     * @param dto purchase order data (invoiceNumber, supplierId, orderDate, items required)
     * @throws AppException            if invoice number already exists
     * @throws EntityNotFoundException if supplier or an inventory item is not found
     * @apiNote {@code POST /api/v1/mill-mitra/inventory/purchase-orders/create}
     */
    @PostMapping("/create")
    public ResponseEntity<Object> create(@RequestBody @Valid PurchaseOrderDTO dto)
            throws AppException, EntityNotFoundException {

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(purchaseOrderService.createPurchaseOrder(dto));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Update an existing Purchase Order.
     * Providing {@code items} replaces all line items and recalculates billing.
     *
     * @param dto updated data with {@code id} set
     * @throws EntityNotFoundException if PO or supplier not found
     * @throws AppException            if invoice number conflicts with another PO
     * @apiNote {@code PUT /api/v1/mill-mitra/inventory/purchase-orders/update}
     */
    @PutMapping("/update")
    public ResponseEntity<Object> update(@RequestBody PurchaseOrderDTO dto)
            throws EntityNotFoundException, AppException {

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(purchaseOrderService.updatePurchaseOrder(dto));
        return ResponseEntity.ok(response);
    }

    /**
     * Soft-delete a Purchase Order and all its line items.
     *
     * @param id purchase order ID
     * @throws EntityNotFoundException if not found
     * @apiNote {@code DELETE /api/v1/mill-mitra/inventory/purchase-orders/delete?id={id}}
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> delete(@RequestParam(name = "id") Long id)
            throws EntityNotFoundException {

        purchaseOrderService.deletePurchaseOrder(id);
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        return ResponseEntity.ok(response);
    }

    /**
     * Returns one row per distinct inventory item showing the data from the
     * <b>most recent</b> Purchase Order for that item within the optional date range.
     *
     * <p>Each row contains: inventoryId, inventoryName, stockKeepingUnit,
     * lastPricePerUnit, quantity, quantityUnit, totalPrice, orderDate (date of purchase),
     * and the supplier.</p>
     *
     * @param page     0-based page number (default 0)
     * @param size     page size; 0 = no pagination (default 0)
     * @param search   optional keyword — matches inventory name or supplier name
     * @param fromDate optional range start date (yyyy-MM-dd)
     * @param toDate   optional range end date (yyyy-MM-dd)
     * @return list or paginated wrapper grouped by inventory with latest purchase details
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/purchase-orders/report/stock}
     */
    @GetMapping("/report/stock")
    public ResponseEntity<Object> getInventoryReport(
            @RequestParam(name = "page", defaultValue = "0", required = false) int page,
            @RequestParam(name = "size", defaultValue = "0", required = false) int size,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "fromDate", required = false) String fromDate,
            @RequestParam(name = "toDate", required = false) String toDate) {

        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(purchaseOrderService.getPurchaseOrderInventoryReport(page, size, search, fromDate, toDate));
        return ResponseEntity.ok(response);
    }

    /**
     * Returns a Tally-ready preview of inventory purchase data for the given date range.
     * Uses the same per-inventory latest-purchase selection as {@code /report/stock}.
     * No authentication is required (used by the Tally bridge).
     *
     * @param fromDate optional range start date (yyyy-MM-dd)
     * @param toDate   optional range end date (yyyy-MM-dd)
     * @apiNote {@code GET /api/v1/mill-mitra/inventory/purchase-orders/report/preview?fromDate=2026-03-01&toDate=2026-06-03}
     */
    @GetMapping("/report/preview")
    public GlobalResponse<Object> getInventoryPurchaseTallyPreview(
            @RequestParam(name = "fromDate", required = false) String fromDate,
            @RequestParam(name = "toDate", required = false) String toDate) {

        return GlobalResponse.of(200,
                purchaseOrderService.getPurchaseOrderInventoryTallyPreview(fromDate, toDate),
                "Inventory purchase voucher preview fetched successfully");
    }
}

