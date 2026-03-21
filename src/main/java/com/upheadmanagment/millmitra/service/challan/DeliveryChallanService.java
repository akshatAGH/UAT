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
import com.upheadmanagment.millmitra.entity.sauda.sales.DirectSaudaProduct;
import com.upheadmanagment.millmitra.entity.sauda.sales.PurchaseOrderInformation;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.enums.sales.DispatchStatus;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.challan.ChallanItemRepo;
import com.upheadmanagment.millmitra.repository.challan.DeliveryChallanRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.OpenSalesSaudaRepo;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.service.BaseService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryChallanService extends BaseService {

    private final DeliveryChallanRepo deliveryChallanRepo;
    private final ChallanItemRepo challanItemRepo;
    private final OpenSalesSaudaRepo openSalesSaudaRepo;
    @Value("${mill_mitra.open_sauda.accessibility.enabled}")
    private boolean openSaudaAccessibilityEnabled;

    @Transactional
    public DeliveryChallanDTO createChallan(DeliveryChallanDTO dto) {
        DeliveryChallan challan = new DeliveryChallan();
        challan.setSaudaId(dto.getSaudaId());
        challan.setSaudaNumber(null);
        challan.setMillId(dto.getMillId());
        challan.setChallanDate(dto.getChallanDate() != null ? dto.getChallanDate() : LocalDateTime.now());
        challan.setTotalQuantity(dto.getTotalQuantity());
        challan.setGlobalQuantity(dto.getGlobalQuantity());
        challan.setStatus(DispatchStatus.PENDING);
        challan.setNotifiedToDispatcher(false);
        challan.setRemarks(dto.getRemarks());


        // Generate Challan Number
        long count = deliveryChallanRepo.count();
        String year = String.valueOf(Year.now().getValue());
        String sequence = String.format("%06d", count + 1);
        challan.setChallanNumber("DC-" + year + "-" + sequence);

        final DeliveryChallan savedChallan = deliveryChallanRepo.save(challan);

        if (dto.getItems() != null && !dto.getItems().isEmpty()) {

            // ── Is this an open sauda? ────────────────────────────────────────────────
            boolean isOpenSauda = openSalesSaudaRepo
                    .findByPurchaseOrderInformationIdAndDeletedFalse(dto.getSaudaId())
                    .isPresent();

            // Load PO once (needed only for creating new products on an open sauda)
            PurchaseOrderInformation poi = isOpenSauda
                    ? purchaseOrderInformationRepo.findByIdAndDeletedFalse(dto.getSaudaId()).orElse(null)
                    : null;

            // ── Pre-fetch existing DirectSaudaProducts (null saudaItemIds excluded) ──
            Map<Long, DirectSaudaProduct> existingProducts = directSaudaProductRepo.findAllById(
                    dto.getItems().stream()
                            .map(ChallanItemDTO::getSaudaItemId)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toList())
            ).stream().collect(Collectors.toMap(DirectSaudaProduct::getId, p -> p));

            // ── Build ChallanItem list ────────────────────────────────────────────────
            List<ChallanItem> items = new ArrayList<>();
            for (ChallanItemDTO itemDto : dto.getItems()) {
                DirectSaudaProduct saudaProduct;

                if (itemDto.getSaudaItemId() == null) {
                    // ── Open-sauda branch: dynamically add the product to the sauda ──
                    if (!isOpenSauda || poi == null) {
                        log.warn("saudaItemId is null but sauda {} is not an open sauda – item skipped (productId={})",
                                dto.getSaudaId(), itemDto.getProductId());
                        continue;
                    }
                    saudaProduct = createNewDirectSaudaProduct(poi, itemDto);
                } else {
                    saudaProduct = existingProducts.get(itemDto.getSaudaItemId());
                    if (saudaProduct == null) {
                        log.warn("DirectSaudaProduct not found for saudaItemId: {}", itemDto.getSaudaItemId());
                        continue;
                    }
                }

                ChallanItem item = new ChallanItem();
                item.setDeliveryChallan(savedChallan);
                item.setSaudaItemId(saudaProduct.getId());
                item.setUnitPrice(saudaProduct.getUnitPricePerQuintal());
                // Resolve product display name from bag-mapping
                productBagMappingRepo.findByIdAndDeletedFalse(saudaProduct.getProductId())
                        .or(() -> productBagMappingRepo.findById(saudaProduct.getProductId()))
                        .ifPresent(mapping -> item.setProductName(
                                mapping.getProduct().getProductName() + " "
                                        + BigDecimalFormat.format(BigDecimal.valueOf(mapping.getBagWeight())) + " "
                                        + massagesUtil.languageProcess("global.weight.name", null)));
                item.setQuantityToDispatch(itemDto.getQuantityToDispatch());
                item.setActualDeliveredQuantity(BigDecimal.ZERO);
                items.add(item);
            }

            challanItemRepo.saveAll(items);
        }

        return mapToDTO(savedChallan, null);
    }

    /**
     * Creates and persists a new {@link DirectSaudaProduct} on the given open sauda's
     * {@link PurchaseOrderInformation}.  The product type (BAG / QUINTAL) is resolved
     * from {@link ProductBagMapping#getBagWeight()}: a weight &gt; 0 means BAG.
     */
    private DirectSaudaProduct createNewDirectSaudaProduct(PurchaseOrderInformation poi,
                                                            ChallanItemDTO itemDto) {
        double bagWeight = productBagMappingRepo.findById(itemDto.getProductId())
                .map(ProductBagMapping::getBagWeight)
                .orElse(0.0);
        boolean isBag = bagWeight > 0;

        DirectSaudaProduct dsp = DirectSaudaProduct.builder()
                .purchaseOrderInformationId(poi)
                .productId(itemDto.getProductId())
                .unitPricePerQuintal(itemDto.getUnitPrice())
                .type(isBag ? "BAG" : "QUINTAL")
                .productQuantityPerBag(isBag ? itemDto.getQuantityToDispatch() : null)
                .productQuantityPerQuintal(!isBag ? itemDto.getQuantityToDispatch() : null)
                .freightAmount(BigDecimal.ZERO)
                .additionalAmount(BigDecimal.ZERO)
                .build();

        DirectSaudaProduct saved = directSaudaProductRepo.save(dsp);
        log.info("Open sauda {}: created new DirectSaudaProduct id={} for productId={}",
                poi.getId(), saved.getId(), itemDto.getProductId());
        return saved;
    }


    public DeliveryChallanDTO getChallan(Long id) throws EntityNotFoundException {
        DeliveryChallan challan = deliveryChallanRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Delivery Challan not found with id: " + id));
        PurchaseOrderInformation purchaseOrderInformation = purchaseOrderInformationRepo.findByIdAndDeletedFalse(challan.getSaudaId()).orElse(null);
        return mapToDTO(challan, purchaseOrderInformation);
    }

    public List<DeliveryChallanDTO> getAllChallans(LocalDateTime requestDate, String query) {
        LocalDateTime start = requestDate.toLocalDate().atStartOfDay();
        LocalDateTime end   = requestDate.toLocalDate().atTime(LocalTime.MAX);

        List<DeliveryChallan> challans = (query != null && !query.isBlank())
                ? deliveryChallanRepo.searchByQueryAndDateRange(query, start, end)
                : new ArrayList<>(deliveryChallanRepo.findAllByCreatedAtBetweenAndDeletedFalse(start, end));

        return challans.stream().map(challan -> {
            PurchaseOrderInformation poi = purchaseOrderInformationRepo
                    .findByIdAndDeletedFalse(challan.getSaudaId()).orElse(null);
            return mapToDTO(challan, poi);
        }).collect(Collectors.toList());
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
            response.setItems(new ArrayList<>());
        }

        items.forEach(item -> {
            ChallanItemDTO itemDTO = modelMapper.map(item, ChallanItemDTO.class);
            DirectSaudaProduct saudaProduct = directSaudaProductRepo.findById(item.getSaudaItemId()).orElse(null);
            if (saudaProduct != null) {
                itemDTO.setUnitPrice(saudaProduct.getUnitPricePerQuintal());
                // Try to find product bag mapping (including deleted ones as fallback)
                productBagMappingRepo.findByIdAndDeletedFalse(saudaProduct.getProductId())
                        .or(() -> productBagMappingRepo.findById(saudaProduct.getProductId()))
                        .ifPresentOrElse(
                                productBagMapping ->
                                        itemDTO.setProductName(productBagMapping.getProduct().getProductName() + " " + BigDecimalFormat.format(BigDecimal.valueOf(productBagMapping.getBagWeight())) + " " + massagesUtil.languageProcess("global.weight.name", null)),
                                () -> log.warn("ProductBagMapping not found for productId: {} (saudaItemId: {})", saudaProduct.getProductId(), item.getSaudaItemId())
                        );
            } else {
                log.warn("DirectSaudaProduct not found for saudaItemId: {}", item.getSaudaItemId());
            }
            // Fallback to productName from ChallanItem entity if not set from product mapping
            if (itemDTO.getProductName() == null && item.getProductName() != null) {
                itemDTO.setProductName(item.getProductName());
            }
            response.getItems().add(itemDTO);
        });

        if (purchaseOrderInformation != null) {
            productSaudaResponseRepo.findById(purchaseOrderInformation.getProductSaudaResponseId()).ifPresent(
                    saudaResponse -> response.setSaudaNumber(saudaResponse.getProductSaudaId())
            );
            PurchaseOrderInformationDTO poForm = super.mapFromDirectDispatchEntity(purchaseOrderInformation);
            openSalesSaudaRepo.findByPurchaseOrderInformationIdAndDeletedFalse(purchaseOrderInformation.getId())
                    .ifPresent(openSalesSauda -> {
                        poForm.setOpenSauda(true);
                        poForm.setTotalQuantity(openSalesSauda.getTotalQuantity());
                    });
            response.setPurchaseOrderInformation(poForm);

        }

        return response;
    }
}
