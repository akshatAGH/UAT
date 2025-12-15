/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.setting.purchase;

import com.upheadmanagment.millmitra.dto.request_response.prices.WeightAndBagMarginPriceDTO;
import com.upheadmanagment.millmitra.entity.settings.purchase.WeightAndBagMarginPrice;
import com.upheadmanagment.millmitra.repository.setting.WeightAndBagMarginPriceRepo;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WeightAndBagMarginPriceService {
    @Autowired
    private WeightAndBagMarginPriceRepo weightAndBagMarginPriceRepo;
    @Autowired
    private ModelMapper modelMapper;

    /**
     * Adds a new WeightAndBagMarginPrice.
     *
     * @param weightAndBagMarginPriceDTO The DTO containing the details of the WeightAndBagMarginPrice to add.
     * @return The DTO of the saved WeightAndBagMarginPrice.
     */
    public WeightAndBagMarginPriceDTO addWeightAndBagMarginPrice(WeightAndBagMarginPriceDTO weightAndBagMarginPriceDTO) {
        WeightAndBagMarginPrice weightAndBagMarginPrice = modelMapper.map(weightAndBagMarginPriceDTO, WeightAndBagMarginPrice.class);
        weightAndBagMarginPrice = weightAndBagMarginPriceRepo.save(weightAndBagMarginPrice);
        return modelMapper.map(weightAndBagMarginPrice, WeightAndBagMarginPriceDTO.class);
    }

    /**
     * Updates an existing WeightAndBagMarginPrice.
     *
     * @param weightAndBagMarginPriceDTO The DTO containing the updated details of the WeightAndBagMarginPrice.
     * @return The DTO of the updated WeightAndBagMarginPrice.
     */
    public WeightAndBagMarginPriceDTO updateWeightAndBagMarginPrice(WeightAndBagMarginPriceDTO weightAndBagMarginPriceDTO) {
        WeightAndBagMarginPrice weightAndBagMarginPrice = modelMapper.map(weightAndBagMarginPriceDTO, WeightAndBagMarginPrice.class);
        weightAndBagMarginPrice = weightAndBagMarginPriceRepo.save(weightAndBagMarginPrice);
        return modelMapper.map(weightAndBagMarginPrice, WeightAndBagMarginPriceDTO.class);
    }

    /**
     * Deletes a WeightAndBagMarginPrice by its ID.
     *
     * @param id The ID of the WeightAndBagMarginPrice to delete.
     */
    public WeightAndBagMarginPriceDTO getWeightAndBagMarginPriceById(Long id) {
        WeightAndBagMarginPrice weightAndBagMarginPrice = weightAndBagMarginPriceRepo.findByIdAndDeletedFalse(id).orElse(null);
        return modelMapper.map(weightAndBagMarginPrice, WeightAndBagMarginPriceDTO.class);
    }

    /**
     * Retrieves all WeightAndBagMarginPrices.
     *
     * @return A list of DTOs representing all WeightAndBagMarginPrices.
     */
    public List<WeightAndBagMarginPriceDTO> getAllWeightAndBagMarginPrice() {
        List<WeightAndBagMarginPrice> weightAndBagMarginPrices = weightAndBagMarginPriceRepo.findByDeletedFalse();
        return weightAndBagMarginPrices.stream().map(this::mapFromEntity).toList();
    }

    /**
     * Maps a WeightAndBagMarginPrice entity to its corresponding DTO.
     *
     * @param weightAndBagMarginPrice The WeightAndBagMarginPrice entity to map.
     * @return The mapped WeightAndBagMarginPriceDTO.
     */
    public WeightAndBagMarginPriceDTO mapFromEntity(WeightAndBagMarginPrice weightAndBagMarginPrice) {
        return modelMapper.map(weightAndBagMarginPrice, WeightAndBagMarginPriceDTO.class);
    }


}
