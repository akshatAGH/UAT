/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ExMillPriceBookDTO;
import com.upheadmanagment.millmitra.dto.records.ExMillPriceDetails;
import com.upheadmanagment.millmitra.dto.records.ExMillPriceFormat;
import com.upheadmanagment.millmitra.dto.records.ResponseWithLastUpdate;
import com.upheadmanagment.millmitra.entity.ExMillPrice;
import com.upheadmanagment.millmitra.entity.Mill;
import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.enums.Language;
import com.upheadmanagment.millmitra.enums.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.ExMillPriceRepo;
import com.upheadmanagment.millmitra.repository.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ExMillPriceBookService extends BaseService {
    @Autowired
    private ModelMapper mapper;
    @Autowired
    private ExMillPriceRepo exMillPriceRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @PersistenceContext
    private EntityManager entityManager;
    @Autowired
    private MessageSource messageSource;
    @Autowired
    private FirebaseService firebaseService;

    @Transactional
    public ExMillPriceBookDTO save(ExMillPriceBookDTO exMillPriceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        if (!millRepo.existsById(exMillPriceBookDTO.getMillId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.mill.notFound.message", null));
        }
        if (!productBagMappingRepo.existsById(exMillPriceBookDTO.getProductBagMappingId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.productBagMapping.notFound.message", null));
        }
        ExMillPrice exMillPrice = mapper.map(exMillPriceBookDTO, ExMillPrice.class);
        exMillPrice.setUnitPricePerBag(Objects.requireNonNullElse(exMillPriceBookDTO.getUnitPricePerQuintal(), BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        exMillPrice = exMillPriceRepo.save(exMillPrice);
        return mapFromExMillPriceEntity(exMillPrice);
    }

    @Transactional
    public ExMillPriceBookDTO update(ExMillPriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        if (Objects.nonNull(priceBookDTO.getMillId()) && !millRepo.existsById(priceBookDTO.getMillId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.mill.notFound.message", null));
        }
        if (Objects.nonNull(priceBookDTO.getProductBagMappingId()) && !productBagMappingRepo.existsById(priceBookDTO.getProductBagMappingId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.productBagMapping.notFound.message", null));
        }
        ExMillPrice existingExMillPrice;
        if (priceBookDTO.getId() != null) {
            existingExMillPrice = exMillPriceRepo.findByIdAndDeletedFalse((priceBookDTO.getId())).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.notFound", null)));
        } else {
            existingExMillPrice = new ExMillPrice();
        }
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getMillId(), existingExMillPrice::setMillId);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getProductBagMappingId(), existingExMillPrice::setProductBagMappingId);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getUnitPricePerQuintal(), existingExMillPrice::setUnitPricePerQuintal);
        existingExMillPrice.setUnitPricePerBag(BigDecimal.ZERO);
        ExMillPrice finalExistingExMillPrice = existingExMillPrice;
        productBagMappingRepo.findById(priceBookDTO.getProductBagMappingId()).ifPresent(
                productBagMapping1 -> {
                    finalExistingExMillPrice.setUnitPricePerBag(BigDecimal.valueOf(calculatePerBagPrice(
                            finalExistingExMillPrice.getUnitPricePerQuintal().doubleValue(),
                            productBagMapping1.getBagWeight()
                    )));
                }
        );

        existingExMillPrice = exMillPriceRepo.save(finalExistingExMillPrice);
        return mapFromExMillPriceEntity(existingExMillPrice);
    }

    @Transactional
    public List<ExMillPriceBookDTO> batchUpdate(List<ExMillPriceBookDTO> priceBookRequest) {
        List<ExMillPriceBookDTO> updatedPriceBooks = new ArrayList<>();

        for (ExMillPriceBookDTO priceBookDTO : priceBookRequest) {
            if (!millRepo.existsById(priceBookDTO.getMillId())) {
                continue;
            }
            if (!productBagMappingRepo.existsById(priceBookDTO.getProductBagMappingId())) {
                continue;
            }
            try {
                ExMillPriceBookDTO updatedPriceBook = update(priceBookDTO);
                updatedPriceBooks.add(updatedPriceBook);
            } catch (Exception ignored) {
            }
        }
        sendEditNotification(priceBookRequest);
        return updatedPriceBooks;
    }

    public List<ExMillPriceBookDTO> getAll() {
        List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByDeletedFalse();
        return exMillPrices.stream().map(this::mapFromExMillPriceEntity).toList();
    }

    @Transactional
    public ExMillPriceBookDTO delete(Long id) throws InvalidArgumentException, AppException, EntityNotFoundException {
        ExMillPrice exMillPrice = exMillPriceRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.notFound", null)));
        exMillPrice.setDeleted(true);
        exMillPrice = exMillPriceRepo.save(exMillPrice);
        return mapFromExMillPriceEntity(exMillPrice);
    }

    public ResponseWithLastUpdate<ExMillPriceFormat> getExMillPriceFormat() {
        List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByDeletedFalse();
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse();

        List<Mill> mills;
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            mills = millRepo.findAllByDeletedFalse();
        } else {
            mills = millRepo.findAllByIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills());
        }

        List<ExMillPriceFormat> priceFormats = mills.stream().map(mill -> {
            List<ExMillPriceDetails> details = productBagMappings.stream().map(product -> {
                ExMillPrice exMillPrice = exMillPrices.stream()
                        .filter(p -> p.getMillId().equals(mill.getId()) &&
                                p.getProductBagMappingId().equals(product.getId()))
                        .findFirst()
                        .orElse(null);

                return new ExMillPriceDetails(
                        mill.getId(),
                        exMillPrice != null ? exMillPrice.getId() : null,
                        product.getId(),
                        LanguageDetect.getFieldValue(product.getProduct(), "productName") + " " + product.getBagWeight() + " " + massagesUtil.languageProcess("global.weight.name", null),
                        product.getProduct().getProductNameHindi() + " " + product.getBagWeight() + " " + messageSource.getMessage("global.weight.name", null, Language.HINDI.getLocale()),
                        exMillPrice != null ? exMillPrice.getUnitPricePerQuintal() : null,
                        exMillPrice != null ? exMillPrice.getUnitPricePerBag() : null
                );
            }).collect(Collectors.toList());

            return new ExMillPriceFormat(
                    mill.getId(),
                    LanguageDetect.getFieldValue(mill, "millName"),
                    mill.getMillNameHindi(),
                    details
            );
        }).collect(Collectors.toList());

        return new ResponseWithLastUpdate<>(priceFormats, exMillPriceRepo.findLastUpdateTime());
    }

    @Transactional
    public ExMillPriceBookDTO revertToPreviousVersion(Long id) throws AppException {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        List<Number> revisions = auditReader.getRevisions(ExMillPrice.class, id);
        if (revisions.isEmpty() || revisions.size() < 2) {
            throw new AppException(massagesUtil.languageProcess("global.revision.notFound", null));
        }
        Number previousRevision = revisions.get(revisions.size() - 2);
        ExMillPrice previousVersion = auditReader.find(ExMillPrice.class, id, previousRevision);

        if (previousVersion != null) {
            previousVersion = exMillPriceRepo.save(previousVersion);
            return mapper.map(previousVersion, ExMillPriceBookDTO.class);
        } else {
            throw new AppException(massagesUtil.languageProcess("global.revision.error", null));
        }
    }

    @Async
    protected void sendEditNotification(List<ExMillPriceBookDTO> priceBookRequest) {
        Set<Long> millIds = priceBookRequest.stream()
                .map(ExMillPriceBookDTO::getMillId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<String> millNames = millRepo.findAllById(millIds).stream()
                .map(Mill::getMillName)
                .toList();
        firebaseService.sendNotification(
                "Ex-Mill prices updated",
                String.format("Ex-mill prices have been updated for %s ",
                        StringUtils.hasLength(String.join(", ", millNames)) ? String.join(", ", millNames) : "--"),
                "dashboard",
                Roles.SALE_MANAGER,
                Map.of(
                        "index", "0"
                )

        );
    }

    /**
     * Calculates the price per bag based on quintal price and bag weight in kilograms.
     *
     * @param quintalPrice Price per quintal (100 kg)
     * @param bagWeightKg  Weight of the bag in kilograms
     * @return Price of a single bag
     * @throws IllegalArgumentException if weight or price is negative
     */
    @SneakyThrows
    public double calculatePerBagPrice(double quintalPrice, double bagWeightKg) {
        if (quintalPrice < 0 || bagWeightKg < 0) {
            throw new InvalidArgumentException("Price and weight must be non-negative");
        }
        return (bagWeightKg / 100.0) * quintalPrice;
    }

}
