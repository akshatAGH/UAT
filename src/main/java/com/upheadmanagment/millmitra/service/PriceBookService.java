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
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.PriceBookRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PriceBookService {
    @Autowired
    private ModelMapper mapper;
    @Autowired
    private PriceBookRepo priceBookRepo;

    public PriceBookDTO save(PriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException {
        if (priceBookRepo.existsByStateName(priceBookDTO.getStateName())) {
            throw new InvalidArgumentException("State already exists");
        } else {
            try {
                return mapper.map(priceBookRepo.save(mapper.map(priceBookDTO, PriceBook.class)), PriceBookDTO.class);
            } catch (Exception e) {
                throw new AppException("Invalid data");
            }
        }
    }

    public PriceBookDTO update(PriceBookDTO priceBookDTO) throws InvalidArgumentException, AppException {
        return mapper.map(priceBookRepo.findById(priceBookDTO.getId()).map(priceBook -> {
            priceBook.setPrice(priceBookDTO.getPrice());
            return priceBookRepo.save(priceBook);
        }).orElseThrow(() -> new InvalidArgumentException("Price book not found")), PriceBookDTO.class);
    }

    public List<PriceBookDTO> getAll() {
        return priceBookRepo.findAll().stream().map(priceBook -> mapper.map(priceBook, PriceBookDTO.class)).toList();
    }
}
