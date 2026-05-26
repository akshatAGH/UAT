/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.inventory;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryRequestResponseDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.record.InventoryRequestBody;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.inventory.InventoryActionService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import java.util.Objects;

@RestController
@RequestMapping(BaseController.BASE_URL + "/inventory-actions")
public class InventoryActionController {
    private static final String successMessage = "global.success.message";
    @Autowired
    private InventoryActionService inventoryActionService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new inventory request.
     *
     * @param requestBody the request body containing inventory request details
     * @return ResponseEntity with the created inventory request details
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint allows the creation of a new inventory request in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/inventory-actions/raise-request}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/raise-request")
    @TrackFeature("INVENTORY_REQUISATION_CREATE")
    public ResponseEntity<Object> createInventoryRequest(@RequestBody InventoryRequestBody requestBody) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryActionService.createInventoryRequest(requestBody.inventoryRequestDTO(), InventoryEnums.ApprovalStatus.PENDING, requestBody.mills(), requestBody.urgent(), requestBody.purpose()));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing inventory request.
     *
     * @param requestBody the request body containing updated inventory request details
     * @return ResponseEntity with the updated inventory request details
     * @implNote This endpoint allows updating an existing inventory request in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/inventory-actions/update-request}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update-request")
    @TrackFeature("INVENTORY_CONSUMPTION_UPDATE") // TODO : ADMIN USE
    public ResponseEntity<Object> inventoryConsumptionRequest(@RequestBody InventoryRequestBody requestBody) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setData(inventoryActionService.inventoryConsumptionRequest(
                requestBody.inventoryRequestDTO(),
                requestBody.purpose(),
                requestBody.employeeName(),
                requestBody.department()
        ));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Creates a draft inventory request.
     *
     * @param requestBody the request body containing inventory request details
     * @return ResponseEntity with the created draft inventory request details
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint allows the creation of a draft inventory request in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/inventory-actions/create-draft}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create-draft")
    public ResponseEntity<Object> createInventoryDraft(@RequestBody InventoryRequestBody requestBody) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setData(inventoryActionService.createInventoryDraft(requestBody.inventoryRequestDTO(), requestBody.requisitionID(), requestBody.mills(), requestBody.urgent(), requestBody.purpose()));
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Processes a draft inventory request.
     *
     * @param requestBody the request body containing inventory request details
     * @return ResponseEntity with the processed draft inventory request details
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint allows processing of a draft inventory request in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/inventory-actions/process-draft}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/process-draft")
    public ResponseEntity<Object> processDraft(@RequestBody InventoryRequestBody requestBody) throws InvalidArgumentException {
        inventoryActionService.processDraft(requestBody.inventoryRequestDTO(), requestBody.requisitionID(), requestBody.mills(), requestBody.urgent(), requestBody.purpose());
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Retrieves all inventory requests grouped by date.
     *
     * @param requestDate the date for which to retrieve inventory requests (optional)
     * @return ResponseEntity with the inventory requests grouped by date
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint retrieves all inventory requests grouped by date.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory-actions/get-all}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all")
    public ResponseEntity<Object> getLogsGroupedByDate(@RequestParam(name = "requestDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDate(requestDate != null ? requestDate.atStartOfDay() : null));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all inventory reports grouped by date.
     *
     * @param requestDate the date for which to retrieve inventory reports (optional)
     * @param toDate      the end date for which to retrieve inventory reports (optional)
     * @return ResponseEntity with the inventory reports grouped by date
     * @implNote This endpoint retrieves all inventory reports grouped by date.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory-actions/get-all-from-end-date}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-from-end-date") // TODO : ADMIN USE
    public ResponseEntity<Object> getLogsGroupedByDateEnd(@RequestParam(name = "requestDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate,
                                                          @RequestParam(name = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
                                                          @RequestParam(name = "search", required = false) String search) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryReportByDateAccept(
                requestDate != null ? requestDate.atStartOfDay() : null,
                toDate != null ? toDate.atTime(23,59,59) : null,
                null,
                search
        ));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all inventory receive goods grouped by date.
     *
     * @return ResponseEntity with the inventory receive goods grouped by date
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint retrieves all inventory receive goods grouped by date.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory-actions/get-all-receive-goods}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-receive-goods")
    public ResponseEntity<Object> getReceiveGoodsByDate() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryReceiveGoodsResponseByDate());
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all inventory requests grouped by date for delivered items.
     *
     * @param requestDate the date for which to retrieve inventory requests (optional)
     * @return ResponseEntity with the inventory requests grouped by date for delivered items
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint retrieves all inventory requests grouped by date for delivered items.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory-actions/get-all-delivered}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-delivered")
    public ResponseEntity<Object> getLogsGroupedByDateAccept(@RequestParam(name = "requestDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDateAccept(requestDate != null ? requestDate.atStartOfDay() : null));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all inventory requests grouped by date for store head approval.
     *
     * @param requestDate the date for which to retrieve inventory requests (optional)
     * @return ResponseEntity with the inventory requests grouped by date for store head approval
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint retrieves all inventory requests grouped by date for store head approval.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory-actions/get-all-store-head}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-dept-head")
    public ResponseEntity<Object> getLogsGroupedByDateSaleHead(@RequestParam(name = "requestDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDateSH_Approve(requestDate != null ? requestDate.atStartOfDay() : null));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves all inventory requests grouped by date for pending approvals.
     *
     * @param requestDate the date for which to retrieve inventory requests (optional)
     * @return ResponseEntity with the inventory requests grouped by date for pending approvals
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint retrieves all inventory requests grouped by date for pending approvals.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory-actions/get-all-pending}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-all-pending")
    public ResponseEntity<Object> getLogsGroupedByDatePending(@RequestParam(name = "requestDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate requestDate) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getAllInventoryRequestResponseByDatePending(requestDate != null ? requestDate.atStartOfDay() : null));
        return ResponseEntity.ok(response);
    }

    /**
     * Approves an inventory request by the store head.
     *
     * @param requisitionID the ID of the requisition to be approved
     * @return ResponseEntity with the approved inventory request details
     * @implNote This endpoint allows the store head to approve an inventory request.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory-actions/approve-store-head?requisitionID={requisitionID}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/approve-store-head")
    @TrackFeature("INVENTORY_SH_APPROVAL")
    public ResponseEntity<Object> approveStoreHead(@RequestParam(name = "requisitionID") String requisitionID, @RequestParam(name = "requestStatus", required = false) InventoryEnums.ApprovalStatus requestStatus) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.approveByStoreHead(requisitionID, Objects.requireNonNullElse(requestStatus, InventoryEnums.ApprovalStatus.SH_APPROVED)));
        return ResponseEntity.ok(response);
    }

    /**
     * Approves an inventory request by the department head.
     *
     * @param requisitionID the ID of the requisition to be approved
     * @return ResponseEntity with the approved inventory request details
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint allows the department head to approve an inventory request.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory-actions/approve-dept-head?requisitionID={requisitionID}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/approve-dept-head")
    @TrackFeature("INVENTORY_DH_APPROVAL")
    public ResponseEntity<Object> approveDeptHead(@RequestParam(name = "requisitionID") String requisitionID, @RequestParam(name = "requestStatus", required = false) InventoryEnums.ApprovalStatus requestStatus) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.approveByDeptHead(requisitionID, Objects.requireNonNullElse(requestStatus, InventoryEnums.ApprovalStatus.DH_APPROVED)));
        return ResponseEntity.ok(response);
    }

    /**
     * Edits an inventory delivery or cancels a delivered requisition.
     *
     * <p>When {@code requestStatus} is {@link InventoryEnums.ApprovalStatus#CANCEL_DELIVERED}:
     * <ul>
     *   <li>All delivery logs for the requisition are deleted.</li>
     *   <li>Stock changes (receivedStock / issuedStock) are reversed in InventoryStockReport.</li>
     *   <li>The requisition status is reverted back to {@code DH_APPROVED}.</li>
     * </ul>
     *
     * @param inventoryRequestResponseDTO the request body containing requisition details and target status
     * @return ResponseEntity with the updated inventory delivery details
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote Supports statuses: DELIVERED, FULL_DELIVERED, PARTIAL_DELIVERED, CANCEL_DELIVERED.
     * @apiNote {@code PUT /api/v1/mill-mitra/inventory-actions/edit-delivery}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/edit-delivery")
    @TrackFeature("INVENTORY_DELIVERY_UPDATE") // TODO : ADMIN USE
    public ResponseEntity<Object> editDelivery(@RequestBody InventoryRequestResponseDTO inventoryRequestResponseDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.updateDelivery(inventoryRequestResponseDTO, inventoryRequestResponseDTO.getRequestStatus()));
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieves user information.
     *
     * @return ResponseEntity with the user information
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint retrieves user information.
     * @apiNote {@code GET /api/v1/mill-mitra/inventory-actions/get-user-information}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-user-information")
    public ResponseEntity<Object> getUserInformation() throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.getUserInformation());
        return ResponseEntity.ok(response);
    }

    /**
     * Edits an inventory request by the user.
     *
     * @param inventoryRequestResponseDTO the request body containing inventory request details
     * @return ResponseEntity with the edited inventory request details
     * @throws InvalidArgumentException if the input arguments are invalid
     * @implNote This endpoint allows the user to edit an inventory request.
     * @apiNote {@code PUT /api/v1/mill-mitra/inventory-actions/edit-by-request}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/edit-by-request")
    @TrackFeature("INVENTORY_REQUEST_UPDATE")
    public ResponseEntity<Object> editByRequest(@RequestBody InventoryRequestResponseDTO inventoryRequestResponseDTO) throws InvalidArgumentException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        response.setData(inventoryActionService.editByRequest(inventoryRequestResponseDTO.getInventoryList(), inventoryRequestResponseDTO.getRequisitionID(), inventoryRequestResponseDTO.getRequestStatus()));
        return ResponseEntity.ok(response);
    }
}
