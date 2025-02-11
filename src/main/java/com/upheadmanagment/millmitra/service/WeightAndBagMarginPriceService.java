/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.WeightAndBagMarginPriceDTO;
import com.upheadmanagment.millmitra.entity.WeightAndBagMarginPrice;
import com.upheadmanagment.millmitra.repository.WeightAndBagMarginPriceRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

// TODO: Check if anythingmore is needed
@Service
public class WeightAndBagMarginPriceService {
    @Autowired
    private WeightAndBagMarginPriceRepo weightAndBagMarginPriceRepo;
    @Autowired
    private ModelMapper modelMapper;

    public WeightAndBagMarginPriceDTO addWeightAndBagMarginPrice(WeightAndBagMarginPriceDTO weightAndBagMarginPriceDTO) {
        WeightAndBagMarginPrice weightAndBagMarginPrice = modelMapper.map(weightAndBagMarginPriceDTO, WeightAndBagMarginPrice.class);
        weightAndBagMarginPrice = weightAndBagMarginPriceRepo.save(weightAndBagMarginPrice);
        return modelMapper.map(weightAndBagMarginPrice, WeightAndBagMarginPriceDTO.class);
    }

    public WeightAndBagMarginPriceDTO updateWeightAndBagMarginPrice(WeightAndBagMarginPriceDTO weightAndBagMarginPriceDTO) {
        WeightAndBagMarginPrice weightAndBagMarginPrice = modelMapper.map(weightAndBagMarginPriceDTO, WeightAndBagMarginPrice.class);
        weightAndBagMarginPrice = weightAndBagMarginPriceRepo.save(weightAndBagMarginPrice);
        return modelMapper.map(weightAndBagMarginPrice, WeightAndBagMarginPriceDTO.class);
    }

    public WeightAndBagMarginPriceDTO getWeightAndBagMarginPriceById(Long id) {
        WeightAndBagMarginPrice weightAndBagMarginPrice = weightAndBagMarginPriceRepo.findByIdAndDeletedFalse(id).orElse(null);
        return modelMapper.map(weightAndBagMarginPrice, WeightAndBagMarginPriceDTO.class);
    }

    public List<WeightAndBagMarginPriceDTO> getAllWeightAndBagMarginPrice() {
        List<WeightAndBagMarginPrice> weightAndBagMarginPrices = weightAndBagMarginPriceRepo.findAllAndDeletedFalse();
        return weightAndBagMarginPrices.stream().map(this::mapFromEntity).toList();
    }

    public WeightAndBagMarginPriceDTO mapFromEntity(WeightAndBagMarginPrice weightAndBagMarginPrice) {
        return modelMapper.map(weightAndBagMarginPrice, WeightAndBagMarginPriceDTO.class);
    }



}
