/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.InventoryLogDTO;
import com.upheadmanagment.millmitra.dto.records.GroupedInventoryLogRecord;
import com.upheadmanagment.millmitra.entity.Inventory;
import com.upheadmanagment.millmitra.entity.InventoryLog;
import com.upheadmanagment.millmitra.enums.InventoryEnums;
import com.upheadmanagment.millmitra.repository.InventoryLogRepo;
import com.upheadmanagment.millmitra.repository.InventoryRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
public class InventoryService {
    @Autowired @Lazy
    private InventoryRepo inventoryRepo;
    @Autowired @Lazy
    private InventoryLogRepo inventoryLogRepo;
    @Autowired
    private ModelMapper modelMapper;

    private String generateUniqueGroupId() {
        String randomString;
        do {
            randomString = UUID.randomUUID().toString();
        } while (inventoryLogRepo.existsByGroupId(randomString));
        return randomString;
    }

    public InventoryLogDTO createInventoryLog(InventoryLogDTO inventoryLogDTO) {
        String stockKeepingUnit = inventoryLogDTO.getInventory().getStockKeepingUnit();

        Inventory inventory = inventoryRepo.findByStockKeepingUnitAndDeletedFalse(stockKeepingUnit)
                .orElseGet(() -> {
                    Inventory newInventory = Inventory.builder()
                            .name(inventoryLogDTO.getInventory().getName())
                            .stockKeepingUnit(stockKeepingUnit)
                            .stock(inventoryLogDTO.getInventory().getStock())
                            .build();
                    return inventoryRepo.save(newInventory);
                });

        InventoryLog inventoryLog = InventoryLog.builder()
                .type(InventoryEnums.StockType.BUY)
                .groupId(generateUniqueGroupId())
                .status(InventoryEnums.ApprovalStatus.PENDING)
                .quantity(BigDecimal.ZERO)
                .stockKeepingUnit(inventory.getStockKeepingUnit())
                .build();

        inventoryLogRepo.save(inventoryLog);

        return modelMapper.map(inventoryLog, InventoryLogDTO.class);
    }

    public InventoryLogDTO approveInventoryLog(String groupId) {
        InventoryLog inventoryLog = inventoryLogRepo.findByGroupId(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Inventory log not found"));
        Inventory inventory = inventoryRepo.findByStockKeepingUnitAndDeletedFalse(inventoryLog.getStockKeepingUnit())
                .orElseThrow(() -> new IllegalArgumentException("Inventory not found"));

        if(inventoryLog.getType() == InventoryEnums.StockType.USED) {
            throw new IllegalArgumentException("Inventory log cannot be approved as it is used");
        }

        if (inventoryLog.getStatus() == InventoryEnums.ApprovalStatus.APPROVED) {
            throw new IllegalArgumentException("Inventory log already approved");
        }

        inventoryLog.setStatus(InventoryEnums.ApprovalStatus.APPROVED);
        inventoryLog.setQuantity(inventoryLog.getQuantity().add(inventory.getStock()));
        inventoryLogRepo.save(inventoryLog);

        return modelMapper.map(inventoryLog, InventoryLogDTO.class);
    }

    public InventoryLogDTO rejectInventoryLog(String groupId) {
        InventoryLog inventoryLog = inventoryLogRepo.findByGroupId(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Inventory log not found"));

        if(inventoryLog.getStatus() == InventoryEnums.ApprovalStatus.REJECTED) {
            throw new IllegalArgumentException("Inventory log already rejected");
        }

        inventoryLog.setStatus(InventoryEnums.ApprovalStatus.REJECTED);
        inventoryLogRepo.save(inventoryLog);

        return modelMapper.map(inventoryLog, InventoryLogDTO.class);
    }

    public List<GroupedInventoryLogRecord> getLogsGroupedByDate() {
        List<InventoryLog> logs = inventoryLogRepo.findAll();

        return logs.stream()
                .collect(Collectors.groupingBy(log -> log.getCreatedAt().toLocalDate()))
                .entrySet().stream()
                .map(entry -> new GroupedInventoryLogRecord(
                        entry.getKey().format(DateTimeFormatter.ISO_DATE),
                        entry.getValue().stream()
                                .map(log -> new GroupedInventoryLogRecord.Log(
                                        log.getGroupId(),
                                        new GroupedInventoryLogRecord.Inventory(
                                                log.getInventory().getName(),
                                                log.getInventory().getStockKeepingUnit()
                                        ),
                                        log.getQuantity()
                                ))
                                .toList()
                ))
                .toList();
    }

    public InventoryLogDTO getLogByDate(LocalDate date) {
        InventoryLog inventoryLog = inventoryLogRepo.findByCreatedAt(date)
                .orElseThrow(() -> new IllegalArgumentException("Inventory log not found for this date"));

        return modelMapper.map(inventoryLog, InventoryLogDTO.class);
    }
}
