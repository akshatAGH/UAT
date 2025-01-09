/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ProductBhaavBookService {
    @Autowired
    private ProductBhaavBookRepo productBhaavBookRepo;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private FreightRepo freightRepo;
    @Autowired
    private UserMillRepo userMillRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MillService millService;
    @Autowired
    private ProductService productService;
    @Autowired
    private MillRepo millRepo;

    public ProductBhaavBookDTO createProductBhaavBook(ProductBhaavBookDTO productBhaavBookDTO) throws InvalidArgumentException, AppException {
        LocalDate today = LocalDate.now();
        List<ProductBhaavBook> productBhaavBooks = productBhaavBookRepo.findAllByProductIdAndCreatedAtBetween(productBhaavBookDTO.getProductIds(), today.atStartOfDay(), today.atTime(23, 59, 59));
        if (!productBhaavBooks.isEmpty()) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductService.TodayProduct.Present.message", null));
        }

        Map<Long, BigDecimal> unitPricePerQuintal = productsRepo.findAll().stream()
                .collect(Collectors.toMap(
                        Products::getId,
                        Products::getUnitPricePerQuintal
                ));

        Map<Long, BigDecimal> unitPricePerBag = productsRepo.findAll().stream()
                .collect(Collectors.toMap(
                        Products::getId,
                        Products::getUnitPricePerBag
                ));

        Map<Long, BigDecimal> todayFreightBook = freightRepo.findAll().stream()
                .collect(Collectors.toMap(
                        Freight::getStateId,
                        Freight::getAmount
                ));

        ProductBhaavBook productBhaavBook = ProductBhaavBook.builder()
                .productIds(productBhaavBookDTO.getProductIds())
                .millIds(userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList())
                .freightPriceList(todayFreightBook)
                .productPriceListListPerBag(unitPricePerBag)
                .productPriceListPerQuintal(unitPricePerQuintal)
                .active(true)
                .build();

        productBhaavBook = productBhaavBookRepo.save(productBhaavBook);

        return this.mapFromProductBookEntity(productBhaavBook);
//        DraftBhaav draftBhaav = modelMapper.map(bhaavBookDTO, DraftBhaav.class);
//
//        Map<Long, BigDecimal> todayPriceBook = priceBookRepo.findAll().stream()
//                .collect(Collectors.toMap(
//                        PriceBook::getStateId,
//                        PriceBook::getPrice
//                ));
//        draftBhaav.setPriceBook(todayPriceBook);
//        draftBhaav.setActive(true);
//        DraftBhaav savedDraft = draftBhaavRepo.save(draftBhaav);
//
//        BhaavBookDTO responseDTO = modelMapper.map(savedDraft, BhaavBookDTO.class);
//        responseDTO.setStateName(stateService.mapFromEntity(stateRepo.findById(savedDraft.getState()).orElseGet(() -> State.builder().build())));
//        responseDTO.setMills(millRepo.findAllById(savedDraft.getMillIds()).stream().map(millService::mapFromEntity).toList());
//        return responseDTO;
    }

    public ProductBhaavBookDTO mapFromProductBookEntity(ProductBhaavBook productBhaavBook) {
        ProductBhaavBookDTO productBhaavBookDTO = modelMapper.map(productBhaavBook, ProductBhaavBookDTO.class);
        productBhaavBookDTO.setProducts(productsRepo.findAllById(productBhaavBook.getProductIds()).stream().map(productService::mapFromProductEntity).toList());
        productBhaavBookDTO.setMill(millRepo.findAllById(productBhaavBook.getMillIds()).stream().map(millService::mapFromEntity).toList());
        return productBhaavBookDTO;
    }
}
