/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.BaseDTO;
import com.upheadmanagment.millmitra.dto.InventoryRequestDTO;
import com.upheadmanagment.millmitra.dto.InventoryRequestResponseDTO;
import com.upheadmanagment.millmitra.entity.Inventory;
import com.upheadmanagment.millmitra.entity.InventoryLog;
import com.upheadmanagment.millmitra.entity.InventoryRequest;
import com.upheadmanagment.millmitra.enums.InventoryEnums;
import com.upheadmanagment.millmitra.repository.InventoryLogRepo;
import com.upheadmanagment.millmitra.repository.InventoryRepo;
import com.upheadmanagment.millmitra.repository.InventoryRequestRepo;
import com.upheadmanagment.millmitra.repository.MillRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InventoryActionService {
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
    private InventoryService inventoryService;
    @Autowired
    private MillService millService;
    @Autowired
    private MillRepo millRepo;

    // raise request
    public InventoryRequestResponseDTO createInventoryRequest(List<InventoryRequestDTO> inventoryRequestDTO,
                                                              InventoryEnums.ApprovalStatus status,
                                                              List<Long> millIds,
                                                              boolean urgent,
                                                              String purpose) {
        String requisitionID = generateRequisitionID();
        List<InventoryRequest> inventoryRequest = inventoryRequestRepo.saveAllAndFlush(
                inventoryRequestDTO.stream().filter(
                        e -> inventoryRepo.existsByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit())
                ).map(e -> {
                    InventoryRequest request = modelMapper.map(e, InventoryRequest.class);
                    Inventory inventory = inventoryRepo.findByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit()).get();
                    request.setInventory(inventory);
                    request.setRequisitionID(requisitionID);
                    request.setRequestStatus(status);
                    request.setType(InventoryEnums.StockType.BUY);
                    request.setMillIds(millIds);
                    request.setUrgent(urgent);
                    request.setPurpose(purpose);
                    return request;
                }).toList());
        return this.mapInInventoryGroupRequest(inventoryRequest, requisitionID, inventoryRequest.get(0).getType(), inventoryRequest.get(0).getRequestStatus());
    }

    // process draft
    public void processDraft(List<InventoryRequestDTO> inventoryRequestDTO, String requisitionID,
                             List<Long> millIds,
                             boolean urgent,
                             String purpose) {
        List<Long> keepIds = inventoryRequestRepo.saveAllAndFlush(
                inventoryRequestDTO.stream().filter(
                                e -> inventoryRepo.existsByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit()))
                        .map(e -> {
                            InventoryRequest request = modelMapper.map(e, InventoryRequest.class);
                            Inventory inventory = inventoryRepo.findByStockKeepingUnitAndDeletedFalse(e.getStockKeepingUnit()).get();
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
                            return request;
                        }).toList()).stream().map(InventoryRequest::getId).toList();
        inventoryRequestRepo.deleteAll(inventoryRequestRepo.findAllByRequisitionIDAndIdsNotIn(requisitionID, keepIds));
    }

    // get all request base on date
    public List<InventoryRequestResponseDTO> getAllInventoryRequestResponseByDate(LocalDateTime requestDate) {
        if (requestDate == null) {
            requestDate = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        } else {
            requestDate = requestDate.withHour(0).withMinute(0).withSecond(0);
        }
        LocalDateTime endDate = requestDate.plusDays(1);

        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetween(requestDate, endDate);

        Map<String, List<InventoryRequest>> groupedRequests = inventoryRequests.stream()
                .collect(Collectors.groupingBy(InventoryRequest::getRequisitionID));

        return groupedRequests.entrySet().stream().map(entry -> {
            List<InventoryRequest> requests = entry.getValue();
            InventoryEnums.StockType type = requests.get(0).getType();
            InventoryEnums.ApprovalStatus status = requests.get(0).getRequestStatus();
            return mapInInventoryGroupRequest(requests, entry.getKey(), type, status);
        }).collect(Collectors.toList());
    }

    // get all requests that on accept or delivered
    public List<InventoryRequestResponseDTO> getAllInventoryRequestResponseByDateAccept(LocalDateTime requestDate) {
        if (requestDate == null) {
            requestDate = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        } else {
            requestDate = requestDate.withHour(0).withMinute(0).withSecond(0);
        }
        LocalDateTime endDate = requestDate.plusDays(1);

        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetweenAndRequestStatusIn(requestDate, endDate, List.of(
                InventoryEnums.ApprovalStatus.DH_APPROVED, InventoryEnums.ApprovalStatus.DELIVERED, InventoryEnums.ApprovalStatus.DELIVERED, InventoryEnums.ApprovalStatus.PARTIAL_DELIVERED
        ));

        Map<String, List<InventoryRequest>> groupedRequests = inventoryRequests.stream()
                .collect(Collectors.groupingBy(InventoryRequest::getRequisitionID));

        return groupedRequests.entrySet().stream().map(entry -> {
            List<InventoryRequest> requests = entry.getValue();
            InventoryEnums.StockType type = requests.get(0).getType();
            InventoryEnums.ApprovalStatus status = requests.get(0).getRequestStatus();
            return mapInInventoryGroupRequest(requests, entry.getKey(), type, status);
        }).collect(Collectors.toList());
    }

    // get all requests for store head
    public List<InventoryRequestResponseDTO> getAllInventoryRequestResponseByDatePending(LocalDateTime requestDate) {
        if (requestDate == null) {
            requestDate = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        } else {
            requestDate = requestDate.withHour(0).withMinute(0).withSecond(0);
        }
        LocalDateTime endDate = requestDate.plusDays(1);

        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetweenAndRequestStatusIn(requestDate, endDate, List.of(InventoryEnums.ApprovalStatus.PENDING));

        log.info("inventoryRequests: {}", inventoryRequests);
        Map<String, List<InventoryRequest>> groupedRequests = inventoryRequests.stream()
                .collect(Collectors.groupingBy(InventoryRequest::getRequisitionID));

        return groupedRequests.entrySet().stream().map(entry -> {
            List<InventoryRequest> requests = entry.getValue();
            InventoryEnums.StockType type = requests.get(0).getType();
            InventoryEnums.ApprovalStatus status = requests.get(0).getRequestStatus();
            return mapInInventoryGroupRequest(requests, entry.getKey(), type, status);
        }).collect(Collectors.toList());
    }

    // get all requests for dept head
    public List<InventoryRequestResponseDTO> getAllInventoryRequestResponseByDateSH_Approve(LocalDateTime requestDate) {
        if (requestDate == null) {
            requestDate = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        } else {
            requestDate = requestDate.withHour(0).withMinute(0).withSecond(0);
        }
        LocalDateTime endDate = requestDate.plusDays(1);

        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByCreatedAtBetweenAndRequestStatusIn(requestDate, endDate, List.of(InventoryEnums.ApprovalStatus.SH_APPROVED));

        Map<String, List<InventoryRequest>> groupedRequests = inventoryRequests.stream()
                .collect(Collectors.groupingBy(InventoryRequest::getRequisitionID));

        return groupedRequests.entrySet().stream().map(entry -> {
            List<InventoryRequest> requests = entry.getValue();
            InventoryEnums.StockType type = requests.get(0).getType();
            InventoryEnums.ApprovalStatus status = requests.get(0).getRequestStatus();
            return mapInInventoryGroupRequest(requests, entry.getKey(), type, status);
        }).collect(Collectors.toList());
    }

    // Approve by store head
    @Transactional
    public InventoryRequestResponseDTO approveByStoreHead(String requisitionID) {
        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByRequisitionID(requisitionID).stream().peek(e -> {
            e.setRequestStatus(InventoryEnums.ApprovalStatus.SH_APPROVED);
        }).collect(Collectors.toList());
        log.info("inventoryRequests: {}", inventoryRequests);
        inventoryRequestRepo.updateRequestStatusByRequisitionID(InventoryEnums.ApprovalStatus.SH_APPROVED, requisitionID);
        return mapInInventoryGroupRequest(inventoryRequests, requisitionID, inventoryRequests.get(0).getType(), inventoryRequests.get(0).getRequestStatus());
    }

    // edit request by store head & dept head
    @Transactional
    public InventoryRequestResponseDTO editByRequest(List<InventoryRequestDTO> inventoryRequestDTO) {
        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllById(
                        inventoryRequestDTO.stream().map(BaseDTO::getId).distinct().toList())
                .stream()
                .peek(e -> {
                    InventoryRequestDTO matchingDTO = inventoryRequestDTO.stream()
                            .filter(s -> s.getId().equals(e.getId()))
                            .findFirst()
                            .orElse(null);

                    e.setQuantity(matchingDTO != null ? matchingDTO.getQuantity() : null);
                })
                .collect(Collectors.toList());
        inventoryRequestRepo.saveAllAndFlush(inventoryRequests);
        return mapInInventoryGroupRequest(inventoryRequests, inventoryRequests.get(0).getRequisitionID(),
                inventoryRequests.get(0).getType(), inventoryRequests.get(0).getRequestStatus());
    }

    // Approve by Dept head
    @Transactional
    public InventoryRequestResponseDTO approveByDeptHead(String requisitionID) {
        List<InventoryRequest> inventoryRequests = inventoryRequestRepo.findAllByRequisitionID(requisitionID);
        inventoryRequests.forEach(inventoryRequest -> {
            inventoryRequest.setRequestStatus(InventoryEnums.ApprovalStatus.DH_APPROVED);
        });
//        inventoryRequestRepo.saveAllAndFlush(inventoryRequests);
        inventoryRequestRepo.updateRequestStatusByRequisitionID(InventoryEnums.ApprovalStatus.DH_APPROVED, requisitionID);
        return mapInInventoryGroupRequest(inventoryRequests, requisitionID, inventoryRequests.get(0).getType(), inventoryRequests.get(0).getRequestStatus());
    }

    // partial delivery or full delivery //TODO: Test Required also controller pending
    public InventoryRequestResponseDTO updateDelivery(InventoryRequestResponseDTO inventoryRequestResponseDTO, InventoryEnums.ApprovalStatus status) {
        List<InventoryRequest> inventoryRequests = inventoryRequestResponseDTO.getInventoryList().stream().filter(e -> inventoryRequestRepo.existsById(e.getId())).map(
                e -> {
                    InventoryRequest inventoryRequest = inventoryRequestRepo.findById(e.getId()).orElse(null);
                    assert inventoryRequest != null;
                    inventoryRequest.setRequestStatus(status);
                    storeLog(inventoryRequest, e);
                    return inventoryRequest;
                }).toList();
        inventoryRequestRepo.saveAllAndFlush(inventoryRequests);
        return mapInInventoryGroupRequest(inventoryRequests, inventoryRequests.get(0).getRequisitionID(), inventoryRequests.get(0).getType(), inventoryRequests.get(0).getRequestStatus());
    }

    protected void storeLog(InventoryRequest inventoryRequest, InventoryRequestDTO inventoryRequestDTO) {
        Inventory inventory = inventoryRequest.getInventory();
        InventoryLog inventoryLog = InventoryLog.builder()
                .inventoryRequest(inventoryRequest)
                .deliveredQuantity(inventoryRequestDTO.getDeliveryQuantity())
                .quantityType(inventoryRequestDTO.getQuantityType())
                .build();
        inventoryLogRepo.saveAndFlush(inventoryLog);
        inventory.setStockQuantity(inventory.getStockQuantity().add(inventoryRequestDTO.getDeliveryQuantity()));
        inventoryRepo.saveAndFlush(inventory);
        inventoryRequest.setQuantity(inventoryRequest.getQuantity().subtract(inventoryRequestDTO.getDeliveryQuantity()));
    }

    //Mapper functions.
    private InventoryRequestDTO mapFromInventoryRequest(InventoryRequest inventoryRequest) {
        InventoryRequestDTO inventoryRequestDTO = modelMapper.map(inventoryRequest, InventoryRequestDTO.class);
        inventoryRequestDTO.setInventory(inventoryService.mapFromInventoryEntity(inventoryRequest.getInventory()));
        List<InventoryLog> logList = inventoryLogRepo.findAllByInventoryRequest(inventoryRequest);
        BigDecimal deliveredQuantity = logList.stream().map(InventoryLog::getDeliveredQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        inventoryRequestDTO.setDeliveryQuantity(deliveredQuantity);
        return inventoryRequestDTO;
    }

    private InventoryRequestResponseDTO mapInInventoryGroupRequest(List<InventoryRequest> inventoryRequests,
                                                                   String requisitionID,
                                                                   InventoryEnums.StockType type,
                                                                   InventoryEnums.ApprovalStatus status) {
        LocalDateTime latestCreatedAt = inventoryRequestRepo.findLatestCreatedAtBasedOnRequisitionID(requisitionID);
        InventoryRequestResponseDTO inventoryRequestResponseDTO = InventoryRequestResponseDTO.builder().build();
        inventoryRequestResponseDTO.setLatestTimeStamp(latestCreatedAt != null ? latestCreatedAt : LocalDateTime.now());
        inventoryRequestResponseDTO.setRequisitionID(requisitionID);
        inventoryRequestResponseDTO.setType(type);
        inventoryRequestResponseDTO.setRequestStatus(status);
        inventoryRequestResponseDTO.setPurpose(inventoryRequests.isEmpty() ? null : inventoryRequests.get(0).getPurpose());
        inventoryRequestResponseDTO.setUrgent(!inventoryRequests.isEmpty() && inventoryRequests.get(0).isUrgent());
        inventoryRequestResponseDTO.setMills(inventoryRequests.isEmpty() ? null : inventoryRequests.get(0).getMillIds().stream().map(e -> millService.mapFromEntity(millRepo.findById(e).orElse(null))).toList());
        inventoryRequestResponseDTO.setInventoryList(inventoryRequests.stream().map(this::mapFromInventoryRequest).peek(inventoryRequest -> {
            inventoryRequest.setStatus(null);
            inventoryRequest.setType(null);
            inventoryRequest.setRequisitionID(null);
        }).toList());
        return inventoryRequestResponseDTO;
    }

    private String generateRequisitionID() {
        String randomString;
        do {
            randomString = UUID.randomUUID().toString();
        } while (inventoryRequestRepo.existsByRequisitionID(randomString));
        return randomString;
    }
}
