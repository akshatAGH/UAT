/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.PriceBookDTO;
import com.upheadmanagment.millmitra.dto.ProductDTO;
import com.upheadmanagment.millmitra.dto.ProductQuantityLogDTO;
import com.upheadmanagment.millmitra.dto.records.LogsWithDate;
import com.upheadmanagment.millmitra.entity.PriceBook;
import com.upheadmanagment.millmitra.entity.ProductQuantityLog;
import com.upheadmanagment.millmitra.entity.Products;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.ProductQuantityLogRepo;
import com.upheadmanagment.millmitra.repository.ProductsRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ProductService {
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private ProductQuantityLogRepo productQuantityLogRepo;
    @PersistenceContext
    private EntityManager entityManager;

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
                        return new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        PartialUpdateUtil.updateIfNotNull(productDTO.getProductName(), products::setProductName);
        PartialUpdateUtil.updateIfNotNull(productDTO.getProductNameHindi(), products::setProductNameHindi);
        PartialUpdateUtil.updateIfNotNull(productDTO.getUnitPricePerQuintal(), products::setUnitPricePerQuintal);
        PartialUpdateUtil.updateBooleanIfNotNull(productDTO.getInternalBrand(), products::setInternalBrand);
        products.setUnitPricePerBag(products.getUnitPricePerQuintal().divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        products = productsRepo.save(products);
        return mapFromProductEntity(products);
    }

    @Transactional
    public List<ProductDTO> bulkUpdateProduct(List<ProductDTO> productList) {
        List<ProductDTO> updatedProducts = new ArrayList<>();
        for (ProductDTO productDTO : productList) {
            Optional<Products> productsOptional = productsRepo.findByIdAndDeletedFalse(productDTO.getId());
            Products products;

            if (productsOptional.isPresent()) {
                products = productsOptional.get();
            } else {
                continue;
            }
            PartialUpdateUtil.updateIfNotNull(productDTO.getUnitPricePerQuintal(), products::setUnitPricePerQuintal);
            products.setUnitPricePerBag(products.getUnitPricePerQuintal().divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
            products = productsRepo.save(products);
            updatedProducts.add(mapFromProductEntity(products));

        }
        return updatedProducts;
    }

    public List<ProductDTO> getAllProducts(boolean internalProduct) {
        if (internalProduct)
            return productsRepo.findAllByInternalBrandTrueAndDeletedFalse().stream().map(this::mapFromProductEntity).toList();
        List<Products> products = productsRepo.findAllByDeletedFalse();
        return products.stream().map(this::mapFromProductEntity).toList();
    }

    public ProductDTO getProductById(Long id) throws EntityNotFoundException {
        Products products = productsRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null));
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
                        return new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        products.setDeleted(true);
        Products updatedProducts = productsRepo.save(products);
        return mapFromProductEntity(updatedProducts);
    }

    @Transactional
    public ProductDTO addProductQuantity(Long productId, BigDecimal addedQuantity) throws EntityNotFoundException {
        Products product = productsRepo.findByIdAndDeletedFalse(productId)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(
                                massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        // Current quantity in product
        BigDecimal presentQuantity = product.getQuantity();

        // Calculate new quantity
        BigDecimal newQuantity = presentQuantity.add(addedQuantity);

        ProductQuantityLog quantityLog = ProductQuantityLog.builder()
                .productId(productId)
                .presentQuantity(presentQuantity)
                .newQuantity(newQuantity)
                .quantity(addedQuantity)
                .build();
        productQuantityLogRepo.save(quantityLog);

        // Update product quantity
        product.setQuantity(newQuantity);
        Products updatedProduct = productsRepo.save(product);

        // Return updated product as DTO
        return mapFromProductEntity(updatedProduct);
    }

    @Transactional
    public ProductDTO revertToPreviousVersion(Long productId) throws AppException {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        List<Number> revisions = auditReader.getRevisions(Products.class, productId);
        List<Number> productLogRevisions = auditReader.getRevisions(ProductQuantityLog.class, productId);

        if (revisions == null || revisions.size() < 2) {
            throw new AppException("No previous version found.");
        }

        if (productLogRevisions == null || productLogRevisions.size() < 2) {
            throw new AppException("No previous version found.");
        }

        Number previousRevision = revisions.get(revisions.size() - 2);
        Number previousProductLogRevision = productLogRevisions.get(productLogRevisions.size() - 2);
        Products previousVersion = auditReader.find(Products.class, productId, previousRevision);
        ProductQuantityLog previousProductLog = auditReader.find(ProductQuantityLog.class, productId, previousProductLogRevision);

        if (previousVersion == null) {
            throw new AppException("Could not find the previous version.");
        }

        if (previousProductLog == null) {
            throw new AppException("Could not find the previous version.");
        }

        Products updatedProduct = productsRepo.save(previousVersion);

        productQuantityLogRepo.save(previousProductLog);

        return mapFromProductEntity(updatedProduct);
    }


    public List<LogsWithDate> getLogsGroupedByDate() {
        List<ProductQuantityLog> logs = productQuantityLogRepo.findAllByDeletedFalse();

        List<LogsWithDate> result = new ArrayList<>();

        // Iterate through all logs and group them by date
        List<ProductQuantityLogDTO> currentLogGroup = new ArrayList<>();
        String currentDate = "";

        for (ProductQuantityLog log : logs) {
            String logDate = log.getUpdatedAt().toLocalDate().toString();

            // Check if the date has changed, meaning a new group needs to be started
            if (!logDate.equals(currentDate)) {
                // If there was a previous group, add it to the result
                if (!currentLogGroup.isEmpty()) {
                    result.add(new LogsWithDate(currentDate, currentLogGroup));
                }

                // Start a new group for the current date
                currentDate = logDate;
                currentLogGroup = new ArrayList<>();
            }

            // Add the current log to the current group (sorted by updatedAt)
            ProductQuantityLogDTO logDTO = modelMapper.map(log, ProductQuantityLogDTO.class);
            currentLogGroup.add(logDTO);
        }

        // Add the last group after the loop ends
        if (!currentLogGroup.isEmpty()) {
            result.add(new LogsWithDate(currentDate, currentLogGroup));
        }

        // Return the final result in the required structure
        return result;
    }

    public ProductDTO mapFromProductEntity(Products products) {
        if (products == null) {
            return null;
        }
        ProductDTO response = modelMapper.map(products, ProductDTO.class);
        response.setProductName(LanguageDetect.getFieldValue(response, "productName"));
        return response;
    }
}
