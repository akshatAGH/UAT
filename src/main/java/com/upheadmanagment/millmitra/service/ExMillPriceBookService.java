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
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.ExMillPriceRepo;
import com.upheadmanagment.millmitra.repository.MillRepo;
import com.upheadmanagment.millmitra.repository.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ExMillPriceBookService {
    @Autowired
    private ModelMapper mapper;
    @Autowired
    private ExMillPriceRepo exMillPriceRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private MillService millService;
    @Autowired
    private ProductService productService;
    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public ExMillPriceBookDTO save(ExMillPriceBookDTO exMillPriceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        if (!millRepo.existsById(exMillPriceBookDTO.getMillId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.mill.notFound", null));
        }
        if (!productBagMappingRepo.existsById(exMillPriceBookDTO.getProductBagMappingId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.productBagMapping.notFound", null));
        }
        ExMillPrice exMillPrice = mapper.map(exMillPriceBookDTO, ExMillPrice.class);
        exMillPrice.setUnitPricePerBag(Objects.requireNonNullElse(exMillPriceBookDTO.getUnitPricePerQuintal(), BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        exMillPrice = exMillPriceRepo.save(exMillPrice);
        return mapFromEntity(exMillPrice);
    }

    @Transactional
    public ExMillPriceBookDTO update(ExMillPriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        if (Objects.nonNull(priceBookDTO.getMillId()) && !millRepo.existsById(priceBookDTO.getMillId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.mill.notFound", null));
        }
        if (Objects.nonNull(priceBookDTO.getProductBagMappingId()) && !productBagMappingRepo.existsById(priceBookDTO.getProductBagMappingId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.productBagMapping.notFound", null));
        }
        ExMillPrice existingExMillPrice;
        if (priceBookDTO.getId() != null) {
            existingExMillPrice = exMillPriceRepo.findByIdAndDeletedFalse((priceBookDTO.getId())).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.notFound", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
        } else {
            existingExMillPrice = new ExMillPrice();
        }
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getMillId(), existingExMillPrice::setMillId);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getProductBagMappingId(), existingExMillPrice::setProductBagMappingId);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getUnitPricePerQuintal(), existingExMillPrice::setUnitPricePerQuintal);
        existingExMillPrice.setUnitPricePerBag(Objects.requireNonNullElse(existingExMillPrice.getUnitPricePerQuintal(), BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));

        existingExMillPrice = exMillPriceRepo.save(existingExMillPrice);
        return mapFromEntity(existingExMillPrice);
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
        return updatedPriceBooks;
    }

    public List<ExMillPriceBookDTO> getAll() {
        List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByDeletedFalse();
        return exMillPrices.stream().map(this::mapFromEntity).toList();
    }

    @Transactional
    public ExMillPriceBookDTO delete(Long id) throws InvalidArgumentException, AppException, EntityNotFoundException {
        ExMillPrice exMillPrice = exMillPriceRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.notFound", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        exMillPrice.setDeleted(true);
        exMillPrice = exMillPriceRepo.save(exMillPrice);
        return mapFromEntity(exMillPrice);
    }

    public ResponseWithLastUpdate<ExMillPriceFormat> getExMillPriceFormat() {
        List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByDeletedFalse();
        List<ProductBagMapping> productBagMappings = productBagMappingRepo.findAllByDeletedFalse();
        List<Mill> mills = millRepo.findAllByDeletedFalse();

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
                        LanguageDetect.getFieldValue(product.getProduct(), "productName") + " " + product.getBagWeight() + " " + productService.getHindiName(),
                        product.getProduct().getProductNameHindi() + " " + product.getBagWeight() + " " + productService.getHindiName(),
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
            throw new AppException("No previous version found to revert.");
        }
        Number previousRevision = revisions.get(revisions.size() - 2);
        ExMillPrice previousVersion = auditReader.find(ExMillPrice.class, id, previousRevision);

        if (previousVersion != null) {
            previousVersion = exMillPriceRepo.save(previousVersion);
            return mapper.map(previousVersion, ExMillPriceBookDTO.class);
        } else {
            throw new AppException("Could not find the previous version.");
        }
    }

    public ExMillPriceBookDTO mapFromEntity(ExMillPrice exMillPrice) {
        Mill mill = millRepo.findById(exMillPrice.getMillId()).orElse(null);
        ProductBagMapping productBagMapping = productBagMappingRepo.findById(exMillPrice.getProductBagMappingId()).orElse(null);
        ExMillPriceBookDTO exMillPriceBookDTO = mapper.map(exMillPrice, ExMillPriceBookDTO.class);
        exMillPriceBookDTO.setMill(millService.mapFromEntity(mill));
        exMillPriceBookDTO.setProductBagMapping(productService.mapFromProductBagMapping(productBagMapping));
        return exMillPriceBookDTO;
    }

}
