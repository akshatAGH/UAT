/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductDTO;
import com.upheadmanagment.millmitra.entity.Products;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.ProductsRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class ProductService {
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ProductsRepo productsRepo;

    @Transactional
    public ProductDTO createProduct(ProductDTO productDTO) {
        Products products = modelMapper.map(productDTO, Products.class);
        products.setUnitPricePerBag(productDTO.getUnitPricePerQuintal().divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        products = productsRepo.save(products);
        return mapFromProductEntity(products);
    }

    @Transactional
    public ProductDTO updateProduct(ProductDTO productDTO) throws EntityNotFoundException {
        Products products = productsRepo.findByIdAndDeletedFalse(productDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("ProductService.updateProduct.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        PartialUpdateUtil.updateIfNotNull(productDTO.getProductName(), products::setProductName);
        PartialUpdateUtil.updateIfNotNull(productDTO.getProductNameHindi(), products::setProductNameHindi);
        PartialUpdateUtil.updateIfNotNull(productDTO.getUnitPricePerQuintal(), products::setUnitPricePerQuintal);
        products.setUnitPricePerBag(products.getUnitPricePerQuintal().divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        products = productsRepo.save(products);
        return mapFromProductEntity(products);
    }

    public List<ProductDTO> getAllProducts() {
        List<Products> products = productsRepo.findAllByDeletedFalse();
        return products.stream().map(this::mapFromProductEntity).toList();
    }

    public ProductDTO getProductById(Long id) throws EntityNotFoundException {
        Products products = productsRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("ProductService.getProductById.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        return mapFromProductEntity(products);
    }

    @Transactional
    public ProductDTO deleteProduct(Long id) throws EntityNotFoundException {
        Products products = productsRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("ProductService.deleteProduct.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        products.setDeleted(true);
        Products updatedProducts = productsRepo.save(products);
        return mapFromProductEntity(updatedProducts);
    }


    public ProductDTO mapFromProductEntity(Products products) {
        ProductDTO response = modelMapper.map(products, ProductDTO.class);
        response.setProductName(LanguageDetect.getFieldValue(response, "productName"));
        return response;
    }
}
