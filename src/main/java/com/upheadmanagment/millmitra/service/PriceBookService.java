/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.PriceBookDTO;
import com.upheadmanagment.millmitra.entity.PriceBook;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.PriceBookRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class PriceBookService {
    @Autowired
    private ModelMapper mapper;
    @Autowired
    private PriceBookRepo priceBookRepo;
    @Autowired
    private StateRepo stateRepo;

    public PriceBookDTO save(PriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException {
        State state = stateRepo.findById(priceBookDTO.getStateId()).orElseThrow(() -> new InvalidArgumentException("State not found"));
        if (priceBookRepo.existsByStateId(state.getId()))
            throw new InvalidArgumentException("State present in price book");
        try {
            PriceBookDTO responseDTO = mapper.map(priceBookRepo.save(mapper.map(priceBookDTO, PriceBook.class)), PriceBookDTO.class);
            responseDTO.setStateName(state.getStateName());
            return responseDTO;
        } catch (Exception e) {
            throw new AppException("Invalid data");
        }
    }

    public PriceBookDTO update(PriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException {
        PriceBookDTO dto = mapper.map(priceBookRepo.findById(priceBookDTO.getId()).map(priceBook -> {
            priceBook.setPrice(priceBookDTO.getPrice());
            return priceBookRepo.save(priceBook);
        }).orElseThrow(() -> new InvalidArgumentException("Price book not found")), PriceBookDTO.class);
        dto.setStateName(stateRepo.findById(dto.getStateId()).orElse(State.builder().build()).getStateName());
        return dto;
    }

//    public List<PriceBookDTO> getAll() {
//        return priceBookRepo.findAll().stream().map(priceBook -> {
//            PriceBookDTO priceBookDTO = mapper.map(priceBook, PriceBookDTO.class);
//            priceBookDTO.setStateName(stateRepo.findById(priceBook.getStateId()).orElse(State.builder().build()).getStateName());
//            return priceBookDTO;
//        }).toList();
//    }

    public Map<String, Object> getAll(int page, int size) {
        // Create Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<PriceBook> priceBookPage = priceBookRepo.findAll(pageable);

        // Convert each PriceBook entity to PriceBookDTO
        List<PriceBookDTO> priceBookDTOs = priceBookPage.getContent().stream().map(priceBook -> {
            PriceBookDTO priceBookDTO = mapper.map(priceBook, PriceBookDTO.class);

            // Map State entity to get State Name
            priceBookDTO.setStateName(
                    stateRepo.findById(priceBook.getStateId())
                            .orElse(State.builder().build()) // Default empty State if not found
                            .getStateName()
            );

            return priceBookDTO; // Return the mapped DTO
        }).toList();

        // Return response as a Map
        return Map.of(
                "Content", priceBookDTOs,
                "currentPage", priceBookPage.getNumber() + 1,
                "totalItems", priceBookPage.getTotalElements(),
                "totalPages", priceBookPage.getTotalPages()
        );
    }

}
