/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.sauda.purchase;

import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaTermDTO;
import com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaTerm;
import com.upheadmanagment.millmitra.enums.purchase.SaudaTermEnums;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaTermRepository;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SaudaTermService {

    @Autowired
    SaudaTermRepository saudaTermRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private MassagesUtil massagesUtil;

    /**
     * getByBhaavResponseId - Retrieves a SaudaTerm by BhaavResponse ID.
     * <p>
     * Logic:
     * Fetches the SaudaTerm entity associated with the given BhaavResponse ID and maps it to a DTO.
     *
     * @param bhaavResponseId The ID of the BhaavResponse to fetch the SaudaTerm for.
     * @return The SaudaTermDTO containing the details of the SaudaTerm.
     * @throws EntityNotFoundException If the SaudaTerm is not found for the given BhaavResponse ID.
     */
    public SaudaTermDTO getByBhaavResponseId(Long bhaavResponseId) throws EntityNotFoundException {
        var activeTerms = saudaTermRepository.findAllByBhaavResponseIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(bhaavResponseId);
        if (activeTerms.size() > 1) {
            log.warn("Multiple active sauda_term rows found for bhaavResponseId={}, using the latest row", bhaavResponseId);
        }
        SaudaTerm saudaTerm = activeTerms.stream().findFirst().orElse(null);
        if (saudaTerm == null) {
            saudaTerm = saudaTermRepository.findFirstByBhaavResponseIdOrderByDeletedAscUpdatedAtDescIdDesc(bhaavResponseId).orElse(null);
        }
        if (saudaTerm == null) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("SaudaTermService.getByBhaavResponseId.EntityNotFoundException.message", null));
        }
        return modelMapper.map(saudaTerm, SaudaTermDTO.class);
    }

    /**
     * updateSaudaTerm - Updates an existing SaudaTerm.
     * <p>
     * Logic:
     * Fetches the existing SaudaTerm entity, updates its properties based on the provided DTO, and saves the updated entity.
     *
     * @param saudaTermDTO The DTO containing the updated details of the SaudaTerm.
     * @return The updated SaudaTermDTO with the new details.
     * @throws EntityNotFoundException If the SaudaTerm is not found for the given ID.
     */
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
