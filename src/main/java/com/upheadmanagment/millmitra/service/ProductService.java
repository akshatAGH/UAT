/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.ProductDTO;
import com.upheadmanagment.millmitra.dto.ProductQuantityLogDTO;
import com.upheadmanagment.millmitra.dto.records.LogsWithDate;
import com.upheadmanagment.millmitra.entity.ExMillPrice;
import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.ProductQuantityLog;
import com.upheadmanagment.millmitra.entity.Products;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.ExMillPriceRepo;
import com.upheadmanagment.millmitra.repository.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.ProductQuantityLogRepo;
import com.upheadmanagment.millmitra.repository.ProductsRepo;
import com.upheadmanagment.millmitra.security.UserAuthProvider;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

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
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private ExMillPriceRepo exMillPriceRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;

    @Transactional
    public ProductDTO createProduct(ProductDTO productDTO) {
        Products products = productsRepo.findByProductNameIgnoreCaseAndDeletedTrue(productDTO.getProductName()).orElse(modelMapper.map(productDTO, Products.class));
        products.setDeleted(false);
        Products finalProducts = productsRepo.save(products);
        productDTO.getBagWeightList().forEach(bagWeight -> findExistingOrCreateSku(finalProducts, bagWeight));
        return mapFromProductEntity(products);
    }

    @Transactional
    public ProductDTO updateProduct(ProductDTO productDTO) throws EntityNotFoundException {
        Products products = productsRepo.findByIdAndDeletedFalse(productDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));
        PartialUpdateUtil.updateIfNotNull(productDTO.getProductName(), products::setProductName);
        PartialUpdateUtil.updateIfNotNull(productDTO.getProductNameHindi(), products::setProductNameHindi);
        PartialUpdateUtil.updateBooleanIfNotNull(productDTO.getInternalBrand(), products::setInternalBrand);
        Products finalProducts = productsRepo.save(products);
        productDTO.getBagWeightList().forEach(bagWeight -> findExistingOrCreateSku(finalProducts, bagWeight));
        return mapFromProductEntity(products);
    }

    @Transactional
    public List<ProductDTO> bulkUpdateProduct(List<ProductDTO> productList) {
        List<ProductDTO> updatedProducts = new ArrayList<>();
        for (ProductDTO productDTO : productList) {
            try {
                updatedProducts.add(updateProduct(productDTO));
            } catch (EntityNotFoundException e) {
                throw new RuntimeException(e);
            }
        }
        return updatedProducts;
    }

    public List<ProductDTO> getAllProducts(boolean internalProduct) {
        if (internalProduct)
            return productsRepo.findAllByInternalBrandTrueAndDeletedFalse().stream().map(this::mapFromProductEntity).toList();
        List<Products> products = productsRepo.findAllByDeletedFalse();
        return products.stream().map(this::mapFromProductEntity).toList();
    }

    public List<ProductDTO> getAllProductsSKU() {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        List<ProductDTO> productDTOS = new ArrayList<>();
        productsRepo.findAllByDeletedFalse().forEach(products -> productDTOS.addAll(mapProductEntityExplicitly(products, authUserDetails.getMills())));
        return productDTOS;
    }

    public ProductDTO getProductById(Long id) throws EntityNotFoundException {
        Products products = productsRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));
        return mapFromProductEntity(products);
    }

    @Transactional
    public ProductDTO deleteProduct(Long id) throws EntityNotFoundException {
        Products products = productsRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));

        products.setDeleted(true);
        Products updatedProducts = productsRepo.save(products);
        productBagMappingRepo.saveAll(productBagMappingRepo.findAllByProductAndDeletedFalse(products).stream().peek(productBagMapping -> productBagMapping.setDeleted(true)).toList());
        return mapFromProductEntity(updatedProducts);
    }

//    @Transactional // TODO: Change it in Ex Mill Price
//    public ProductDTO revertToPreviousVersion(Long productId) throws AppException {
//        AuditReader auditReader = AuditReaderFactory.get(entityManager);
//        List<Number> revisions = auditReader.getRevisions(Products.class, productId);
//        List<Number> productLogRevisions = auditReader.getRevisions(ProductQuantityLog.class, productId);
//
//        if (revisions == null || revisions.size() < 2) {
//            throw new AppException("No previous version found.");
//        }
//
//        if (productLogRevisions == null || productLogRevisions.size() < 2) {
//            throw new AppException("No previous version found.");
//        }
//
//        Number previousRevision = revisions.get(revisions.size() - 2);
//        Number previousProductLogRevision = productLogRevisions.get(productLogRevisions.size() - 2);
//        Products previousVersion = auditReader.find(Products.class, productId, previousRevision);
//        ProductQuantityLog previousProductLog = auditReader.find(ProductQuantityLog.class, productId, previousProductLogRevision);
//
//        if (previousVersion == null) {
//            throw new AppException("Could not find the previous version.");
//        }
//
//        if (previousProductLog == null) {
//            throw new AppException("Could not find the previous version.");
//        }
//
//        Products updatedProduct = productsRepo.save(previousVersion);
//
//        productQuantityLogRepo.save(previousProductLog);
//
//        return mapFromProductEntity(updatedProduct);
//    }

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
        response.setBagWeightList(productBagMappingRepo.findAllByProductAndDeletedFalse(products).stream().map(ProductBagMapping::getBagWeight).toList());
        return response;
    }

    public ProductBagMappingDTO mapFromProductBagMapping(ProductBagMapping productBagMapping) {
        ProductBagMappingDTO productBagMappingDTO = modelMapper.map(productBagMapping, ProductBagMappingDTO.class);
        productBagMappingDTO.setProduct(this.mapFromProductEntity(productBagMapping.getProduct()));
        productBagMappingDTO.setProductSKU(productBagMappingDTO.getProduct().getProductName() + " " + BigDecimalFormat.format(BigDecimal.valueOf(productBagMapping.getBagWeight())) + " " + massagesUtil.languageProcess("global.weight.name", null));
        productBagMappingDTO.getProduct().setProductSku(productBagMappingDTO.getProductSKU());
        ExMillPrice exMillPrice = collectExMillPrice(productBagMapping.getId());
        productBagMappingDTO.getProduct().setUnitPricePerQuintal(exMillPrice.getUnitPricePerQuintal());
        productBagMappingDTO.getProduct().setUnitPricePerBag(exMillPrice.getUnitPricePerBag());
        return productBagMappingDTO;
    }

    public List<ProductDTO> mapProductEntityExplicitly(Products products, List<Long> mills) {
        if (products == null) {
            return List.of();
        }
        return productBagMappingRepo.findAllByProductAndDeletedFalse(products).stream().map(productBagMapping -> {
            ProductDTO response = modelMapper.map(products, ProductDTO.class);
            response.setId(productBagMapping.getId());
            response.setProductName(LanguageDetect.getFieldValue(response, "productName"));
            response.setProductSku(
                    response.getProductName() + " " +
                            BigDecimalFormat.format(BigDecimal.valueOf(productBagMapping.getBagWeight())) + " " +
                            massagesUtil.languageProcess("global.weight.name", null)
            );
            List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(productBagMapping.getId(), mills);
            response.setUnitPricePerQuintal(exMillPrices.stream()
                    .map(ExMillPrice::getUnitPricePerQuintal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), RoundingMode.HALF_UP));
            response.setUnitPricePerBag(exMillPrices.stream()
                    .map(ExMillPrice::getUnitPricePerBag)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), RoundingMode.HALF_UP));

            return response;
        }).toList();
    }

    @Transactional
    protected void findExistingOrCreateSku(Products product, double bagSize) {
        ProductBagMapping productBagMapping = productBagMappingRepo.findByProductAndBagWeight(product, bagSize).orElseGet(() -> {
            ProductBagMapping bagMapping = new ProductBagMapping();
            bagMapping.setProduct(product);
            bagMapping.setBagWeight(bagSize);
            bagMapping.setInternalBrand(product.isInternalBrand());
            return productBagMappingRepo.save(bagMapping);
        });
        if (productBagMapping.isDeleted()) {
            productBagMapping.setDeleted(false);
            productBagMappingRepo.save(productBagMapping);
        }
    }

    private ExMillPrice collectExMillPrice(Long productId) {
        List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(productId, userAuthProvider.getUserDetails().getMills());
        return ExMillPrice.builder()
                .unitPricePerQuintal(exMillPrices.stream().map(ExMillPrice::getUnitPricePerQuintal).reduce(BigDecimal.ZERO, BigDecimal::add).divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), 3, RoundingMode.DOWN))
                .unitPricePerBag(exMillPrices.stream().map(ExMillPrice::getUnitPricePerBag).reduce(BigDecimal.ZERO, BigDecimal::add).divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), 3, RoundingMode.DOWN))
                .build();
    }
}
