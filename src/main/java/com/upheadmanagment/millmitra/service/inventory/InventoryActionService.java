/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inventory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.auth.record.UserRecord;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryRequestDTO;
import com.upheadmanagment.millmitra.dto.request_response.inventory.InventoryRequestResponseDTO;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.inventory.Inventory;
import com.upheadmanagment.millmitra.entity.inventory.InventoryLog;
import com.upheadmanagment.millmitra.entity.inventory.InventoryRequest;
import com.upheadmanagment.millmitra.entity.inventory.InventoryStockReport;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.RequisitionIdParameter;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.enums.inventory.InventoryEnums;
import com.upheadmanagment.millmitra.enums.purchase.form.SuffixFiledType;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.inventory.*;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import jakarta.transaction.Transactional;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InventoryActionService extends BaseService {
    @Autowired
    @Lazy
    private InventoryRepo inventoryRepo;
    @Autowired
    @Lazy
    private InventoryLogRepo inventoryLogRepo;
    @Autowired
    private InventoryRequestRepo inventoryRequestRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private RequisitionIdParameterRepo requisitionIdParameterRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private UserRepo userRepo;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private InventoryStockReportRepo inventoryStockReportRepo;

    private static String generateRandomString(Long length) {
        String ALPHABETIC_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        SecureRandom RANDOM = new SecureRandom();
        StringBuilder stringBuilder = new StringBuilder();

        for (int i = 0; i < length; i++) {
            int randomIndex = RANDOM.nextInt(ALPHABETIC_CHARACTERS.length());
            stringBuilder.append(ALPHABETIC_CHARACTERS.charAt(randomIndex));
        }
        return stringBuilder.toString();
    }

    /**
     * createInventoryRequest
     * <p>
     * Creates an inventory request with the provided details.
     * <p>
     * Logic:
     * - Generates a unique requisition ID.
     * - Maps the provided DTOs to InventoryRequest entities and saves them.
     * - Sends a notification to the store head for approval.
     *
     * @param inventoryRequestDTO the list of inventory request DTOs
     * @param status              the approval status of the request
     * @param millIds             the list of mill IDs associated with the request
     * @param urgent              whether the request is urgent
     * @param purpose             the purpose of the request
     * @return the response DTO containing the inventory request details
     */
    public InventoryRequestResponseDTO createInventoryRequest(List<InventoryRequestDTO> inventoryRequestDTO,
                                                              InventoryEnums.ApprovalStatus status,
                                                              List<Long> millIds,
                                                              boolean urgent,
                                                              String purpose) {
        List<String> allDistinctRequisitionID = inventoryRequestRepo.findAllDistinctRequisitionID();
        String requisitionID = generateRequisitionID(allDistinctRequisitionID);
        List<InventoryRequest> inventoryRequest = inventoryRequestRepo.saveAllAndFlush(
                inventoryRequestDTO.stream().filter(
                        e -> inventoryRepo.existsByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit())
                ).map(e -> {
                    InventoryRequest request = modelMapper.map(e, InventoryRequest.class);
                    Inventory inventory = inventoryRepo.findByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit()).isPresent() ?
                            inventoryRepo.findByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit()).get() : null;
                    request.setInventory(inventory);
                    request.setRequisitionID(requisitionID);
                    request.setRequestStatus(status);
                    request.setType(InventoryEnums.StockType.BUY);
                    request.setMillIds(millIds);
                    request.setUrgent(urgent);
                    request.setQuantityType(Objects.isNull(inventory) ? InventoryEnums.QuantityType.NONE : inventory.getQuantityType());
                    request.setPurpose(purpose);
                    return request;
                }).toList());
        InventoryRequestResponseDTO responseDTO = this.mapInInventoryGroupRequest(inventoryRequest, requisitionID, inventoryRequest.get(0).getType(), inventoryRequest.get(0).getRequestStatus());
        sendApprovalNotificationToStoreHead(responseDTO, urgent);
        return responseDTO;
    }

    /**
     * inventoryConsumptionRequest
     * <p>
     * Creates an inventory consumption request.
     * <p>
     * Logic:
     * - Generates a unique requisition ID.
     * - Maps the provided DTOs to InventoryRequest entities and updates their status.
     * - Sends a notification to the store head about the consumption.
     *
     * @param inventoryRequestDTO the list of inventory request DTOs
     * @param purpose             the purpose of the request
     * @param employeeName        the name of the employee making the request
     * @param department          the department associated with the request
     * @return the response DTO containing the inventory request details
     */
    @Transactional
    public InventoryRequestResponseDTO inventoryConsumptionRequest(List<InventoryRequestDTO> inventoryRequestDTO,
                                                                   String purpose,
                                                                   String employeeName,
                                                                   String department) {
        List<String> allDistinctRequisitionID = inventoryRequestRepo.findAllDistinctRequisitionID();
        String requisitionID = generateRequisitionID(allDistinctRequisitionID);

        List<InventoryRequest> updatedRequests = inventoryRequestDTO.stream().filter(
                e -> inventoryRepo.existsByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit())
        ).map(e -> {
            InventoryRequest request = modelMapper.map(e, InventoryRequest.class);
            request.setForWhom(e.getForWhom());
            Inventory inventory = inventoryRepo.findByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit()).isPresent() ?
                    inventoryRepo.findByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit()).get() : null;
            request.setRequisitionID(requisitionID);
            request.setInventory(inventory);
            request.setRequestStatus(InventoryEnums.ApprovalStatus.APPROVED);
            request.setType(InventoryEnums.StockType.USED);
            request.setMillIds(resolveConsumptionMillIds(e.getMillId()));
            request.setPurpose(purpose);
            request.setEmployeeName(employeeName);
            request.setDepartment(department);
            request.setQuantityType(Objects.isNull(inventory) ? InventoryEnums.QuantityType.NONE : inventory.getQuantityType());
            BigDecimal effectiveUsedQuantity = Objects.requireNonNullElse(e.getUsedQuantity(), e.getQuantity());
            request.setQuantity(effectiveUsedQuantity);
            e.setQuantity(effectiveUsedQuantity);
            e.setDeliveryQuantity(effectiveUsedQuantity);
            try {
                storeLog(request, e);
            } catch (JsonProcessingException ex) {
                throw new RuntimeException(ex);
            }
            return request;
        }).toList();

        inventoryRequestRepo.saveAll(updatedRequests);

        InventoryRequestResponseDTO responseDTO = mapInInventoryGroupRequest(
                updatedRequests,
                requisitionID,
                InventoryEnums.StockType.USED,
                InventoryEnums.ApprovalStatus.APPROVED
        );

        sendConsumptionNotificationToStoreHead(employeeName, purpose, Objects.requireNonNullElse(
                userAuthProvider.getUserDetails().getMills().isEmpty() ? "" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName(), ""));

        return responseDTO;
    }

    private List<Long> resolveConsumptionMillIds(Long targetMillId) {
        List<Long> userMills = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
        if (targetMillId == null) {
            return userMills;
        }
        boolean isAdmin = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getRoles(), List.of())
                .contains(Roles.ADMIN.name());
        if (isAdmin || userMills.contains(targetMillId)) {
            return List.of(targetMillId);
        }
        return userMills;
    }

    /**
     * createInventoryDraft
     * <p>
     * Creates a draft inventory request.
     * <p>
     * Logic:
     * - Generates or reuses a requisition ID.
     * - Maps the provided DTOs to InventoryRequest entities and saves them as drafts.
     *
     * @param inventoryRequestDTO the list of inventory request DTOs
     * @param requisitionID       the requisition ID (optional)
     * @param millIds             the list of mill IDs associated with the request
     * @param urgent              whether the request is urgent
     * @param purpose             the purpose of the request
     * @return the response DTO containing the draft inventory request details
     */
    @Transactional
    public InventoryRequestResponseDTO createInventoryDraft(List<InventoryRequestDTO> inventoryRequestDTO,
                                                            String requisitionID,
                                                            List<Long> millIds,
                                                            boolean urgent,
                                                            String purpose) {
        if (!StringUtils.hasLength(requisitionID)) {
            List<String> allDistinctRequisitionID = inventoryRequestRepo.findAllDistinctRequisitionID();
            requisitionID = generateRequisitionID(allDistinctRequisitionID);
        } else {
            inventoryRequestRepo.deleteAll(inventoryRequestRepo.findAllByRequisitionID(requisitionID));
        }
        String finalRequisitionID = requisitionID;
        List<InventoryRequest> inventoryRequest = inventoryRequestRepo.saveAllAndFlush(
                inventoryRequestDTO.stream().filter(
                        e -> inventoryRepo.existsByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit())
                ).map(e -> {
                    InventoryRequest request = modelMapper.map(e, InventoryRequest.class);
                    Inventory inventory = null;
                    try {
                        inventory = inventoryRepo.findByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit()).orElseThrow(
                                () -> new InvalidArgumentException(massagesUtil.languageProcess("inventory.not.found"))
                        );
                    } catch (InvalidArgumentException ex) {
                        throw new RuntimeException(ex);
                    }
                    request.setInventory(inventory);
                    request.setRequisitionID(finalRequisitionID);
                    request.setRequestStatus(InventoryEnums.ApprovalStatus.DRAFT);
                    request.setType(InventoryEnums.StockType.BUY);
                    request.setMillIds(millIds);
                    request.setUrgent(urgent);
                    request.setPurpose(purpose);
                    request.setQuantityType(Objects.isNull(inventory) ? InventoryEnums.QuantityType.NONE : inventory.getQuantityType());
                    return request;
                }).toList());
        return this.mapInInventoryGroupRequest(inventoryRequest, requisitionID, inventoryRequest.get(0).getType(), inventoryRequest.get(0).getRequestStatus());
    }

    /**
     * processDraft
     * <p>
     * Processes a draft inventory request.
     * <p>
     * Logic:
     * - Updates or creates inventory requests based on the provided DTOs.
     * - Deletes any requests not included in the updated list.
     *
     * @param inventoryRequestDTO the list of inventory request DTOs
     * @param requisitionID       the requisition ID of the draft
     * @param millIds             the list of mill IDs associated with the request
     * @param urgent              whether the request is urgent
     * @param purpose             the purpose of the request
     */
    @Transactional
    public void processDraft(List<InventoryRequestDTO> inventoryRequestDTO, String requisitionID,
                             List<Long> millIds,
                             boolean urgent,
                             String purpose) {
        List<Long> keepIds = inventoryRequestRepo.saveAllAndFlush(
                inventoryRequestDTO.stream().filter(
                                e -> inventoryRepo.existsByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit()))
                        .map(e -> {
                            InventoryRequest request = modelMapper.map(e, InventoryRequest.class);
                            Inventory inventory = null;
                            try {
                                inventory = inventoryRepo.findByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit())
                                        .orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess("inventory.not.found")));
                            } catch (InvalidArgumentException ex) {
                                throw new RuntimeException(ex);
                            }
                            Optional<InventoryRequest> inventoryRequest = inventoryRequestRepo.findByInventoryAndRequisitionID(inventory, requisitionID);
                            if (inventoryRequest.isEmpty()) {
                                request.setInventory(inventory);
                                request.setRequisitionID(requisitionID);
                                request.setRequestStatus(InventoryEnums.ApprovalStatus.PENDING);
                                request.setType(InventoryEnums.StockType.BUY);
                            } else if (inventoryRequest.get().getQuantity().equals(request.getQuantity())) {
                                request = inventoryRequest.get();
                                request.setRequestStatus(InventoryEnums.ApprovalStatus.PENDING);
                            } else {
                                request = inventoryRequest.get();
                                request.setRequestStatus(InventoryEnums.ApprovalStatus.PENDING);
                                request.setQuantity(request.getQuantity());
                            }
                            request.setMillIds(millIds);
                            request.setUrgent(urgent);
                            request.setPurpose(purpose);
                            request.setQuantityType(Objects.isNull(inventory) ? InventoryEnums.QuantityType.NONE : inventory.getQuantityType());
                            return request;
                        }).toList()).stream().map(InventoryRequest::getId).toList();
        inventoryRequestRepo.deleteAll(inventoryRequestRepo.findAllByRequisitionIDAndIdsNotIn(requisitionID, keepIds));
    }

    /**
     * getAllInventoryRequestResponseByDate
     * <p>
     * Retrieves all inventory requests for a specific date.
     * <p>
     * Logic:
     * - Fetches inventory requests created within the specified date range.
     * - Groups the requests by requisition ID and maps them to response DTOs.
     *
     * @param requestDate the date to filter requests by
     * @return a list of inventory request response DTOs
     */
    public List<InventoryRequestResponseDTO> getAllInventoryRequestResponseByDate(LocalDateTime requestDate) {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endDate = requestDate.plusDays(1);

        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetweenAndRequestStatusIn(requestDate, endDate, List.of(
                InventoryEnums.ApprovalStatus.DRAFT, InventoryEnums.ApprovalStatus.PENDING, InventoryEnums.ApprovalStatus.SH_APPROVED, InventoryEnums.ApprovalStatus.DH_APPROVED,
                InventoryEnums.ApprovalStatus.SH_REJECTED, InventoryEnums.ApprovalStatus.DH_REJECTED, InventoryEnums.ApprovalStatus.DELIVERED, InventoryEnums.ApprovalStatus.FULL_DELIVERED,
                InventoryEnums.ApprovalStatus.PARTIAL_DELIVERED
        ), null);

        Map<String, List<InventoryRequest>> groupedRequests = inventoryRequests.stream()
                .collect(Collectors.groupingBy(InventoryRequest::getRequisitionID));

        return groupedRequests.entrySet().stream().map(entry -> {
            List<InventoryRequest> requests = entry.getValue();
            InventoryEnums.StockType type = requests.get(0).getType();
            InventoryEnums.ApprovalStatus status = requests.get(0).getRequestStatus();
            return mapInInventoryGroupRequest(requests, entry.getKey(), type, status);
        }).collect(Collectors.toList());
    }

    /**
     * getAllInventoryReportByDateAccept
     * <p>
     * Retrieves all accepted inventory reports within a date range.
     * <p>
     * Logic:
     * - Fetches inventory requests based on the date range and mill IDs.
     * - Groups the requests by requisition ID and maps them to response DTOs.
     *
     * @param requestDate the start date of the range
     * @param toDate      the end date of the range
     * @param millIds     the list of mill IDs to filter by
     * @return a list of inventory request response DTOs
     */
    @SneakyThrows
    public List<InventoryRequestResponseDTO> getAllInventoryReportByDateAccept(LocalDateTime requestDate, LocalDateTime toDate, List<Long> millIds, String search) {
        // Normalize dates - ensure requestDate is start of day and toDate is end of day
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
        toDate = Objects.requireNonNullElse(toDate, requestDate.toLocalDate().atTime(23, 59, 59, 999_999_999));

        // Ensure toDate is after requestDate
        if (toDate.isBefore(requestDate)) {
            toDate = requestDate.toLocalDate().atTime(23, 59, 59, 999_999_999);
        }

        // Treat empty string as null for search
        if (search != null && search.trim().isEmpty()) {
            search = null;
        }

        List<InventoryEnums.ApprovalStatus> allStatuses = Arrays.asList(InventoryEnums.ApprovalStatus.values());
        List<InventoryRequest> inventoryRequests;
        if (Objects.nonNull(millIds)) {
            String millJson = objectMapper.writeValueAsString(millIds);
            inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetweenAndRequestStatusInWithMillIds(requestDate, toDate, millJson, List.of(
                    allStatuses.stream().map(Enum::name).toArray(String[]::new)
            ), search);
        } else {
            inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetweenAndRequestStatusIn(requestDate, toDate, allStatuses, search);
        }

        Map<String, List<InventoryRequest>> groupedRequests = inventoryRequests.stream()
                .collect(Collectors.groupingBy(InventoryRequest::getRequisitionID));

        return groupedRequests.entrySet().stream().map(entry -> {
                    List<InventoryRequest> requests = entry.getValue();
                    InventoryEnums.StockType type = requests.get(0).getType();
                    InventoryEnums.ApprovalStatus status = requests.get(0).getRequestStatus();
                    return mapInInventoryGroupRequest(requests, entry.getKey(), type, status);
                }).toList()
                .stream()
                .sorted(Comparator.comparing(InventoryRequestResponseDTO::getLatestTimeStamp).reversed())
                .collect(Collectors.toList());
    }

    /**
     * getAllInventoryReceiveGoodsResponseByDate
     * <p>
     * Retrieves all inventory requests with received goods status.
     * <p>
     * Logic:
     * - Fetches inventory requests with specific statuses.
     * - Groups the requests by requisition ID and maps them to response DTOs.
     *
     * @return a list of inventory request response DTOs
     */
    public List<InventoryRequestResponseDTO> getAllInventoryReceiveGoodsResponseByDate() {
        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByRequestStatusIn(List.of(
                InventoryEnums.ApprovalStatus.DELIVERED, InventoryEnums.ApprovalStatus.PARTIAL_DELIVERED, InventoryEnums.ApprovalStatus.FULL_DELIVERED, InventoryEnums.ApprovalStatus.DH_APPROVED));

        Map<String, List<InventoryRequest>> groupedRequests = inventoryRequests.stream()
                .collect(Collectors.groupingBy(InventoryRequest::getRequisitionID));

        return groupedRequests.entrySet().stream().map(entry -> {
            List<InventoryRequest> requests = entry.getValue();
            InventoryEnums.StockType type = requests.get(0).getType();
            InventoryEnums.ApprovalStatus status = requests.get(0).getRequestStatus();
            return mapInInventoryGroupRequest(requests, entry.getKey(), type, status);
        }).collect(Collectors.toList());
    }

    /**
     * getAllInventoryRequestResponseByDateAccept
     * <p>
     * Retrieves all accepted or delivered inventory requests for a specific date.
     * <p>
     * Logic:
     * - Fetches inventory requests created within the specified date range.
     * - Groups the requests by requisition ID and maps them to response DTOs.
     *
     * @param requestDate the date to filter requests by
     * @return a list of inventory request response DTOs
     */
    public List<InventoryRequestResponseDTO> getAllInventoryRequestResponseByDateAccept(LocalDateTime requestDate) {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endDate = requestDate.plusDays(1);

        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetweenAndRequestStatusIn(requestDate, endDate, List.of(
                InventoryEnums.ApprovalStatus.DH_APPROVED, InventoryEnums.ApprovalStatus.DELIVERED, InventoryEnums.ApprovalStatus.FULL_DELIVERED, InventoryEnums.ApprovalStatus.PARTIAL_DELIVERED
        ), null);

        Map<String, List<InventoryRequest>> groupedRequests = inventoryRequests.stream()
                .collect(Collectors.groupingBy(InventoryRequest::getRequisitionID));

        return groupedRequests.entrySet().stream().map(entry -> {
            List<InventoryRequest> requests = entry.getValue();
            InventoryEnums.StockType type = requests.get(0).getType();
            InventoryEnums.ApprovalStatus status = requests.get(0).getRequestStatus();
            return mapInInventoryGroupRequest(requests, entry.getKey(), type, status);
        }).collect(Collectors.toList());
    }

    /**
     * getAllInventoryRequestResponseByDatePending
     * <p>
     * Retrieves all pending inventory requests for a specific date.
     * <p>
     * Logic:
     * - Fetches inventory requests created within the specified date range.
     * - Groups the requests by requisition ID and maps them to response DTOs.
     *
     * @param requestDate the date to filter requests by
     * @return a list of inventory request response DTOs
     */
    public List<InventoryRequestResponseDTO> getAllInventoryRequestResponseByDatePending(LocalDateTime requestDate) {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endDate = requestDate.plusDays(1);

//        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetweenAndRequestStatusIn(requestDate, endDate, List.of(InventoryEnums.ApprovalStatus.PENDING,
//                InventoryEnums.ApprovalStatus.SH_REJECTED));

        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetweenAndRequestStatusIn(requestDate, endDate, List.of(
                InventoryEnums.ApprovalStatus.PENDING, InventoryEnums.ApprovalStatus.SH_APPROVED, InventoryEnums.ApprovalStatus.DH_APPROVED,
                InventoryEnums.ApprovalStatus.SH_REJECTED, InventoryEnums.ApprovalStatus.DH_REJECTED, InventoryEnums.ApprovalStatus.DELIVERED,
                InventoryEnums.ApprovalStatus.FULL_DELIVERED, InventoryEnums.ApprovalStatus.PARTIAL_DELIVERED
        ), null);


//        log.info("inventoryRequests: {}", inventoryRequests);
        Map<String, List<InventoryRequest>> groupedRequests = inventoryRequests.stream()
                .collect(Collectors.groupingBy(InventoryRequest::getRequisitionID));

        return groupedRequests.entrySet().stream().map(entry -> {
            List<InventoryRequest> requests = entry.getValue();
            InventoryEnums.StockType type = requests.get(0).getType();
            InventoryEnums.ApprovalStatus status = InventoryEnums.ApprovalStatus.PENDING;
            if (requests.get(0).getRequestStatus() != null)
                status = requests.get(0).getRequestStatus();
            return mapInInventoryGroupRequest(requests, entry.getKey(), type, status);
        }).collect(Collectors.toList());
    }

    /**
     * getAllInventoryRequestResponseByDateSH_Approve
     * <p>
     * Retrieves all store head-approved inventory requests for a specific date.
     * <p>
     * Logic:
     * - Fetches inventory requests created within the specified date range.
     * - Groups the requests by requisition ID and maps them to response DTOs.
     *
     * @param requestDate the date to filter requests by
     * @return a list of inventory request response DTOs
     */
    public List<InventoryRequestResponseDTO> getAllInventoryRequestResponseByDateSH_Approve(LocalDateTime requestDate) {
        requestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now()).withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endDate = requestDate.plusDays(1);

        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetweenAndRequestStatusIn(requestDate, endDate, List.of(InventoryEnums.ApprovalStatus.SH_APPROVED, InventoryEnums.ApprovalStatus.SH_REJECTED, InventoryEnums.ApprovalStatus.DH_REJECTED), null);

        Map<String, List<InventoryRequest>> groupedRequests = inventoryRequests.stream()
                .collect(Collectors.groupingBy(InventoryRequest::getRequisitionID));

        return groupedRequests.entrySet().stream().map(entry -> {
            List<InventoryRequest> requests = entry.getValue();
            InventoryEnums.StockType type = requests.get(0).getType();
//            InventoryEnums.ApprovalStatus status = requests.get(0).getRequestStatus();
            InventoryEnums.ApprovalStatus status = InventoryEnums.ApprovalStatus.PENDING;
            return mapInInventoryGroupRequest(requests, entry.getKey(), type, status);
        }).collect(Collectors.toList());
    }

    /**
     * approveByStoreHead
     * <p>
     * Approves an inventory request by the store head.
     * <p>
     * Logic:
     * - Updates the status of all requests with the given requisition ID to store head-approved.
     * - Sends a notification to the department head for further approval.
     *
     * @param requisitionID the requisition ID of the request to approve
     * @return the response DTO containing the updated inventory request details
     */
    @Transactional
    public InventoryRequestResponseDTO approveByStoreHead(String requisitionID, InventoryEnums.ApprovalStatus finalStatus) {
        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByRequisitionID(requisitionID).stream().peek(e -> {
            e.setRequestStatus(finalStatus);
        }).collect(Collectors.toList());
        log.info("inventoryRequests: {}", inventoryRequests);
        inventoryRequestRepo.updateRequestStatusByRequisitionID(finalStatus, requisitionID);
        InventoryRequestResponseDTO responseDTO = mapInInventoryGroupRequest(inventoryRequests, requisitionID, inventoryRequests.get(0).getType(), inventoryRequests.get(0).getRequestStatus());
        sendApprovalNotificationToDeptHead(responseDTO, responseDTO.isUrgent());
        return responseDTO;
    }

    /**
     * editByRequest
     * <p>
     * Edits an inventory request by updating its quantity and status.
     * <p>
     * Logic:
     * - Updates the quantity of the requests based on the provided DTOs.
     * - Updates the status of the requests to the specified status.
     * - Sends notifications based on the updated status.
     *
     * @param inventoryRequestDTO the list of inventory request DTOs
     * @param requisitionID       the requisition ID of the request to edit
     * @param status              the new status of the request
     * @return the response DTO containing the updated inventory request details
     */
    @Transactional
    public InventoryRequestResponseDTO editByRequest(List<InventoryRequestDTO> inventoryRequestDTO, String requisitionID, InventoryEnums.ApprovalStatus status) {
        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllById(
                        inventoryRequestDTO.stream().map(BaseDTO::getId).distinct().toList())
                .stream()
                .peek(e -> {
                    InventoryRequestDTO matchingDTO = inventoryRequestDTO.stream()
                            .filter(s -> s.getId().equals(e.getId()))
                            .findFirst()
                            .orElse(null);

                    e.setQuantity(matchingDTO != null ? matchingDTO.getQuantity() : null);
                    e.setQuantityType(Objects.isNull(e.getInventory()) ? InventoryEnums.QuantityType.NONE : e.getInventory().getQuantityType());
                })
                .collect(Collectors.toList());
        inventoryRequestRepo.saveAllAndFlush(inventoryRequests);
        inventoryRequestRepo.updateRequestStatusByRequisitionID(status, requisitionID);
        InventoryRequestResponseDTO responseDTO = mapInInventoryGroupRequest(inventoryRequests, requisitionID, inventoryRequests.get(0).getType(), inventoryRequests.get(0).getRequestStatus());
        if (status.equals(InventoryEnums.ApprovalStatus.SH_APPROVED)) {
            sendSubmitNotificationToDeptHead(responseDTO, responseDTO.isUrgent());
        }
        if (status.equals(InventoryEnums.ApprovalStatus.DH_APPROVED)) {
            sendSubmitNotificationToStoreKeeper(responseDTO, responseDTO.isUrgent());
        }
        return responseDTO;
    }

    /**
     * approveByDeptHead
     * <p>
     * Approves an inventory request by the department head.
     * <p>
     * Logic:
     * - Updates the status of all requests with the given requisition ID to department head-approved.
     * - Sends a notification to the storekeeper.
     *
     * @param requisitionID the requisition ID of the request to approve
     * @param finalStatus   the final status to set for the request
     * @return the response DTO containing the updated inventory request details
     */
    @Transactional
    public InventoryRequestResponseDTO approveByDeptHead(String requisitionID, InventoryEnums.ApprovalStatus finalStatus) {
        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByRequisitionID(requisitionID).stream().peek(e -> {
            e.setRequestStatus(finalStatus);
        }).collect(Collectors.toList());
        inventoryRequestRepo.updateRequestStatusByRequisitionID(finalStatus, requisitionID);
        InventoryRequestResponseDTO responseDTO = mapInInventoryGroupRequest(inventoryRequests, requisitionID, inventoryRequests.get(0).getType(), inventoryRequests.get(0).getRequestStatus());
        sendNotificationToStoreKeeper(responseDTO);
        return responseDTO;
    }

    /**
     * updateDelivery
     * <p>
     * Updates the delivery status of an inventory request.
     * <p>
     * Logic:
     * - Updates the delivery details of the requests based on the provided DTO.
     * - Updates the status of the requests to the specified status.
     * - Sends a notification to the store head about the delivery.
     *
     * @param inventoryRequestResponseDTO the response DTO containing the delivery details
     * @param status                      the new delivery status of the request
     * @return the response DTO containing the updated inventory request details
     */
    @Transactional
    public InventoryRequestResponseDTO updateDelivery(InventoryRequestResponseDTO inventoryRequestResponseDTO, InventoryEnums.ApprovalStatus status) {
        if (InventoryEnums.ApprovalStatus.CANCEL_DELIVERED.equals(status)) {
            return cancelDelivery(inventoryRequestResponseDTO);
        }
        List<InventoryRequest> inventoryRequests = inventoryRequestResponseDTO.getInventoryList().stream().filter(e -> inventoryRequestRepo.existsById(e.getId())).map(
                e -> {
                    InventoryRequest inventoryRequest = inventoryRequestRepo.findById(e.getId()).orElse(null);
                    assert inventoryRequest != null;
                    inventoryRequest.setForWhom(e.getForWhom());
                    inventoryRequest.setPurpose(e.getPurpose());
                    inventoryRequest.setPurpose(inventoryRequestResponseDTO.getPurpose());
                    try {
                        storeLog(inventoryRequest, e);
                    } catch (JsonProcessingException ex) {
                        throw new RuntimeException(ex);
                    }
                    return inventoryRequest;
                }).toList();
        inventoryRequestRepo.saveAllAndFlush(inventoryRequests);
        inventoryRequestRepo.updateRequestStatusByRequisitionID(status, inventoryRequestResponseDTO.getRequisitionID());

        InventoryRequestResponseDTO responseDTO = mapInInventoryGroupRequest(inventoryRequests, inventoryRequests.get(0).getRequisitionID(), inventoryRequests.get(0).getType(), inventoryRequests.get(0).getRequestStatus());
        sendReceivedGoodsNotificationToStoreHead(inventoryRequests.get(0).getRequisitionID(), status.equals(InventoryEnums.ApprovalStatus.PARTIAL_DELIVERED));
        return responseDTO;
    }

    /**
     * cancelDelivery
     * <p>
     * Cancels a previously delivered inventory requisition.
     * <p>
     * Logic:
     * - Finds all InventoryRequests for the requisition.
     * - For each request, retrieves all InventoryLog entries and reverses the stock impact
     * (subtracts deliveredQuantity from receivedStock for BUY type, from issuedStock for USED type).
     * - Deletes the log entries.
     * - Reverts the requisition status back to DH_APPROVED.
     * - Sends a cancellation notification to the store head.
     *
     * @param inventoryRequestResponseDTO the DTO containing the requisition ID
     * @return the updated response DTO with status reverted to DH_APPROVED
     */
    @Transactional
    protected InventoryRequestResponseDTO cancelDelivery(InventoryRequestResponseDTO inventoryRequestResponseDTO) {
        String requisitionID = inventoryRequestResponseDTO.getRequisitionID();
        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByRequisitionID(requisitionID);

        for (InventoryRequest inventoryRequest : inventoryRequests) {
            List<InventoryLog> logs = inventoryLogRepo.findAllByInventoryRequest(inventoryRequest);
            for (InventoryLog log : logs) {
                reverseStockForLog(inventoryRequest, log);
            }
            inventoryLogRepo.deleteAll(logs);
        }

        inventoryRequestRepo.updateRequestStatusByRequisitionID(InventoryEnums.ApprovalStatus.DH_APPROVED, requisitionID);

        List<InventoryRequest> refreshed = inventoryRequestRepo.findAllByRequisitionID(requisitionID);
        InventoryRequestResponseDTO responseDTO = mapInInventoryGroupRequest(
                refreshed,
                requisitionID,
                refreshed.get(0).getType(),
                InventoryEnums.ApprovalStatus.DH_APPROVED
        );
        sendCancelDeliveryNotification(requisitionID);
        return responseDTO;
    }

    /**
     * reverseStockForLog
     * <p>
     * Reverses the stock impact of a single InventoryLog entry across all associated mills.
     *
     * @param inventoryRequest the inventory request the log belongs to
     * @param log              the log entry whose delivered quantity should be reversed
     */
    private void reverseStockForLog(InventoryRequest inventoryRequest, InventoryLog log) {
        Inventory inventory = inventoryRequest.getInventory();
        if (inventory == null) return;
        BigDecimal deliveredQty = Objects.requireNonNullElse(log.getDeliveredQuantity(), BigDecimal.ZERO);
        List<Long> requestMillIds = Objects.requireNonNullElse(inventoryRequest.getMillIds(), List.of());

        if (requestMillIds.size() > 1) {
            BigDecimal qtyPerMill = deliveredQty.divide(BigDecimal.valueOf(requestMillIds.size()), 0, java.math.RoundingMode.DOWN);
            for (Long millId : requestMillIds) {
                reverseStockForMill(inventory, inventoryRequest, qtyPerMill, millId);
            }
        } else if (requestMillIds.size() == 1) {
            reverseStockForMill(inventory, inventoryRequest, deliveredQty, requestMillIds.get(0));
        }
    }

    /**
     * reverseStockForMill
     * <p>
     * Subtracts the given quantity from the most recent InventoryStockReport for a mill,
     * clamping the result to zero to prevent negative stock values.
     *
     * @param inventory        the inventory item
     * @param inventoryRequest the original inventory request (used to determine BUY vs USED)
     * @param quantity         the quantity to reverse
     * @param millId           the mill whose stock should be reversed
     */
    private void reverseStockForMill(Inventory inventory, InventoryRequest inventoryRequest, BigDecimal quantity, Long millId) {
        inventoryStockReportRepo.findLastInventoryStock(inventory.getId(), millId).ifPresent(stockReport -> {
            if (inventoryRequest.getType().equals(InventoryEnums.StockType.USED)) {
                BigDecimal updated = Objects.requireNonNullElse(stockReport.getIssuedStock(), BigDecimal.ZERO)
                        .subtract(Objects.requireNonNullElse(quantity, BigDecimal.ZERO));
                stockReport.setIssuedStock(updated.max(BigDecimal.ZERO));
            } else {
                BigDecimal updated = Objects.requireNonNullElse(stockReport.getReceivedStock(), BigDecimal.ZERO)
                        .subtract(Objects.requireNonNullElse(quantity, BigDecimal.ZERO));
                stockReport.setReceivedStock(updated.max(BigDecimal.ZERO));
            }
            inventoryStockReportRepo.save(stockReport);
            inventoryStockReportRepo.flush();
        });
    }

    /**
     * getUserInformation
     * <p>
     * Retrieves user and department information.
     * <p>
     * Logic:
     * - Fetches all non-deleted users and maps them to user record.
     * - Returns a map containing user record and predefined department names.
     *
     * @return a map containing user record and department names
     */
    public Map<String, Object> getUserInformation() {
        List<User> users = userRepo.findAllByDeletedFalse();
        List<UserRecord> userRecords = users.stream().map(e -> new UserRecord(e.getId(), e.getUsername(), e.getFirstName() + " " + e.getLastName())).toList();
        List<String> departments = List.of("Purchase", "Unload", "Sales", "Production", "Lab", "Store", "Dispatch", "Admin");
        return Map.of("users", userRecords, "departments", departments);
    }

    protected void sendNotificationToStoreKeeper(InventoryRequestResponseDTO responseDTO) {
        firebaseService.sendNotification(
                "Requisition Approved",
                String.format("Requisition for %S has been approved", responseDTO.getPurpose()),
                "dashboard",
                Roles.STORE_KEEPER,
                Map.of(
                        "index", "1"
                )
        );
    }

    protected void sendApprovalNotificationToStoreHead(InventoryRequestResponseDTO responseDTO, boolean urgent) {
        try {
            firebaseService.sendNotification(
                    urgent ? "Urgent Requisition for Approval" : "New Requisition for Approval",
                    urgent ? String.format("%s has submitted an urgent requisition for approval", userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName()) : String.format("%s has submitted a new requisition for approval", userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName()),
                    "requisitionformdetails",
                    Roles.STORE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(
                                    responseDTO
                            )
                    )
            );
        } catch (Exception e) {
            log.error("Error sending approval notification to store head: {}", e.getMessage());
        }
    }

    protected void sendConsumptionNotificationToStoreHead(String employeeName, String purpose, String millName) {
        firebaseService.sendNotification(
                "Inventory Consumed",
                String.format("%s has consumed inventory in %s mill for %s", employeeName, millName, purpose),
                "dashboard",
                Roles.STORE_HEAD,
                Map.of(
                        "index", "0"
                )
        );
    }

    protected void sendReceivedGoodsNotificationToStoreHead(String requisitionID, boolean partial) {
        firebaseService.sendNotification(
                "Inventory Received",
                partial ? String.format("Partial inventory has been received for %s", requisitionID) : String.format("Inventory has been completely received for %s", requisitionID),
                "dashboard",
                Roles.STORE_HEAD,
                Map.of(
                        "index", "0"
                )
        );
    }

    protected void sendCancelDeliveryNotification(String requisitionID) {
        firebaseService.sendNotification(
                "Delivery Cancelled",
                String.format("Delivery for requisition %s has been cancelled and reverted to approved state", requisitionID),
                "dashboard",
                Roles.STORE_HEAD,
                Map.of("index", "0")
        );
    }

    protected void sendApprovalNotificationToDeptHead(InventoryRequestResponseDTO responseDTO, boolean urgent) {
        try {
            String millName = userAuthProvider.getUserDetails().getMills().isEmpty() ? "" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName();
            firebaseService.sendNotification(
                    urgent ? "Urgent Requisition For Approval" : "New Requisition for Approval",
                    urgent ? String.format("%s has submitted an urgent requisition for approval for %s", userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), millName) : String.format("%s has submitted a new requisition for approval for %s", userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), millName),
                    "requisitionformdetails",
                    Roles.DEPT_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(
                                    responseDTO
                            )
                    )
            );
        } catch (Exception e) {
            log.error("Error sending Approve notification to dept head: {}", e.getMessage());
        }
    }

    protected void sendSubmitNotificationToDeptHead(InventoryRequestResponseDTO responseDTO, boolean urgent) {
        try {
            String millName = userAuthProvider.getUserDetails().getMills().isEmpty() ? "" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName();
            firebaseService.sendNotification(
                    urgent ? "Urgent Requisition For Approval" : "New Requisition for Approval",
                    urgent ? String.format("%s has submitted an urgent requisition for approval for %s", userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), millName) : String.format("%s has submitted a new requisition for approval for %s", userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), millName),
                    "requisitionformdetails",
                    Roles.DEPT_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(
                                    responseDTO
                            )
                    )
            );
        } catch (Exception e) {
            log.error("Error sending submit notification to dept head: {}", e.getMessage());
        }
    }

    protected void sendSubmitNotificationToStoreKeeper(InventoryRequestResponseDTO responseDTO, boolean urgent) {
        try {
            String millName = userAuthProvider.getUserDetails().getMills().isEmpty() ? "" : millRepo.findById(userAuthProvider.getUserDetails().getMills().get(0)).orElse(Mill.builder().build()).getMillName();
            firebaseService.sendNotification(
                    urgent ? "Urgent Requisition Approved" : "New Requisition Approved",
                    urgent ? String.format("%s has Approved an urgent requisition for %s", userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), millName) : String.format("%s has Approved a new requisition for %s", userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(), millName),
                    "dashboard",
                    Roles.STORE_KEEPER,
                    Map.of("index", "1")
            );
        } catch (Exception e) {
            log.error("Error sending notification to store keeper: {}", e.getMessage());
        }
    }

    /**
     * storeLog
     * <p>
     * Stores a log entry for an inventory request.
     * <p>
     * Logic:
     * - Creates a log entry for the inventory request.
     * - Updates the inventory stock report based on the request type and delivery quantity.
     *
     * @param inventoryRequest    the inventory request to log
     * @param inventoryRequestDTO the DTO containing the delivery details
     * @throws JsonProcessingException if an error occurs while processing JSON
     */
    @Transactional
    protected void storeLog(InventoryRequest inventoryRequest, InventoryRequestDTO inventoryRequestDTO) throws JsonProcessingException {
        Inventory inventory = inventoryRequest.getInventory();
        InventoryLog inventoryLog = InventoryLog.builder()
                .inventoryRequest(inventoryRequest)
                .deliveredQuantity(Objects.requireNonNullElse(inventoryRequestDTO.getDeliveryQuantity(), BigDecimal.ZERO))
                .quantityType(inventoryRequest.getQuantityType())
                .build();
        inventoryLogRepo.save(inventoryLog);

        List<Long> requestMillIds = Objects.requireNonNullElse(inventoryRequest.getMillIds(), List.of());

        // If request has multiple mills, distribute stock equally (as integer values)
        if (requestMillIds.size() > 1) {
            BigDecimal totalQuantity = Objects.requireNonNullElse(inventoryRequestDTO.getDeliveryQuantity(), BigDecimal.ZERO);
            int millCount = requestMillIds.size();
            BigDecimal quantityPerMill = totalQuantity.divide(BigDecimal.valueOf(millCount), 0, java.math.RoundingMode.DOWN);

            for (Long millId : requestMillIds) {
                updateStockForMill(inventory, inventoryRequest, quantityPerMill, millId);
            }
        } else if (requestMillIds.size() == 1) {
            // Single mill, update normally
            updateStockForMill(inventory, inventoryRequest, inventoryRequestDTO.getDeliveryQuantity(), requestMillIds.get(0));
        }
    }

    private void updateStockForMill(Inventory inventory, InventoryRequest inventoryRequest, BigDecimal quantity, Long millId) {
        inventoryStockReportRepo.findByInventoryAndMillIdAndCreatedAtBetweenAndDeletedFalse(
                inventory.getId(),
                millId,
                LocalDate.now().atStartOfDay(),
                LocalDate.now().atTime(23, 59, 59)
        ).ifPresentOrElse(
                inventoryStockReport -> {
                    if (inventoryRequest.getType().equals(InventoryEnums.StockType.USED)) {
                        BigDecimal updatedQuantity = Objects.requireNonNullElse(inventoryStockReport.getIssuedStock(), BigDecimal.ZERO)
                                .add(Objects.requireNonNullElse(quantity, BigDecimal.ZERO));
                        inventoryStockReport.setIssuedStock(updatedQuantity);
                    } else {
                        BigDecimal updatedQuantity = Objects.requireNonNullElse(inventoryStockReport.getReceivedStock(), BigDecimal.ZERO)
                                .add(Objects.requireNonNullElse(quantity, BigDecimal.ZERO));
                        inventoryStockReport.setReceivedStock(updatedQuantity);
                    }
                    inventoryStockReportRepo.save(inventoryStockReport);
                    inventoryStockReportRepo.flush();
                },
                () -> {
                    InventoryStockReport lastInventoryStock = inventoryStockReportRepo.findLastInventoryStock(inventory.getId(), millId)
                            .orElse(InventoryStockReport.builder().build());
                    BigDecimal openingStock = Objects.requireNonNullElse(lastInventoryStock.getOpeningStock(), BigDecimal.ZERO)
                            .add(Objects.requireNonNullElse(lastInventoryStock.getReceivedStock(), BigDecimal.ZERO))
                            .subtract(Objects.requireNonNullElse(lastInventoryStock.getIssuedStock(), BigDecimal.ZERO))
                            .subtract(Objects.requireNonNullElse(lastInventoryStock.getPaltiStock(), BigDecimal.ZERO))
                            .add(Objects.requireNonNullElse(lastInventoryStock.getUnusedStock(), BigDecimal.ZERO))
                            .add(Objects.requireNonNullElse(lastInventoryStock.getExcessStock(), BigDecimal.ZERO));

                    InventoryStockReport inventoryStockReport = InventoryStockReport.builder()
                            .inventory(inventory)
                            .millId(millId)
                            .openingStock(openingStock)
                            .build();

                    if (inventoryRequest.getType().equals(InventoryEnums.StockType.USED)) {
                        BigDecimal updatedQuantity = Objects.requireNonNullElse(inventoryStockReport.getIssuedStock(), BigDecimal.ZERO)
                                .add(Objects.requireNonNullElse(quantity, BigDecimal.ZERO));
                        inventoryStockReport.setIssuedStock(updatedQuantity);
                    } else {
                        BigDecimal updatedQuantity = Objects.requireNonNullElse(inventoryStockReport.getReceivedStock(), BigDecimal.ZERO)
                                .add(Objects.requireNonNullElse(quantity, BigDecimal.ZERO));
                        inventoryStockReport.setReceivedStock(updatedQuantity);
                    }
                    inventoryStockReportRepo.save(inventoryStockReport);
                    inventoryStockReportRepo.flush();
                }
        );
    }

    /**
     * generateRequisitionID
     * <p>
     * Generates a unique requisition ID.
     * <p>
     * Logic:
     * - Combines a prefix, random value, and suffix to create a unique ID.
     * - Ensures the generated ID is not already in use.
     *
     * @param ids the list of existing requisition IDs
     * @return the generated requisition ID
     */
    private String generateRequisitionID(List<String> ids) {
        List<RequisitionIdParameter> idParameterRepoAll = requisitionIdParameterRepo.findAll();
        RequisitionIdParameter idParameter;
        if (idParameterRepoAll.isEmpty()) {
            idParameter = RequisitionIdParameter.builder()
                    .prefix("RI")
                    .suffix(SuffixFiledType.TEXT)
                    .suffixLength(2L)
                    .fieldSeparator(Separator.NONE)
                    .randomValue(SuffixFiledType.NUMBER)
                    .valueLength(4L)
                    .build();
        } else {
            idParameter = idParameterRepoAll.get(0);
        }
        String value;
        if (idParameter.getRandomValue().equals(SuffixFiledType.NUMBER)) {
            value = String.valueOf((int) (Math.random() * Math.pow(10, idParameter.getValueLength())));
        } else if (idParameter.getRandomValue().equals(SuffixFiledType.TEXT)) {
            value = generateRandomString(idParameter.getValueLength());
        } else if (idParameter.getRandomValue().equals(SuffixFiledType.DATE)) {
            value = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        } else if (idParameter.getRandomValue().equals(SuffixFiledType.DATE_TIME)) {
            value = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        } else {
            value = String.valueOf(LocalDateTime.now().atZone(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli());
        }

        String suffix;
        if (idParameter.getSuffix().equals(SuffixFiledType.DATE_TIME)) {
            suffix = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        } else if (idParameter.getSuffix().equals(SuffixFiledType.DATE)) {
            suffix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        } else if (idParameter.getSuffix().equals(SuffixFiledType.NUMBER)) {
            String sequenceValue = nextSequentialNumerical(idParameter.getLastSuffixSequence(), idParameter.getSuffixLength(), idParameter.getUpdatedAt());
            suffix = sequenceValue.substring((int) (sequenceValue.length() + 1 - idParameter.getSuffixLength()));
        } else if (idParameter.getSuffix().equals(SuffixFiledType.TEXT)) {
            suffix = nextSequentialAlphabetisation(idParameter.getLastSuffixSequence(), idParameter.getSuffixLength(), idParameter.getUpdatedAt());
        } else {
            suffix = String.valueOf(LocalDateTime.now().atZone(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli());
        }

        String requisitionId = idParameter.getPrefix() + idParameter.getFieldSeparator().getValue() + value + idParameter.getFieldSeparator().getValue() + suffix;

        if (ids.contains(requisitionId)) {
            return generateRequisitionID(ids);
        } else {
            idParameter.setLastSuffixSequence(suffix);
            requisitionIdParameterRepo.save(idParameter);
            return requisitionId;
        }
    }

    /**
     * nextSequentialNumerical
     * <p>
     * Generates the next sequential numerical value.
     * <p>
     * Logic:
     * - Increments the last sequence or starts from zero if not available.
     * - Resets the sequence if the last update date is not today.
     *
     * @param lastSuffixSequence the last suffix sequence
     * @param length             the length of the sequence
     * @param lastUpdatedAt      the last update date
     * @return the next sequential numerical value
     */
    private String nextSequentialNumerical(String lastSuffixSequence, Long length, LocalDateTime lastUpdatedAt) {
        if (!lastUpdatedAt.toLocalDate().isEqual(LocalDate.now())) {
            lastSuffixSequence = null;
        }
        if (!StringUtils.hasLength(lastSuffixSequence)) {
            return String.format("%0" + length + "d", 0);
        } else {
            Long nextValue = Long.parseLong(lastSuffixSequence) + 1;
            if (nextValue.toString().length() >= length) {
                return nextValue.toString().substring(nextValue.toString().length() - Math.toIntExact(length));
            } else {
                return String.format("%0" + length + "d", nextValue);
            }
        }
    }

    /**
     * nextSequentialAlphabetisation
     * <p>
     * Generates the next sequential alphabetic value.
     * <p>
     * Logic:
     * - Increments the last sequence or starts from "A" if not available.
     * - Resets the sequence if the last update date is not today.
     *
     * @param lastSuffixSequence the last suffix sequence
     * @param length             the length of the sequence
     * @param lastUpdatedAt      the last update date
     * @return the next sequential alphabetic value
     */
    private String nextSequentialAlphabetisation(String lastSuffixSequence, Long length, LocalDateTime lastUpdatedAt) {
        if (lastUpdatedAt == null) {
            lastUpdatedAt = LocalDateTime.now();
        }
        if (!lastUpdatedAt.toLocalDate().isEqual(LocalDate.now())) {
            lastSuffixSequence = null;
        }

        if (lastSuffixSequence == null || lastSuffixSequence.isEmpty()) {
            return "A".repeat(Math.toIntExact(length));
        }
        char[] chars = lastSuffixSequence.toCharArray();
        int i = chars.length - 1;
        while (i >= 0) {
            if (chars[i] < 'Z') {
                chars[i]++;
                break;
            } else {
                chars[i] = 'A';
                i--;
            }
        }
        if (i == -1) {
            char[] newChars = new char[chars.length + 1];
            newChars[0] = 'A';
            System.arraycopy(chars, 0, newChars, 1, chars.length);
            chars = newChars;
        }
        String result = new String(chars);
        if (result.length() > length) {
            return result.substring(0, Math.toIntExact(length));
        } else if (result.length() < length) {
            return "A".repeat((int) (length - result.length())) + result;
        }
        return result;
    }

}
