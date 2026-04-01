/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.inward.receipt;

import com.upheadmanagment.millmitra.dto.request_response.inward.receipt.ReceiptInformationDTO;
import com.upheadmanagment.millmitra.entity.settings.purchase.ReceiptInformation;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.inward.ReceiptInformationRepository;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReceiptInformationService extends BaseService {

    private final ReceiptInformationRepository receiptInformationRepository;

    public List<ReceiptInformationDTO> getAllReceipts() {
        return receiptInformationRepository.findAllByDeletedFalse().stream()
                .map(super::mapFromReceiptInformationEntity)
                .toList();
    }

    public ReceiptInformationDTO createReceipt(ReceiptInformationDTO request) {
        ReceiptInformation receiptInformation = modelMapper.map(request, ReceiptInformation.class);
        receiptInformation = receiptInformationRepository.save(receiptInformation);
        return mapFromReceiptInformationEntity(receiptInformation);
    }

    public ReceiptInformationDTO updateReceipt(ReceiptInformationDTO receiptInformation) throws EntityNotFoundException {
        ReceiptInformation existingReceipt = receiptInformationRepository.findById(receiptInformation.getId())
                .orElseThrow(() -> new EntityNotFoundException("Receipt not found with id: " + receiptInformation.getId()));
        PartialUpdateUtil.updateIfNotNull(receiptInformation.getCompanyName(), existingReceipt::setCompanyName);
        PartialUpdateUtil.updateIfNotNull(receiptInformation.getDispatchFrom(), existingReceipt::setDispatchFrom);
        PartialUpdateUtil.updateIfNotNull(receiptInformation.getCorpOffice(), existingReceipt::setCorpOffice);
        PartialUpdateUtil.updateIfNotNull(receiptInformation.getFssaiNumber(), existingReceipt::setFssaiNumber);
        PartialUpdateUtil.updateIfNotNull(receiptInformation.getGstinUin(), existingReceipt::setGstinUin);
        PartialUpdateUtil.updateIfNotNull(receiptInformation.getStateName(), existingReceipt::setStateName);
        PartialUpdateUtil.updateIfNotNull(receiptInformation.getStateCode(), existingReceipt::setStateCode);
        PartialUpdateUtil.updateIfNotNull(receiptInformation.getEmail(), existingReceipt::setEmail);
        PartialUpdateUtil.updateIfNotNull(receiptInformation.getPaymentSequence(), existingReceipt::setPaymentSequence);
        existingReceipt = receiptInformationRepository.save(existingReceipt);
        return mapFromReceiptInformationEntity(existingReceipt);
    }

    public void deleteReceipt(Long id) throws EntityNotFoundException {
        ReceiptInformation existingReceipt = receiptInformationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Receipt not found with id: " + id));
        existingReceipt.setDeleted(true);
        receiptInformationRepository.save(existingReceipt);
    }
}