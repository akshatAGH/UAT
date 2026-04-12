    /*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

    package com.upheadmanagment.millmitra.controllers.setting;

    import com.upheadmanagment.millmitra.controllers.BaseController;
    import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
    import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductCatalogue;
    import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDTO;
    import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
    import com.upheadmanagment.millmitra.service.setting.sales.ProductService;
    import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
    import com.upheadmanagment.millmitra.utils.MassagesUtil;
    import lombok.extern.slf4j.Slf4j;
    import org.springframework.beans.factory.annotation.Autowired;
    import org.springframework.http.HttpStatus;
    import org.springframework.http.ResponseEntity;
    import org.springframework.web.bind.annotation.*;

    import java.util.List;

    @Slf4j
    @RestController
    @RequestMapping(BaseController.BASE_URL + "/product")
    public class ProductController {
        @Autowired
        private ProductService productService;
        @Autowired
        private MassagesUtil massagesUtil;

        /**
         * Retrieves all products.
         *
         * @param internalProduct flag to filter internal products (default is false)
         * @return ResponseEntity containing a GlobalResponse with the list of all products
         * @implNote This endpoint fetches all products from the system.
         * @apiNote {@code GET /api/v1/mill-mitra/product/get-all?internalProduct=false}
         * @author SUNIT MAL
         * @since 21-07-25
         */
        @GetMapping("/get-all") // TODO: APP USE
        public ResponseEntity<Object> getAllProduct(@RequestParam(name = "internalProduct",
                required = false, defaultValue = "false") boolean internalProduct) {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.getAllProducts(internalProduct));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        /**
         * Retrieves all product SKUs.
         *
         * @return ResponseEntity containing a GlobalResponse with the list of all product SKUs
         * @implNote This endpoint fetches all product SKUs from the system.
         * @apiNote {@code GET /api/v1/mill-mitra/product/get-productSku}
         * @author SUNIT MAL
         * @since 21-07-25
         */
        @GetMapping("/get-productSku") // TODO: APP USE
        public ResponseEntity<Object> getAllProductSku() {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.getAllProductsSKU());
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        /**
         * Creates a new product.
         *
         * @param productDTO the ProductDTO containing details for the product to be created
         * @return ResponseEntity containing a GlobalResponse with the created product details
         * @implNote This endpoint allows the creation of a new product in the system.
         * @apiNote {@code POST /api/v1/mill-mitra/product/create}
         * @author SUNIT MAL
         * @since 21-07-25
         */
        @PostMapping("/create")
        @TrackFeature("PRODUCT_CREATE")
        public ResponseEntity<Object> createProduct(@RequestBody ProductDTO productDTO) {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.createProduct(productDTO));
            response.setStatus(HttpStatus.CREATED.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.CREATED);
        }

        /**
         * Updates an existing product.
         *
         * @param productDTO the ProductDTO containing updated details for the product
         * @return ResponseEntity containing a GlobalResponse with the updated product details
         * @throws EntityNotFoundException if the product to be updated is not found
         * @implNote This endpoint allows the update of an existing product in the system.
         * @apiNote {@code PUT /api/v1/mill-mitra/product/update}
         * @author SUNIT MAL
         * @since 21-07-25
         */
        @PutMapping("/update")
        @TrackFeature("PRODUCT_UPDATE")
        public ResponseEntity<Object> updateProduct(@RequestBody ProductDTO productDTO) throws EntityNotFoundException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.updateProductBagMapping(productDTO));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        /**
         * Bulk updates a list of products.
         *
         * @param productDTO the list of ProductDTO containing details for the products to be updated
         * @return ResponseEntity containing a GlobalResponse with the updated product details
         * @implNote This endpoint allows batch updating of multiple products in the system.
         * @apiNote {@code PUT /api/v1/mill-mitra/product/update-all}
         * @author SUNIT MAL
         * @since 21-07-25
         */
        @PutMapping("/update-all")
        @TrackFeature("PRODUCT_BULK_UPDATE")
        public ResponseEntity<Object> updateBulkProduct(@RequestBody List<ProductDTO> productDTO) {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.bulkUpdateProduct(productDTO));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        /**
         * Retrieves a product by its ID.
         *
         * @param requestId the ID of the product to be retrieved
         * @return ResponseEntity containing a GlobalResponse with the product details
         * @throws EntityNotFoundException if no product is found with the given ID
         * @implNote This endpoint fetches a product record based on the provided ID.
         * @apiNote {@code GET /api/v1/mill-mitra/product/get-by-id?requestId={requestId}}
         * @author SUNIT MAL
         * @since 21-07-25
         */
        @GetMapping("/get-by-id")
        public ResponseEntity<Object> getProductById(@RequestParam Long requestId) throws EntityNotFoundException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.getProductById(requestId));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        /**
         * Deletes a product by its ID.
         *
         * @param productId the ID of the product to be deleted
         * @return ResponseEntity containing a GlobalResponse with the deletion status
         * @throws EntityNotFoundException if no product is found with the given ID
         * @implNote This endpoint allows the deletion of a product record in the system.
         * @apiNote {@code DELETE /api/v1/mill-mitra/product/delete?productId={productId}}
         * @author SUNIT MAL
         * @since 21-07-25
         */
        @DeleteMapping("/delete")
        public ResponseEntity<Object> deleteProduct(@RequestParam Long productId) throws EntityNotFoundException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.deleteProduct(productId));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        /**
         * Retrieves logs grouped by date.
         *
         * @return ResponseEntity containing a GlobalResponse with the logs grouped by date
         * @implNote This endpoint fetches logs and groups them by date.
         * @apiNote {@code GET /api/v1/mill-mitra/product/get-logs-grouped-by-date}
         * @author SUNIT MAL
         * @since 21-07-25
         */
        @GetMapping("/get-logs-grouped-by-date")
        public ResponseEntity<Object> getLogsGroupedByDate() {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.getLogsGroupedByDate());
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        /**
         * Retrieves all product categories.
         *
         * @return ResponseEntity containing a GlobalResponse with the list of all product categories
         * @implNote This endpoint fetches all product categories from the system.
         * @apiNote {@code GET /api/v1/mill-mitra/product/get-all-product-categories}
         * @author SUNIT MAL
         * @since 21-07-25
         */
        @GetMapping("/get-all-product-categories")
        public ResponseEntity<Object> getAllProductCategories() {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.getProductCategories());
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        /**
         * Retrieves all product catalogues.
         *
         * @return ResponseEntity containing a GlobalResponse with the list of all product catalogues
         * @implNote This endpoint fetches all product catalogues from the system.
         * @apiNote {@code GET /api/v1/mill-mitra/product/get-product-categories}
         * @author SUNIT MAL
         * @since 11-12-25
         */
        @GetMapping("/get-product-categories")
        public ResponseEntity<Object> getProductCatalogue() {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.getAllProductCatalogue());
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        /**
         * Updates an existing product catalogue.
         *
         * @param productCatalogue the ProductCatalogue object containing updated details
         * @return ResponseEntity containing a GlobalResponse with the updated product catalogue
         * @throws EntityNotFoundException if the product catalogue to be updated is not found
         * @implNote This endpoint allows the update of an existing product catalogue in the system.
         * @apiNote {@code POST /api/v1/mill-mitra/product/update-product-categories}
         * @author SUNIT MAL
         * @since 11-12-25
         */
        @PostMapping("/update-product-categories")
        @TrackFeature("PRODUCT_UPDATE_CATEGORIES")
        public ResponseEntity<Object> updateProductCatalogue(@RequestBody ProductCatalogue productCatalogue) throws EntityNotFoundException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.updateProductCatalogue(productCatalogue));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        /**
         * Deletes a product catalogue by its ID.
         *
         * @param id the ID of the product catalogue to be deleted
         * @return ResponseEntity containing a GlobalResponse with the deleted product catalogue
         * @throws EntityNotFoundException if no product catalogue is found with the given ID
         * @implNote This endpoint allows the soft deletion of a product catalogue record in the system.
         * @apiNote {@code DELETE /api/v1/mill-mitra/product/delete-product-catalogue?id={id}}
         * @author SUNIT MAL
         * @since 11-12-25
         */
        @DeleteMapping("/delete-product-catalogue")
        public ResponseEntity<Object> deleteProductCatalogue(@RequestParam Long id) throws EntityNotFoundException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.deleteProductCatalogue(id));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }
    }
