    /*
     * Copyright (c) Uphead Management 2025.  All rights reserved.
     * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
     * including photocopying, recording, or other electronic or mechanical methods.
     */

    package com.upheadmanagment.millmitra.controllers;

    import com.upheadmanagment.millmitra.dto.GlobalResponse;
    import com.upheadmanagment.millmitra.dto.ProductDTO;
    import com.upheadmanagment.millmitra.exception.AppException;
    import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
    import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
    import com.upheadmanagment.millmitra.service.ProductService;
    import com.upheadmanagment.millmitra.utils.MassagesUtil;
    import io.swagger.v3.oas.annotations.tags.Tag;
    import lombok.extern.slf4j.Slf4j;
    import org.springframework.beans.factory.annotation.Autowired;
    import org.springframework.http.HttpStatus;
    import org.springframework.http.ResponseEntity;
    import org.springframework.web.bind.annotation.*;

    import java.math.BigDecimal;
    import java.util.List;

    @Slf4j
    @RestController
    @RequestMapping("/api/v1/mill-mitra/product")
    @Tag(name = "Product APIs")
    public class ProductController {
        @Autowired
        private ProductService productService;
        @Autowired
        private MassagesUtil massagesUtil;

        @GetMapping("/get-all")
        public ResponseEntity<Object> getAllProduct(@RequestParam(name = "internalProduct",
                required = false, defaultValue = "false") boolean internalProduct) throws InvalidArgumentException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.getAllProducts(internalProduct));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        @PostMapping("/create")
        public ResponseEntity<Object> createProduct(@RequestBody ProductDTO productDTO) throws InvalidArgumentException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.createProduct(productDTO));
            response.setStatus(HttpStatus.CREATED.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.CREATED);
        }

        @PutMapping("/update")
        public ResponseEntity<Object> updateProduct(@RequestBody ProductDTO productDTO) throws InvalidArgumentException, EntityNotFoundException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.updateProduct(productDTO));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        @PutMapping("/update-all")
        public ResponseEntity<Object> updateBulkProduct(@RequestBody List<ProductDTO> productDTO) throws InvalidArgumentException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.bulkUpdateProduct(productDTO));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        @GetMapping("/get-by-id")
        public ResponseEntity<Object> getProductById(@RequestParam Long requestId) throws InvalidArgumentException, EntityNotFoundException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.getProductById(requestId));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        @DeleteMapping("/delete")
        public ResponseEntity<Object> deleteProduct(@RequestParam Long productId) throws InvalidArgumentException, EntityNotFoundException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.deleteProduct(productId));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        @PutMapping("/add-quantity")
        public ResponseEntity<Object> addQuantity(@RequestParam Long productId, @RequestParam BigDecimal addedQuantity)
                throws InvalidArgumentException, EntityNotFoundException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.addProductQuantity(productId, addedQuantity));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        @PutMapping("/revert-doc")
        public ResponseEntity<Object> revertDoc(@RequestParam Long productId)
                throws InvalidArgumentException, AppException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.revertToPreviousVersion(productId));
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

        @GetMapping("/get-logs-grouped-by-date")
        public ResponseEntity<Object> getLogsGroupedByDate() throws InvalidArgumentException {
            GlobalResponse<Object> response = new GlobalResponse<>();
            response.setData(productService.getLogsGroupedByDate());
            response.setStatus(HttpStatus.OK.value());
            response.setMessage(massagesUtil.languageProcess("global.success.message", null));
            return new ResponseEntity<>(response, HttpStatus.OK);
        }

    }
