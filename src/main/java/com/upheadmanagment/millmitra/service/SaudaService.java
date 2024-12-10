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
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.entity.Merchant;
import com.upheadmanagment.millmitra.entity.SaudaBook;
import com.upheadmanagment.millmitra.entity.SaudaResponse;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.enums.MassageStatus;
import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.MerchantRepo;
import com.upheadmanagment.millmitra.repository.SaudaBookRepo;
import com.upheadmanagment.millmitra.repository.SaudaResponseRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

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
    @Autowired
    private StateRepo stateRepo;

    public SaudaBookDTO createSauda(SaudaBookDTO saudaBookDTO) throws AppException, InvalidArgumentException, EntityNotFoundException {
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

        try {
            saudaBook = saudaBookRepo.save(saudaBook);
        } catch (Exception e) {
            log.error("Error in creating Sauda", e);
            throw new AppException("Error in creating Sauda");
        }
        notificationService.sendNotification(NotificationRequestType.valueOf(saudaBookDTO.getRequestType()), saudaBookDTO.getMerchantIds(), saudaBook);
        SaudaBookDTO responseDTO = modelMapper.map(saudaBook, SaudaBookDTO.class);
        responseDTO.setStateName(modelMapper.map(stateRepo.findById(saudaBook.getState()).orElseThrow(() -> new EntityNotFoundException("State not found")), StateDTO.class));
        return responseDTO;
    }

//    public List<SaudaBookDTO> getAllSauda() throws AppException {
//        List<SaudaBook> saudaBook = saudaBookRepo.findAll();
//        return saudaBook.stream().map(s -> {
//            SaudaBookDTO dto = modelMapper.map(s, SaudaBookDTO.class);
//            dto.setStateName(modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> {
//                log.info("state not found id: {}", s.getState());
//                return State.builder().build();
//            }), StateDTO.class));
//            return dto;
//        }).toList();
//    }

    public Map<String, Object> getAllSauda(int page, int size) {
        // Create Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<SaudaBook> saudaBookPage = saudaBookRepo.findAll(pageable);

        // Convert each SaudaBook entity to SaudaBookDTO
        List<SaudaBookDTO> saudaBookDTOs = saudaBookPage.getContent().stream().map(saudaBook -> {
            SaudaBookDTO dto = modelMapper.map(saudaBook, SaudaBookDTO.class);

            // Map State entity to get State Name
            dto.setStateName(modelMapper.map(
                    stateRepo.findById(saudaBook.getState())
                            .orElseGet(() -> {
                                log.info("State not found for SaudaBook ID: {}", saudaBook.getState());
                                return State.builder().build(); // Default empty state if not found
                            }),
                    StateDTO.class)
            );

            return dto; // Return the mapped DTO
        }).toList();

        // Return response as a Map
        return Map.of(
                "Content", saudaBookDTOs,
                "currentPage", saudaBookPage.getNumber() + 1, // Increment to make it 1-based
                "totalItems", saudaBookPage.getTotalElements(),
                "totalPages", saudaBookPage.getTotalPages()
        );
    }



    public SaudaBookDTO deleteSauda(Long id) throws AppException, EntityNotFoundException {
        SaudaBook saudaBook = saudaBookRepo.findById(id).orElseThrow(() -> new AppException("Sauda not found"));
        saudaBookRepo.delete(saudaBook);
        SaudaBookDTO responseDTO = modelMapper.map(saudaBook, SaudaBookDTO.class);
        responseDTO.setStateName(modelMapper.map(stateRepo.findById(saudaBook.getState()).orElseThrow(() -> new EntityNotFoundException("State not found")), StateDTO.class));
        return responseDTO;
    }

    public SaudaBookDTO makeRequest(SaudaResponseDTO saudaResponseDTO) throws EntityNotFoundException {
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
                        : ResponseStatus.REQUEST
        ));
        saudaResponse.setMerchantRequestPrice(saudaResponseDTO.getMerchantRequestPrice());
        saudaResponse.setApproveStatus(ResponseStatus.PENDING);
        if (!saudaResponse.getSendMassageStatus().equals(MassageStatus.NONE))
            saudaResponse.setSendMassageStatus(MassageStatus.REPLY);
        saudaResponseRepo.save(saudaResponse);
        SaudaBookDTO responseDTO = modelMapper.map(saudaBook, SaudaBookDTO.class);
        responseDTO.setStateName(modelMapper.map(stateRepo.findById(saudaBook.getState()).orElseThrow(() -> new EntityNotFoundException("State not found")), StateDTO.class));
        return responseDTO;
    }

    public List<SaudaResponseDTO> getAllRequest(Long saudaBookId) {
        return saudaResponseRepo.findAllBySaudaBookId(saudaBookId).stream().map(s -> {
            SaudaResponseDTO dto = modelMapper.map(s, SaudaResponseDTO.class);
            dto.setBasePrice(saudaBookRepo.collectBasePrice(s.getSaudaBookId()));
            dto.setDeliveryDate(saudaBookRepo.findDeliveryDateById(s.getSaudaBookId()));
            dto.setMerchantName(merchantRepo.findById(s.getMerchantId()).orElse(Merchant.builder().build()).getName());
            dto.setStateName(modelMapper.map(stateRepo.findById(s.getState()).orElseGet(()->{
                log.info("state not found with id: {}", s.getState());
                return State.builder().build();
            }), StateDTO.class));
            return dto;
        }).toList();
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
        SaudaResponseDTO dto = modelMapper.map(saudaResponse, SaudaResponseDTO.class);
        dto.setBasePrice(saudaBookRepo.collectBasePrice(saudaResponse.getSaudaBookId()));
        dto.setDeliveryDate(saudaBookRepo.findDeliveryDateById(saudaResponse.getSaudaBookId()));
        dto.setMerchantName(merchantRepo.findById(saudaResponse.getMerchantId()).orElse(Merchant.builder().build()).getName());
        dto.setStateName(modelMapper.map(stateRepo.findById(saudaResponse.getState()).orElseGet(()->{
            log.info("state not found with id: {}", saudaResponse.getState());
            return State.builder().build();
        }), StateDTO.class));
        if (saudaResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationService.sendApproveNotification(saudaResponse.getMerchantId(), saudaResponse, dto); // Send success massage
        }
        return dto;
    }

    public List<SaudaResponseDTO> getAllForwardRequest() {
        return Stream.concat(
                        saudaResponseRepo.findAllByApproveStatus(ResponseStatus.REQUEST).stream(),
                        saudaResponseRepo.findAllByInNegotiationProcess(true).stream()
                )
                .map(s -> {
                    SaudaResponseDTO dto = modelMapper.map(s, SaudaResponseDTO.class);
                    dto.setBasePrice(saudaBookRepo.collectBasePrice(s.getSaudaBookId()));
                    dto.setDeliveryDate(saudaBookRepo.findDeliveryDateById(s.getSaudaBookId()));
                    dto.setMerchantName(merchantRepo.findById(s.getMerchantId()).orElse(Merchant.builder().build()).getName());
                    dto.setStateName(modelMapper.map(stateRepo.findById(s.getState()).orElseGet(()->{
                        log.info("state not found with id: {}", s.getState());
                        return State.builder().build();
                    }), StateDTO.class));
                    return dto;
                })
                .toList();
    }

    public SaudaResponseDTO processForwardRequest(SaudaResponseDTO saudaResponseDTO) throws EntityNotFoundException, AppException {
        SaudaResponse saudaResponse = saudaResponseRepo.findById(saudaResponseDTO.getId()).orElseThrow(() -> new EntityNotFoundException("Sauda response not found"));

        saudaResponse.setApproveStatus(
                saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REJECT.name()) ? ResponseStatus.REJECT :
                        saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name()) ? ResponseStatus.COMMIT :
                                saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.NEGOTIATE.name()) ? ResponseStatus.NEGOTIATE : ResponseStatus.REQUEST);

        saudaResponse.setResponseTimeStamps(LocalDateTime.now());
        saudaResponse.setResponseBy(userAuthProvider.getUser().getId());

        if (saudaResponse.getApproveStatus().equals(ResponseStatus.COMMIT) || saudaResponse.getApproveStatus().equals(ResponseStatus.REJECT)) {
            saudaResponse.setInNegotiationProcess(false);
        }
        if (saudaResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
            saudaResponse.setOfficerNegotiatedPrice(saudaResponseDTO.getOfficerNegotiatedPrice());
            saudaResponse.setInNegotiationProcess(true);
        }

        saudaResponseRepo.save(saudaResponse);
//        notificationService.negotiationMassageSend(saudaResponse.getMerchantId(), saudaResponse.getSaudaBookId(), saudaResponse);
        SaudaResponseDTO dto = modelMapper.map(saudaResponse, SaudaResponseDTO.class);
        dto.setBasePrice(saudaBookRepo.collectBasePrice(saudaResponse.getSaudaBookId()));
        dto.setDeliveryDate(saudaBookRepo.findDeliveryDateById(saudaResponse.getSaudaBookId()));
        dto.setMerchantName(merchantRepo.findById(saudaResponse.getMerchantId()).orElse(Merchant.builder().build()).getName());
        dto.setStateName(modelMapper.map(stateRepo.findById(saudaResponse.getState()).orElseGet(()->{
            log.info("state not found with id: {}", saudaResponse.getState());
            return State.builder().build();
        }), StateDTO.class));

        if (saudaResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationService.sendApproveNotification(saudaResponse.getMerchantId(), saudaResponse, dto); // Send success massage
        } else if (saudaResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
            notificationService.negotiationMassageSend(saudaResponse.getMerchantId(), saudaResponse.getSaudaBookId(), saudaResponse);
        } else if (saudaResponse.getApproveStatus().equals(ResponseStatus.REJECT)) {
            notificationService.sendRejectNotification(saudaResponse.getMerchantId(), saudaResponse); // Send reject massage

        }
        return dto;
    }
}
