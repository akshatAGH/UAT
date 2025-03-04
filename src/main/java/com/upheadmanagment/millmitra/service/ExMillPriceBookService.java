/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ExMillPriceBookDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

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

    @Transactional
    public ExMillPriceBookDTO save(ExMillPriceBookDTO exMillPriceBookDTO) throws InvalidArgumentException, AppException, EntityNotFoundException {
        if (!millRepo.existsById(exMillPriceBookDTO.getMillId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.mill.notFound",null));
        }
        if (!productBagMappingRepo.existsById(exMillPriceBookDTO.getProductBagMappingId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.productBagMapping.notFound",null));
        }
        ExMillPrice exMillPrice = mapper.map(exMillPriceBookDTO, ExMillPrice.class);
        exMillPrice = exMillPriceRepo.save(exMillPrice);
        return mapFromEntity(exMillPrice);
    }

    @Transactional
    public ExMillPriceBookDTO update(ExMillPriceBookDTO priceBookDTO,Long id) throws InvalidArgumentException, AppException, EntityNotFoundException {
        if (!millRepo.existsById(priceBookDTO.getMillId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.mill.notFound",null));
        }
        if (!productBagMappingRepo.existsById(priceBookDTO.getProductBagMappingId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.productBagMapping.notFound",null));
        }
        ExMillPrice existingExMillPrice = exMillPriceRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.notFound",null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getMillId(), existingExMillPrice::setMillId);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getProductBagMappingId(), existingExMillPrice::setProductBagMappingId);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getUnitPricePerQuintal(), existingExMillPrice::setUnitPricePerQuintal);
        PartialUpdateUtil.updateIfNotNull(priceBookDTO.getUnitPricePerBag(), existingExMillPrice::setUnitPricePerBag);

        existingExMillPrice = exMillPriceRepo.save(existingExMillPrice);
        return mapFromEntity(existingExMillPrice);
    }

    @Transactional
    public List<ExMillPriceBookDTO> batchUpdate(List<ExMillPriceBookDTO> priceBookRequest) throws AppException, InvalidArgumentException, EntityNotFoundException {
        List<ExMillPriceBookDTO> updatedPriceBooks = new ArrayList<>();
        for (ExMillPriceBookDTO priceBookDTO : priceBookRequest) {
            if (!millRepo.existsById(priceBookDTO.getMillId())) {
                throw new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.mill.notFound",null));
            }
            if (!productBagMappingRepo.existsById(priceBookDTO.getProductBagMappingId())) {
                throw new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.productBagMapping.notFound",null));
            }
            ExMillPriceBookDTO updatedPriceBook = update(priceBookDTO, priceBookDTO.getId());
            updatedPriceBooks.add(updatedPriceBook);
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
                return new EntityNotFoundException(massagesUtil.languageProcess("exMillPriceBook.notFound",null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        exMillPrice.setDeleted(true);
        exMillPrice = exMillPriceRepo.save(exMillPrice);
        return mapFromEntity(exMillPrice);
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
