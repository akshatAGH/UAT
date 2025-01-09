/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.TransactionDataDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.TransactionData;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.TransactionDataRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TransactionDataService {

    @Autowired
    private TransactionDataRepo transactionDataRepo;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private MassagesUtil massagesUtil;


    // Create Transaction data ---------------------------------------
    public TransactionDataDTO createTransactionDataDTO(TransactionDataDTO transactionDataDTO) throws InvalidArgumentException, AppException {
        TransactionData transactionData = modelMapper.map(transactionDataDTO, TransactionData.class);
        if (transactionDataRepo.transactionDataExist(transactionData.getBrokerId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("TransactionDataService.createTransactionDataDTO.InvalidArgumentException.message", null));
        }
        try {
            TransactionData saveTransactionData = transactionDataRepo.save(transactionData);
            return modelMapper.map(saveTransactionData, TransactionDataDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("TransactionDataService.createTransactionDataDTO.AppException.message", null));
        }
    }

    //    Get All TransactionData  List
//    public List<TransactionDataDTO> getTransactionData() {
//        List<TransactionData> transactionData = transactionDataRepo.findAll();
//        return transactionData.stream().map(data -> modelMapper.map(data, TransactionDataDTO.class)).collect(Collectors.toList());
//    }

    // Get all TransactionData with pagination
    public ContainWithPageInformation getTransactionData(int page, int size) {
        // Create Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<TransactionData> transactionDataPage = transactionDataRepo.findAll(pageable);

        // Convert each TransactionData entity to TransactionDataDTO
        List<TransactionDataDTO> transactionDataDTOs = transactionDataPage.getContent().stream()
                .map(transactionData -> modelMapper.map(transactionData, TransactionDataDTO.class))
                .collect(Collectors.toList());

        // Return response as a ContainWithPageInformation object
        return new ContainWithPageInformation(
                transactionDataDTOs,
                new Pagination(transactionDataPage.getNumber(), transactionDataPage.getTotalElements(), transactionDataPage.getTotalPages())
        );
    }



    //    Update TransactionData -------------------------------
    public TransactionDataDTO updateTransactionData(TransactionDataDTO transactionDataDTO) throws EntityNotFoundException {
        TransactionData oldTransData = transactionDataRepo.findById(transactionDataDTO.getBrokerId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("TransactionDataService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        oldTransData.setBrokerId(transactionDataDTO.getBrokerId());
        TransactionData updatedTransactionData = transactionDataRepo.save(oldTransData);
        return modelMapper.map(updatedTransactionData, TransactionDataDTO.class);
    }

//    Delete Transaction data---------------------------------------

    public TransactionDataDTO deleteTransactionData(TransactionDataDTO transactionDataDTO) throws EntityNotFoundException {

        TransactionData transactionData = transactionDataRepo.findById(transactionDataDTO.getBrokerId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("TransactionDataService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        transactionDataRepo.delete(transactionData);

        return modelMapper.map(transactionData, TransactionDataDTO.class);
    }


}
