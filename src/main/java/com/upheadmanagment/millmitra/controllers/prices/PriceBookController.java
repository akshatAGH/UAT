/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.prices;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.PriceBookDTO;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.prices.PriceBookService;
import com.upheadmanagment.millmitra.telemetry.annotation.TrackFeature;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/price-book")
public class PriceBookController {
    @Autowired
    private PriceBookService priceBookService;
    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Creates a new price book.
     *
     * @param priceBookDTO the PriceBookDTO containing details for the price book to be created
     * @return ResponseEntity containing a GlobalResponse with the created price book details
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if the entity is not found
     * @implNote This endpoint allows the creation of a new price book in the system.
     * @apiNote {@code POST /api/v1/mill-mitra/price-book/create}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createPriceBook(@RequestBody @Valid PriceBookDTO priceBookDTO) throws AppException, InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.CREATED.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.save(priceBookDTO));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Updates an existing price book.
     *
     * @param priceBookDTO the PriceBookDTO containing updated details for the price book
     * @return ResponseEntity containing a GlobalResponse with the updated price book details
     * @throws AppException             if an application-specific error occurs
     * @throws InvalidArgumentException if the provided arguments are invalid
     * @throws EntityNotFoundException  if the entity is not found
     * @implNote This endpoint allows the update of an existing price book in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/price-book/update}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/update")
    @TrackFeature("PRICE_BOOK_UPDATE")
    public ResponseEntity<Object> updatePriceBook(@RequestBody @Valid PriceBookDTO priceBookDTO) throws AppException, InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.update(priceBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Batch updates a list of price books.
     *
     * @param priceBookDTO the list of PriceBookDTO containing details for the price books to be updated
     * @return ResponseEntity containing a GlobalResponse with the updated price book details
     * @implNote This endpoint allows batch updating of multiple price books in the system.
     * @apiNote {@code PUT /api/v1/mill-mitra/price-book/batch-update}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/batch-update") // TODO: APP USE
    @TrackFeature("PRICE_BOOK_BATCH_UPDATE")
    public ResponseEntity<Object> batchUpdatePriceBook(@RequestBody List<PriceBookDTO> priceBookDTO) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.batchUpdate(priceBookDTO));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all price books.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all price books
     * @implNote This endpoint fetches all price books available in the system.
     * @apiNote {@code GET /api/v1/mill-mitra/price-book/all}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/all") // TODO: APP USE
    public ResponseEntity<Object> getAllPriceBooks() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.getAll());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all price books in a specific format.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all price books in the specified format
     * @implNote This endpoint fetches all price books available in the system in a specific format.
     * @apiNote {@code GET /api/v1/mill-mitra/price-book/get-in-format}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/get-in-format")
    public ResponseEntity<Object> getAllInFormatPriceBooks() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.getAllInFormat());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Retrieves all price books in APK format.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all price books in APK format
     * @implNote This endpoint fetches all price books available in the system in APK format.
     * @apiNote {@code GET /api/v1/mill-mitra/price-book/apk/get-in-format}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @GetMapping("/apk/get-in-format") // TODO: APP USE
    public ResponseEntity<Object> getAllInFormatPriceBooksAPK() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.getAllInFormatAPK());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Deletes a price book by its ID.
     *
     * @param id the ID of the price book to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deletion status
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws AppException             if an application-specific error occurs
     * @implNote This endpoint allows the deletion of a price book from the system.
     * @apiNote {@code DELETE /api/v1/mill-mitra/price-book/delete?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deletePriceBooks(@RequestParam(name = "id") Long id) throws InvalidArgumentException, AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.delete(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Reverts a price book to its previous version.
     *
     * @param id the ID of the price book to be reverted
     * @return ResponseEntity containing a GlobalResponse with the reverted price book details
     * @throws AppException if an application-specific error occurs
     * @implNote This endpoint allows reverting a price book to its previous version.
     * @apiNote {@code PUT /api/v1/mill-mitra/price-book/revert?id={id}}
     * @author SUNIT MAL
     * @since 21-07-25
     */
    @PutMapping("/revert")
    @TrackFeature("PRICE_BOOK_REVERT")
    public ResponseEntity<Object> revertPriceBook(@RequestParam Long id) throws AppException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess("global.success.message", null));
        response.setData(priceBookService.revertToPreviousVersion(id));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}
