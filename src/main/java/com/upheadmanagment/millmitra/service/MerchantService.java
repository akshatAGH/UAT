/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.MerchantDTO;
import com.upheadmanagment.millmitra.entity.Merchant;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.repository.MerchantRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class MerchantService {
    @Autowired
    private MerchantRepo merchantRepo;
    @Autowired
    private ModelMapper modelMapper;

    public MerchantDTO createMerchant(MerchantDTO merchantDTO) throws AppException {
        Merchant merchant = modelMapper.map(merchantDTO, Merchant.class);
        try {
            merchant = merchantRepo.save(merchant);
            return modelMapper.map(merchant, MerchantDTO.class);
        } catch (Exception e) {
            log.error("Error while saving merchant", e);
            throw new AppException("Error while saving merchant");
        }
    }

    public List<MerchantDTO> getAllMerchant() throws AppException {
        List<Merchant> merchant = merchantRepo.findAll();
        return merchant.stream().map(m -> modelMapper.map(m, MerchantDTO.class)).toList();
    }

    public MerchantDTO deleteMerchant(Long id) throws AppException {
        Merchant merchant = merchantRepo.findById(id).orElseThrow(() -> new AppException("Merchant not found"));
        merchantRepo.delete(merchant);
        return modelMapper.map(merchant, MerchantDTO.class);
    }
}
