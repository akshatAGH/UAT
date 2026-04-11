/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.setting.sales;

import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.LogsWithDate;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.ProductQuantityLogDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductCatalogue;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDTO;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductQuantityLog;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.Products;
import com.upheadmanagment.millmitra.enums.purchase.form.ArithmeticOperation;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductQuantityLogRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductsRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProductService extends BaseService {
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private ProductQuantityLogRepo productQuantityLogRepo;
    @Autowired
    private ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;

    /**
     * createProduct - Creates a new product.
     * <p>
     * Logic:
     * This method checks if a product with the same name exists and is marked as deleted.
     * If found, it reuses the product; otherwise, it creates a new product entity.
     * It also processes the bag weight list for the product.
     *
     * @param request The DTO containing the details of the product to be created.
     * @return The created product as a ProductDTO.
     */
    @Transactional
    public ProductDTO createProduct(ProductDTO request) {
        Products products;
        if (request.getId() != null) {
            products = productsRepo.findByIdAndDeletedFalse(request.getId()).orElse(
                    productsRepo.findByProductNameIgnoreCaseAndDeletedFalse(request.getProductName()).orElse(modelMapper.map(request, Products.class))
            );
        } else
            products = productsRepo.findByProductNameIgnoreCaseAndDeletedFalse(request.getProductName()).orElse(modelMapper.map(request, Products.class));
        products.setDeleted(false);
        if (request.getChakkiProduct() != null) {
            products.setChakkiProduct(request.getChakkiProduct());
        }
        Products finalProducts = productsRepo.save(products);
        ProductBagMapping productBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(request.getParentId()).orElse(null);
        // Point 2 & 3: if bagWeightList is null or empty, create/update a loose product (bagWeight = null)
        // and store subCategoriseName on it (point 3).
        if (request.getBagWeightList() == null || request.getBagWeightList().isEmpty()) {
            findExistingOrCreateSku(finalProducts, null, productBagMapping, request.getOperation(), request.getOperationValue(), request.getGstPercentage(), request.getSubCategoriseName(), request.getNoPerUnit());
        } else {
            request.getBagWeightList().forEach(bagWeight -> findExistingOrCreateSku(finalProducts, bagWeight, productBagMapping, request.getOperation(), request.getOperationValue(), request.getGstPercentage(), request.getSubCategoriseName(), request.getNoPerUnit()));
        }
        return mapFromProductEntity(products);
    }

    /**
     * updateProduct - Updates an existing product.
     * <p>
     * Logic:
     * This method retrieves a product by its ID and updates its fields if they are not null.
     * It also processes the bag weight list for the product.
     *
     * @param request The DTO containing the updated details of the product.
     * @return The updated product as a ProductDTO.
     * @throws EntityNotFoundException If the product is not found.
     */
    @Transactional
    public ProductDTO updateProduct(ProductDTO request) throws EntityNotFoundException {
        ProductBagMapping productBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));
        Products products = productBagMapping.getProduct();
        PartialUpdateUtil.updateIfNotNull(request.getProductName(), products::setProductName);
        PartialUpdateUtil.updateIfNotNull(request.getProductNameHindi(), products::setProductNameHindi);
        PartialUpdateUtil.updateBooleanIfNotNull(request.getInternalBrand(), products::setInternalBrand);
        PartialUpdateUtil.updateBooleanIfNotNull(request.getChakkiProduct(), products::setChakkiProduct);
        Products finalProducts = productsRepo.save(products);
        ProductBagMapping parentProductBagMapping = productBagMappingRepo.findByIdAndDeletedFalse(request.getParentId()).orElse(null);
        if (request.getBagWeightList() != null && !request.getBagWeightList().isEmpty()) {
            request.getBagWeightList().forEach(bagWeight -> findExistingOrCreateSku(finalProducts, bagWeight, parentProductBagMapping, request.getOperation(), request.getOperationValue(), request.getGstPercentage(), request.getSubCategoriseName(), request.getNoPerUnit()));
        }
        return mapFromProductEntity(products);
    }

    /**
     * bulkUpdateProduct - Updates multiple products in bulk.
     * <p>
     * Logic:
     * This method iterates through a list of product DTOs and updates each product.
     * If a product is not found, it throws an exception.
     *
     * @param productList The list of product DTOs to be updated.
     * @return A list of updated products as ProductDTOs.
     */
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

    /**
     * getAllProducts - Retrieves all products.
     * <p>
     * Logic:
     * This method retrieves all products based on whether they are internal or external.
     * It filters out deleted products.
     *
     * @param internalProduct A boolean indicating whether to fetch internal products.
     * @return A list of products as ProductDTOs.
     */
    public List<ProductBagMappingDTO> getAllProducts(boolean internalProduct) {
        if (internalProduct)
            return productBagMappingRepo.findAllByInternalBrandTrueAndDeletedFalse().stream().map(this::mapFromProductBagMapping).toList();
        List<ProductBagMapping> products = productBagMappingRepo.findAllByDeletedFalse();
        return products.stream().map(this::mapFromProductBagMapping).toList();
    }

    /**
     * getAllProductsSKU - Retrieves all products with SKU details.
     * <p>
     * Logic:
     * This method retrieves all non-deleted products and maps them to include SKU details
     * based on the user's associated mills.
     *
     * @return A list of products with SKU details as ProductDTOs.
     */
    public List<ProductDTO> getAllProductsSKU() {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        List<ProductDTO> productDTOS = new ArrayList<>();
        productsRepo.findAllByDeletedFalse().forEach(products -> productDTOS.addAll(mapProductEntityExplicitly(products, authUserDetails.getMills())));
        return productDTOS;
    }

    /**
     * getProductById - Retrieves a product by its ID.
     * <p>
     * Logic:
     * This method fetches a product by its ID and ensures it is not marked as deleted.
     *
     * @param id The ID of the product to be retrieved.
     * @return The product as a ProductDTO.
     * @throws EntityNotFoundException If the product is not found.
     */
    public ProductDTO getProductById(Long id) throws EntityNotFoundException {
        Products products = productsRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));
        return mapFromProductEntity(products);
    }

    /**
     * deleteProduct - Deletes a product by marking it as deleted.
     * <p>
     * Logic:
     * This method retrieves a product by its ID, marks it as deleted, and updates its related bag mappings.
     *
     * @param id The ID of the product to be deleted.
     * @return The deleted product as a ProductDTO.
     * @throws EntityNotFoundException If the product is not found.
     */
    @Transactional
    public ProductBagMappingDTO deleteProduct(Long id) throws EntityNotFoundException {
        ProductBagMapping products = productBagMappingRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));

        products.setDeleted(true);
        products = productBagMappingRepo.save(products);
        return mapFromProductBagMapping(products);
    }

    /**
     * getLogsGroupedByDate - Retrieves logs grouped by date.
     * <p>
     * Logic:
     * This method groups product quantity logs by their update date and maps them into a structured format.
     *
     * @return A list of logs grouped by date as LogsWithDate objects.
     */
    public List<LogsWithDate> getLogsGroupedByDate() {
        List<ProductQuantityLog> logs = productQuantityLogRepo.findAllByDeletedFalse();

        List<LogsWithDate> result = new ArrayList<>();

        List<ProductQuantityLogDTO> currentLogGroup = new ArrayList<>();
        String currentDate = "";

        for (ProductQuantityLog log : logs) {
            String logDate = log.getUpdatedAt().toLocalDate().toString();

            if (!logDate.equals(currentDate)) {
                if (!currentLogGroup.isEmpty()) {
                    result.add(new LogsWithDate(currentDate, currentLogGroup));
                }

                currentDate = logDate;
                currentLogGroup = new ArrayList<>();
            }
            ProductQuantityLogDTO logDTO = modelMapper.map(log, ProductQuantityLogDTO.class);
            currentLogGroup.add(logDTO);
        }

        if (!currentLogGroup.isEmpty()) {
            result.add(new LogsWithDate(currentDate, currentLogGroup));
        }

        return result;
    }

    /**
     * findExistingOrCreateSku - Finds or creates a SKU for a product.
     * <p>
     * Logic:
     * This method checks if a SKU exists for a product and bag size. If not, it creates a new SKU.
     * If the SKU is marked as deleted, it reactivates it.
     *
     * @param product The product entity for which the SKU is being processed.
     * @param bagSize The size of the bag for the SKU.
     */
    @Transactional
    protected void findExistingOrCreateSku(Products product, Double bagSize, ProductBagMapping parent, ArithmeticOperation operation, BigDecimal operationValue, BigDecimal gstPercentage, String subCategoriseName, BigDecimal noPerUnit) {
        // Point 2: handle loose product (bagWeight = null) with a dedicated finder to avoid SQL `= NULL` issue
        ProductBagMapping productBagMapping;
        if (bagSize == null) {
            productBagMapping = productBagMappingRepo.findByProductAndBagWeightIsNull(product).orElseGet(() -> {
                ProductBagMapping bagMapping = new ProductBagMapping();
                bagMapping.setProduct(product);
                bagMapping.setChakkiProduct(product.isChakkiProduct());
                bagMapping.setBagWeight(null);
                bagMapping.setInternalBrand(product.isInternalBrand());
                bagMapping.setGstPercentage(gstPercentage);
                bagMapping.setSubCategoriseName(subCategoriseName); // Point 3
                bagMapping.setNoPerUnit(noPerUnit);
                if (parent != null && operation != null && operationValue != null) {
                    bagMapping.setOperation(operation);
                    if (operation.equals(ArithmeticOperation.NONE)) {
                        bagMapping.setParentProductBagMapping(null);
                        bagMapping.setOperationValue(null);
                    } else {
                        bagMapping.setParentProductBagMapping(parent);
                        bagMapping.setOperationValue(operationValue);
                    }
                }
                return productBagMappingRepo.save(bagMapping);
            });
        } else {
            productBagMapping = productBagMappingRepo.findByProductAndBagWeight(product, bagSize).orElseGet(() -> {
                ProductBagMapping bagMapping = new ProductBagMapping();
                bagMapping.setProduct(product);
                bagMapping.setChakkiProduct(product.isChakkiProduct());
                bagMapping.setBagWeight(bagSize);
                bagMapping.setInternalBrand(product.isInternalBrand());
                bagMapping.setGstPercentage(gstPercentage);
                bagMapping.setSubCategoriseName(subCategoriseName); // Point 3
                bagMapping.setNoPerUnit(noPerUnit);
                if (parent != null && operation != null && operationValue != null) {
                    bagMapping.setOperation(operation);
                    if (operation.equals(ArithmeticOperation.NONE)) {
                        bagMapping.setParentProductBagMapping(null);
                        bagMapping.setOperationValue(null);
                    } else {
                        bagMapping.setParentProductBagMapping(parent);
                        bagMapping.setOperationValue(operationValue);
                    }
                }
                return productBagMappingRepo.save(bagMapping);
            });
        }

        boolean updated = false;
        if (productBagMapping.isDeleted()) {
            productBagMapping.setDeleted(false);
            updated = true;
        }
        // Point 3: also persist subCategoriseName on an already-existing mapping when provided on create
        if (subCategoriseName != null && !subCategoriseName.equals(productBagMapping.getSubCategoriseName())) {
            productBagMapping.setSubCategoriseName(subCategoriseName);
            updated = true;
        }
        if (updated) {
            productBagMappingRepo.save(productBagMapping);
        }
    }

    /**
     * updateProduct - Updates an existing product.
     * <p>
     * Logic:
     * This method retrieves a product by its ID and updates its fields if they are not null.
     * It also processes the bag weight list for the product.
     *
     * @param request The DTO containing the updated details of the product.
     * @return The updated product as a ProductBagMappingDTO.
     * @throws EntityNotFoundException If the product is not found.
     */
    @Transactional
    public ProductBagMappingDTO updateProductBagMapping(ProductDTO request) throws EntityNotFoundException {
        ProductBagMapping entity = productBagMappingRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));
        Products products = entity.getProduct();
        PartialUpdateUtil.updateIfNotNull(request.getProductName(), products::setProductName);
        PartialUpdateUtil.updateIfNotNull(request.getProductNameHindi(), products::setProductNameHindi);
        PartialUpdateUtil.updateBooleanIfNotNull(request.getInternalBrand(), products::setInternalBrand);
        Products finalProducts = productsRepo.save(products);
        PartialUpdateUtil.updateIfNotNull(request.getTallyItemName(), entity::setTallyItemName);
        PartialUpdateUtil.updateIfNotNull(request.getTallySalesAccountName(), entity::setTallySalesAccountName);
        // Point 1: only update subCategoriseName when no other (different) mapping already uses the same value
        if (request.getSubCategoriseName() != null) {
            boolean isDuplicate = productBagMappingRepo
                    .existsBySubCategoriseNameAndIdNotAndDeletedFalse(request.getSubCategoriseName(), entity.getId());
            if (!isDuplicate) {
                entity.setSubCategoriseName(request.getSubCategoriseName());
            }
            // else: skip – another SKU already holds this subCategoriseName
        } else {
            entity.setSubCategoriseName(null); // explicit null clears the value
        }
        PartialUpdateUtil.updateIfNotNull(request.getNoPerUnit(), entity::setNoPerUnit);
        entity.setBagWeight(request.getBagWeight());
        PartialUpdateUtil.updateBooleanIfNotNull(request.getInternalBrand(), entity::setInternalBrand);
        entity.setProduct(finalProducts);
        PartialUpdateUtil.updateBooleanIfNotNull(request.getChakkiProduct(), entity::setChakkiProduct);
        PartialUpdateUtil.updateIfNotNull(request.getGstPercentage(), entity::setGstPercentage);
        // New mapping: parent and operation fields
        if (request.getOperation() != null && request.getOperation().equals(ArithmeticOperation.NONE)) {
            // operation = NONE → clear parent and operation value
            entity.setParentProductBagMapping(null);
            entity.setOperation(ArithmeticOperation.NONE);
            entity.setOperationValue(null);
        } else if (request.getOperation() != null) {
            ProductBagMapping parent = productBagMappingRepo.findByIdAndDeletedFalse(request.getParentId()).orElse(null);
            if (parent != null && request.getOperationValue() != null) {
                entity.setParentProductBagMapping(parent);
                entity.setOperation(request.getOperation());
                entity.setOperationValue(request.getOperationValue());
            }
        }
        return mapFromProductBagMapping(productBagMappingRepo.save(entity));
    }

    /**
     * getProductCategories - Retrieves all product categories.
     * <p>
     * Logic:
     * This method fetches all products that are not marked as deleted and maps them to ProductDTOs.
     *
     * @return A list of product categories as ProductDTOs.
     */
    public List<ProductDTO> getProductCategories() {
        return productsRepo.findAllByDeletedFalse().stream().map(this::mapFromProductEntity).toList();
    }

    /**
     * getAllProductCatalogue - Retrieves all product catalogues.
     * <p>
     * Logic:
     * This method fetches all products that are not marked as deleted and maps them to ProductCatalogue DTOs.
     *
     * @return A list of all product catalogues as ProductCatalogue objects.
     */
    public List<ProductCatalogue> getAllProductCatalogue() {
        return productsRepo.findAllByDeletedFalse().stream().map(this::mapToDTO).toList();
    }

    /**
     * updateProductCatalogue - Updates an existing product catalogue.
     * <p>
     * Logic:
     * This method retrieves a product by its ID and updates its name fields if they are not null.
     *
     * @param request The ProductCatalogue object containing the updated details.
     * @return The updated product catalogue as a ProductCatalogue object.
     * @throws EntityNotFoundException If the product is not found.
     */
    @Transactional
    public ProductCatalogue updateProductCatalogue(ProductCatalogue request) throws EntityNotFoundException {
        Products products = productsRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));
        PartialUpdateUtil.updateIfNotNull(request.getProductName(), products::setProductName);
        PartialUpdateUtil.updateIfNotNull(request.getProductNameHindi(), products::setProductNameHindi);
        Products finalProducts = productsRepo.save(products);
        return mapToDTO(finalProducts);
    }

    /**
     * deleteProductCatalogue - Deletes a product catalogue by marking it as deleted.
     * <p>
     * Logic:
     * This method retrieves a product by its ID, marks it as deleted, and saves it.
     *
     * @param id The ID of the product catalogue to be deleted.
     * @return The deleted product catalogue as a ProductCatalogue object.
     * @throws EntityNotFoundException If the product is not found.
     */
    @Transactional
    public ProductCatalogue deleteProductCatalogue(Long id) throws EntityNotFoundException {
        Products products = productsRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));
        products.setDeleted(true);
        Products finalProducts = productsRepo.save(products);
        return mapToDTO(finalProducts);
    }
}
