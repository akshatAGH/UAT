/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.controllers.tally;

import com.upheadmanagment.millmitra.controllers.BaseController;
import com.upheadmanagment.millmitra.dto.request_response.GlobalResponse;
import com.upheadmanagment.millmitra.dto.request_response.tally.StockItemDTO;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.tally.StockItemService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(BaseController.BASE_URL + "/stock-item")
public class StockItemController {

    private static final String successMessage = "global.success.message";

    @Autowired
    private StockItemService stockItemService;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * Create or update StockItems.
     *
     * @param stockItemDTOs the list of DTOs containing stock item details
     * @return ResponseEntity containing a GlobalResponse with the created/updated StockItemDTOs
     * @implNote No authentication required for this endpoint.
     * @apiNote {@code POST /api/v1/mill-mitra/stock-item/create-or-update}
     */
    @PostMapping("/create-or-update")
    public ResponseEntity<Object> createOrUpdateStockItems(@RequestBody List<StockItemDTO> stockItemDTOs) {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockItemService.createOrUpdateStockItems(stockItemDTOs));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Get all StockItems.
     *
     * @return ResponseEntity containing a GlobalResponse with the list of all stock items
     * @implNote No authentication required for this endpoint.
     * @apiNote {@code GET /api/v1/mill-mitra/stock-item/get}
     */
    @GetMapping("/get")
    public ResponseEntity<Object> getAllStockItems() {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockItemService.getAllStockItems());
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Delete StockItem by ID.
     *
     * @param id the ID of the stock item to be deleted
     * @return ResponseEntity containing a GlobalResponse with the deleted StockItemDTO
     * @apiNote {@code DELETE /api/v1/mill-mitra/stock-item/delete}
     * @throws InvalidArgumentException if the provided ID is invalid
     * @throws EntityNotFoundException  if no stock item is found for the given ID
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteStockItem(@Valid @RequestParam(name = "id") Long id)
            throws InvalidArgumentException, EntityNotFoundException {
        GlobalResponse<Object> response = new GlobalResponse<>();
        response.setData(stockItemService.deleteStockItem(id));
        response.setStatus(HttpStatus.OK.value());
        response.setMessage(massagesUtil.languageProcess(successMessage, null));
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}

