/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.SaudaBookDTO;
import com.upheadmanagment.millmitra.dto.SaudaResponseDTO;
import com.upheadmanagment.millmitra.entity.Merchant;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.entity.SaudaResponse;
import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.MerchantRepo;
import com.upheadmanagment.millmitra.repository.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.SaudaResponseRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class SaudaService {
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private NotificationService notificationService;
    @Autowired
    private SaudaResponseRepo saudaResponseRepo;
    @Autowired
    private MerchantRepo merchantRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;

    public SaudaBookDTO createSauda(SaudaBookDTO saudaBookDTO) throws AppException, InvalidArgumentException {
        if (!NotificationRequestType.isTypeExist(saudaBookDTO.getRequestType())) {
            throw new InvalidArgumentException("Invalid request type");
        }
        SaudaBook saudaBook = SaudaBook.builder()
                .quantity(saudaBookDTO.getQuantity())
                .trucks(saudaBookDTO.getTrucks())
                .price(saudaBookDTO.getPrice())
                .deliveryDate(LocalDateTime.parse(saudaBookDTO.getDeliveryDate()))
                .state(saudaBookDTO.getState())
                .build();

        notificationService.sendNotification(NotificationRequestType.valueOf(saudaBookDTO.getRequestType()), saudaBookDTO.getMerchantIds());
        try {
            saudaBookRepo.save(saudaBook);
            return modelMapper.map(saudaBook, SaudaBookDTO.class);
        } catch (Exception e) {
            log.error("Error in creating Sauda", e);
            throw new AppException("Error in creating Sauda");
        }
    }

    public List<SaudaBookDTO> getAllSauda() throws AppException {
        List<SaudaBook> saudaBook = saudaBookRepo.findAll();
        return saudaBook.stream().map(s -> modelMapper.map(s, SaudaBookDTO.class)).toList();
    }


    public SaudaBookDTO deleteSauda(Long id) throws AppException {
        SaudaBook saudaBook = saudaBookRepo.findById(id).orElseThrow(() -> new AppException("Sauda not found"));
        saudaBookRepo.delete(saudaBook);
        return modelMapper.map(saudaBook, SaudaBookDTO.class);
    }

    public SaudaBookDTO makeRequest(SaudaResponseDTO saudaResponseDTO) throws AppException, EntityNotFoundException {
        SaudaBook saudaBook = saudaBookRepo.findById(saudaResponseDTO.getSaudaBookId()).orElseThrow(() -> new EntityNotFoundException("Sauda not found"));
        Merchant merchant = merchantRepo.findByWhatsappNumber(saudaResponseDTO.getWhatsappNumber()).orElseThrow(() -> new EntityNotFoundException("Merchant not found"));

        SaudaResponse saudaResponse = saudaResponseRepo.findBySaudaBookIdAndMerchantId(saudaBook.getId(), merchant.getId()).orElse(
                SaudaResponse.builder()
                        .saudaBookId(saudaBook.getId())
                        .merchantId(merchant.getId())
                        .inNegotiationProcess(false)
                        .build());
        saudaResponse.setState(saudaResponseDTO.getState());
        saudaResponse.setQuantity(saudaResponseDTO.getQuantity());
        saudaResponse.setMerchantStatus(saudaResponseDTO.getMerchantStatus().equalsIgnoreCase(ResponseStatus.REJECT.name())
                ? ResponseStatus.REJECT
                : (
                saudaResponseDTO.getMerchantRequestPrice().compareTo(saudaBook.getPrice()) < 0 // if merchant price is less than book price
                        ? ResponseStatus.ACCEPT
                        : ResponseStatus.NEGOTIATE
        ));
        saudaResponse.setMerchantRequestPrice(saudaResponseDTO.getMerchantRequestPrice());
        saudaResponse.setApproveStatus(ResponseStatus.PENDING);
        saudaResponseRepo.save(saudaResponse);
        return modelMapper.map(saudaBook, SaudaBookDTO.class);
    }

    public List<SaudaResponseDTO> getAllRequest(Long saudaBookId) {
        return saudaResponseRepo.findAllBySaudaBookId(saudaBookId).stream().map(saudaResponse -> modelMapper.map(saudaResponse, SaudaResponseDTO.class)).toList();
    }

    public SaudaResponseDTO purchaseExecutiveProcess(SaudaResponseDTO saudaResponseDTO) throws EntityNotFoundException, AppException {
        SaudaResponse saudaResponse = saudaResponseRepo.findById(saudaResponseDTO.getId()).orElseThrow(() -> new EntityNotFoundException("Sauda response not found"));
        saudaResponse.setApproveStatus(
                saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REJECT.name()) ? ResponseStatus.REJECT :
                        saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name()) ? ResponseStatus.COMMIT :
                                saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REQUEST.name()) ? ResponseStatus.REQUEST : ResponseStatus.PENDING);

        saudaResponse.setResponseTimeStamps(LocalDateTime.now());
        saudaResponse.setResponseBy(userAuthProvider.getUser().getId());
        saudaResponseRepo.save(saudaResponse);
        return modelMapper.map(saudaResponse, SaudaResponseDTO.class);
    }
}
