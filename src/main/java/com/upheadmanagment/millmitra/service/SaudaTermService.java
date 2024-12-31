/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.SaudaTermDTO;
import com.upheadmanagment.millmitra.entity.SaudaTerm;
import com.upheadmanagment.millmitra.enums.SaudaTermEnums;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.SaudaTermRepository;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class SaudaTermService {

    @Autowired
    SaudaTermRepository saudaTermRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private MassagesUtil massagesUtil;


    public SaudaTermDTO getByBhaavResponseId(Long bhaavResponseId) throws EntityNotFoundException {
        SaudaTerm saudaTerm = saudaTermRepository.findByBhaavResponseId(bhaavResponseId)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("SaudaTermService.getByBhaavResponseId.EntityNotFoundException.message", null));
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });
        return modelMapper.map(saudaTerm, SaudaTermDTO.class);
    }


    // Update SaudaTerm based on provided DTO
    public SaudaTermDTO updateSaudaTerm(SaudaTermDTO saudaTermDTO) throws EntityNotFoundException {
        SaudaTerm oldSaudaTermData = saudaTermRepository.findById(saudaTermDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("SaudaTermService.updateSaudaTerm.EntityNotFoundException.message", null));
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

        // Update properties if they are not null
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getWeightment(), oldSaudaTermData::setWeightment);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getFinalWeightment(), oldSaudaTermData::setFinalWeightment);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getPaymentTerm(), oldSaudaTermData::setPaymentTerm);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getPacking(), oldSaudaTermData::setPacking);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getFreight(), oldSaudaTermData::setFreight);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getSaudaRetention(), oldSaudaTermData::setSaudaRetention);

        SaudaTerm updatedSaudaTerm = saudaTermRepository.save(oldSaudaTermData);

        SaudaTermDTO responseSaudaTerm = modelMapper.map(updatedSaudaTerm, SaudaTermDTO.class);

        responseSaudaTerm.setWeightment(SaudaTermEnums.Weightment.valueOf(LanguageDetect.getFieldValue(responseSaudaTerm, "weightment")));
        responseSaudaTerm.setFinalWeightment(SaudaTermEnums.FinalWeightment.valueOf(LanguageDetect.getFieldValue(responseSaudaTerm, "finalWeightment")));
        responseSaudaTerm.setPaymentTerm(SaudaTermEnums.PaymentTerm.valueOf(LanguageDetect.getFieldValue(responseSaudaTerm, "paymentTerm")));
        responseSaudaTerm.setPacking(SaudaTermEnums.Packing.valueOf(LanguageDetect.getFieldValue(responseSaudaTerm, "packing")));
        responseSaudaTerm.setFreight(SaudaTermEnums.Freight.valueOf(LanguageDetect.getFieldValue(responseSaudaTerm, "freight")));

        return responseSaudaTerm;
    }

}
