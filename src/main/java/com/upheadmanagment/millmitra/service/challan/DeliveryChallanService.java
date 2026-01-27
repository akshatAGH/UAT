/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.challan;

import com.upheadmanagment.millmitra.dto.request_response.challan.ChallanItemDTO;
import com.upheadmanagment.millmitra.dto.request_response.challan.DeliveryChallanDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.PurchaseOrderInformationDTO;
import com.upheadmanagment.millmitra.entity.challan.ChallanItem;
import com.upheadmanagment.millmitra.entity.challan.DeliveryChallan;
import com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.challan.ChallanItemRepo;
import com.upheadmanagment.millmitra.repository.challan.DeliveryChallanRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Year;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryChallanService extends BaseService {

    private final DeliveryChallanRepo deliveryChallanRepo;
    private final ChallanItemRepo challanItemRepo;
    
    @Transactional
    public DeliveryChallanDTO createChallan(DeliveryChallanDTO dto) {
        DeliveryChallan challan = new DeliveryChallan();
        challan.setSaudaId(dto.getSaudaId());
        challan.setSaudaNumber(dto.getSaudaNumber());
        challan.setMillId(dto.getMillId());
        challan.setChallanDate(dto.getChallanDate() != null ? dto.getChallanDate() : LocalDateTime.now());
        challan.setTotalQuantity(dto.getTotalQuantity());
        challan.setGlobalQuantity(dto.getGlobalQuantity());
        challan.setStatus(DispatchStatus.PENDING);
        challan.setNotifiedToDispatcher(false);

        // Generate Challan Number
        long count = deliveryChallanRepo.count();
        String year = String.valueOf(Year.now().getValue());
        String sequence = String.format("%06d", count + 1);
        challan.setChallanNumber("DC-" + year + "-" + sequence);

        final DeliveryChallan savedChallan = deliveryChallanRepo.save(challan);

        if (dto.getItems() != null) {
            List<ChallanItem> items = dto.getItems().stream().map(itemDto -> {
                ChallanItem item = new ChallanItem();
                item.setDeliveryChallan(savedChallan);
                item.setSaudaItemId(itemDto.getSaudaItemId());
                item.setProductName(itemDto.getProductName());
                item.setUnitPrice(itemDto.getUnitPrice());
                item.setQuantityToDispatch(itemDto.getQuantityToDispatch());
                item.setActualDeliveredQuantity(itemDto.getActualDeliveredQuantity());
                return item;
            }).collect(Collectors.toList());
            challanItemRepo.saveAll(items);
        }

        return mapToDTO(savedChallan, null);
    }

    public DeliveryChallanDTO getChallan(Long id) throws EntityNotFoundException {
        DeliveryChallan challan = deliveryChallanRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Delivery Challan not found with id: " + id));
        PurchaseOrderInformation purchaseOrderInformation = purchaseOrderInformationRepo.findByIdAndDeletedFalse(challan.getSaudaId()).orElse(null);
        return mapToDTO(challan, purchaseOrderInformation);
    }

    public List<DeliveryChallanDTO> getAllChallans(LocalDateTime requestDate) {
        return deliveryChallanRepo.findAllByCreatedAtBetweenAndDeletedFalse(requestDate.toLocalDate().atStartOfDay(), requestDate.toLocalDate().atTime(LocalTime.MAX))
                .stream().map(challan -> {
                    PurchaseOrderInformation purchaseOrderInformation = purchaseOrderInformationRepo.findByIdAndDeletedFalse(challan.getSaudaId()).orElse(null);
                    return mapToDTO(challan, purchaseOrderInformation);
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public DeliveryChallanDTO notifyDispatcher(Long id) throws EntityNotFoundException {
        DeliveryChallan challan = deliveryChallanRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Delivery Challan not found with id: " + id));
        challan.setNotifiedToDispatcher(true);
        challan.setDispatcherNotifiedAt(LocalDateTime.now());
        // Logic to send actual notification (e.g. Firebase) can be added here
        return mapToDTO(deliveryChallanRepo.save(challan), null);
    }

    private DeliveryChallanDTO mapToDTO(DeliveryChallan challan, PurchaseOrderInformation purchaseOrderInformation) {
        List<ChallanItem> items = challanItemRepo.findByDeliveryChallanId(challan.getId());
        DeliveryChallanDTO response = modelMapper.map(challan, DeliveryChallanDTO.class);

        if (response.getItems() == null) {
            response.setItems(new java.util.ArrayList<>());
        }

        items.forEach(item -> {
            ChallanItemDTO itemDTO = modelMapper.map(item, ChallanItemDTO.class);
            response.getItems().add(itemDTO);
        });

        if (purchaseOrderInformation != null) {
            response.setPurchaseOrderInformation(modelMapper.map(purchaseOrderInformation, PurchaseOrderInformationDTO.class));
        }

        return response;
    }
}
