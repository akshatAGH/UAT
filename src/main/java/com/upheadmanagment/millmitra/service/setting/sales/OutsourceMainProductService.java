/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.setting.sales;

import com.upheadmanagment.millmitra.dto.request_response.setting.product.OutsourceMainProductDTO;
import com.upheadmanagment.millmitra.entity.settings.OutsourceMainProduct;
import com.upheadmanagment.millmitra.entity.settings.Products;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.setting.OutsourceMainProductRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductsRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class OutsourceMainProductService extends BaseService {
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private OutsourceMainProductRepo outsourceMainProductRepo;
    @Autowired
    private ProductsRepo productsRepo;

    /**
     * createOutsourceMainProduct - Creates a new outsource main product.
     * <p>
     * Logic:
     * This method checks if an outsource main product with the same product and bag weight exists and is marked as deleted.
     * If found, it reuses the outsource main product; otherwise, it creates a new outsource main product entity.
     *
     * @param request The DTO containing the details of the outsource main product to be created.
     * @return The created outsource main product as a OutsourceMainProductDTO.
     */
    @Transactional
    public OutsourceMainProductDTO createOutsourceMainProduct(OutsourceMainProductDTO request) {
        Products products;
        if (request.getId() != null) {
            products = productsRepo.findByIdAndDeletedFalse(request.getProduct().getId()).orElse(
                    productsRepo.findByProductNameIgnoreCaseAndDeletedFalse(request.getProduct().getProductName()).orElse(modelMapper.map(request.getProduct(), Products.class))
            );
        } else {
            products = productsRepo.findByProductNameIgnoreCaseAndDeletedFalse(request.getProduct().getProductName()).orElse(modelMapper.map(request.getProduct(), Products.class));
        }
        products.setDeleted(false);
        Products finalProducts = productsRepo.save(products);

        OutsourceMainProduct outsourceMainProduct = outsourceMainProductRepo
                .findByProductAndBagWeight(finalProducts, request.getBagWeight().doubleValue())
                .orElseGet(() -> OutsourceMainProduct.builder()
                        .product(finalProducts)
                        .bagWeight(request.getBagWeight().doubleValue())
                        .gstPercentage(request.getGstPercentage())
                        .build());

        outsourceMainProduct.setDeleted(false);
        outsourceMainProduct.setProduct(finalProducts);
        outsourceMainProduct.setBagWeight(request.getBagWeight().doubleValue());
        if (request.getGstPercentage() != null) {
            outsourceMainProduct.setGstPercentage(request.getGstPercentage());
        }

        outsourceMainProduct = outsourceMainProductRepo.save(outsourceMainProduct);
        return mapToDTO(outsourceMainProduct);
    }

    /**
     * updateOutsourceMainProduct - Updates an existing outsource main product.
     * <p>
     * Logic:
     * This method retrieves an outsource main product by its ID and updates its fields if they are not null.
     *
     * @param request The DTO containing the updated details of the outsource main product.
     * @return The updated outsource main product as a OutsourceMainProductDTO.
     * @throws EntityNotFoundException If the outsource main product is not found.
     */
    @Transactional
    public OutsourceMainProductDTO updateOutsourceMainProduct(OutsourceMainProductDTO request) throws EntityNotFoundException {
        OutsourceMainProduct outsourceMainProduct = outsourceMainProductRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));

        if (request.getProduct() != null && request.getProduct().getId() != null) {
            Products product = productsRepo.findByIdAndDeletedFalse(request.getProduct().getId())
                    .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));
            outsourceMainProduct.setProduct(product);
        }

        if (request.getBagWeight() != null) {
            outsourceMainProduct.setBagWeight(request.getBagWeight().doubleValue());
        }

        PartialUpdateUtil.updateIfNotNull(request.getGstPercentage(), outsourceMainProduct::setGstPercentage);

        outsourceMainProduct = outsourceMainProductRepo.save(outsourceMainProduct);
        return mapToDTO(outsourceMainProduct);
    }

    /**
     * bulkUpdateOutsourceMainProduct - Updates multiple outsource main products in bulk.
     * <p>
     * Logic:
     * This method iterates through a list of outsource main product DTOs and updates each one.
     * If a product is not found, it throws an exception.
     *
     * @param productList The list of outsource main product DTOs to be updated.
     * @return A list of updated outsource main products as OutsourceMainProductDTOs.
     */
    @Transactional
    public List<OutsourceMainProductDTO> bulkUpdateOutsourceMainProduct(List<OutsourceMainProductDTO> productList) {
        List<OutsourceMainProductDTO> updatedProducts = new ArrayList<>();
        for (OutsourceMainProductDTO productDTO : productList) {
            try {
                updatedProducts.add(updateOutsourceMainProduct(productDTO));
            } catch (EntityNotFoundException e) {
                throw new RuntimeException(e);
            }
        }
        return updatedProducts;
    }

    /**
     * getAllOutsourceMainProducts - Retrieves all outsource main products.
     * <p>
     * Logic:
     * This method retrieves all outsource main products that are not deleted.
     *
     * @return A list of outsource main products as OutsourceMainProductDTOs.
     */
    public List<OutsourceMainProductDTO> getAllOutsourceMainProducts() {
        List<OutsourceMainProduct> products = outsourceMainProductRepo.findAllByDeletedFalse();
        return products.stream().map(this::mapToDTO).toList();
    }

    /**
     * getOutsourceMainProductById - Retrieves an outsource main product by its ID.
     * <p>
     * Logic:
     * This method fetches an outsource main product by its ID and ensures it is not marked as deleted.
     *
     * @param id The ID of the outsource main product to be retrieved.
     * @return The outsource main product as a OutsourceMainProductDTO.
     * @throws EntityNotFoundException If the outsource main product is not found.
     */
    public OutsourceMainProductDTO getOutsourceMainProductById(Long id) throws EntityNotFoundException {
        OutsourceMainProduct outsourceMainProduct = outsourceMainProductRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));
        return mapToDTO(outsourceMainProduct);
    }

    /**
     * deleteOutsourceMainProduct - Deletes an outsource main product by marking it as deleted.
     * <p>
     * Logic:
     * This method retrieves an outsource main product by its ID and marks it as deleted.
     *
     * @param id The ID of the outsource main product to be deleted.
     * @return The deleted outsource main product as a OutsourceMainProductDTO.
     * @throws EntityNotFoundException If the outsource main product is not found.
     */
    @Transactional
    public OutsourceMainProductDTO deleteOutsourceMainProduct(Long id) throws EntityNotFoundException {
        OutsourceMainProduct outsourceMainProduct = outsourceMainProductRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductService.Global.EntityNotFoundException.message", null)));

        outsourceMainProduct.setDeleted(true);
        outsourceMainProduct = outsourceMainProductRepo.save(outsourceMainProduct);
        return mapToDTO(outsourceMainProduct);
    }
}
