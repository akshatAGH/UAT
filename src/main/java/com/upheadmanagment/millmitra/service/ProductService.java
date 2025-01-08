/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.ProductDTO;
import com.upheadmanagment.millmitra.entity.Products;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.ProductsRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductService {
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ProductsRepo productsRepo;

    public ProductDTO createProduct(ProductDTO productDTO) {
        Products products = productsRepo.save(modelMapper.map(productDTO, Products.class));
        return mapFromProductEntity(products);
    }

    public ProductDTO updateProduct(ProductDTO productDTO) throws EntityNotFoundException {
        Products products = productsRepo.findById(productDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException("Product not found"));
        PartialUpdateUtil.updateIfNotNull(productDTO.getProductName(), products::setProductName);
        PartialUpdateUtil.updateIfNotNull(productDTO.getProductNameHindi(), products::setProductNameHindi);
        PartialUpdateUtil.updateIfNotNull(productDTO.getUnitPrice(), products::setUnitPrice);
        PartialUpdateUtil.updateIfNotNull(productDTO.getUnitType(), products::setUnitType);
        products = productsRepo.save(products);
        return mapFromProductEntity(products);
    }

    public List<ProductDTO> getAllProducts() {
        List<Products> products = productsRepo.findAllByDeletedFalse();
        return products.stream().map(this::mapFromProductEntity).toList();
    }

    public ProductDTO getProductById(Long id) throws EntityNotFoundException {
        Products products = productsRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Product not found"));
        return mapFromProductEntity(products);
    }

    public ProductDTO mapFromProductEntity(Products products) {
        ProductDTO response = modelMapper.map(products, ProductDTO.class);
        response.setProductName(LanguageDetect.getFieldValue(response, "productName"));
        response.setProductNameHindi(null);
        return response;
    }

    public ProductDTO mapFromEntityWithOutAudit(Products products) {
        ProductDTO response = new ProductDTO();
        response.setProductName(LanguageDetect.getFieldValue(response, "productName"));
        response.setUnitPrice(products.getUnitPrice());
        response.setUnitType(products.getUnitType());
        return response;
    }
}
