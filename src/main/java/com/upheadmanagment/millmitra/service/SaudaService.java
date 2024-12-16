/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.*;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

@Slf4j
@Service
public class SaudaService {
    @Autowired
    private BhaavBookRepo bhaavBookRepo;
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
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private UserMillRepo userMillRepo;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private SaudaIdParameterRepo saudaIdParameterRepo;
    @Autowired
    private DeliveryDateRepo deliveryDateRepo;
    @Autowired
    private UserRepo userRepo;

    // Create a new Bhaav
    public BhaavBookDTO createBhaav(BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException, EntityNotFoundException {
        if (!NotificationRequestType.isTypeExist(bhaavBookDTO.getRequestType())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.createBhaav.InvalidArgumentException.message", null));
        }
        BhaavBook bhaavBook = BhaavBook.builder()
                .trucks(bhaavBookDTO.getTrucks())
                .price(bhaavBookDTO.getPrice())
                .expectedDeliveryDate(bhaavBookDTO.getExpectedDeliveryDate())
                .state(bhaavBookDTO.getState())
                .isActive(true)
                .millIds(millRepo.findAllById(bhaavBookDTO.getMillIds()).stream().map(Mill::getId).toList())
                .build();
        try {
            bhaavBook = bhaavBookRepo.save(bhaavBook);
        } catch (Exception e) {
            log.error("Error in creating Sauda", e);
            throw new AppException(massagesUtil.languageProcess("SaudaService.createBhaav.AppException.message", null));
        }
        notificationService.sendNotification(NotificationRequestType.valueOf(bhaavBookDTO.getRequestType()), bhaavBookDTO.getMerchantIds(), bhaavBook);
        BhaavBookDTO responseDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
        responseDTO.setStateName(modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));
        responseDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(mill -> modelMapper.map(mill, MillDTO.class)).toList());
        return responseDTO;
    }

    public List<BhaavBookDTO> getAllBhaavBaseOnDate(LocalDateTime dateTime) throws AppException, InvalidArgumentException {
        LocalDate dateOnly = dateTime.toLocalDate();
        Long millId = userMillRepo.findByUserId(userAuthProvider.getUser().getId()).orElse(UserMill.builder().build()).getMillId();
        List<BhaavBook> bhaavBook = bhaavBookRepo.findAllByMillIdAndCreatedAtBetween(millId, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay());

        return bhaavBook.stream().map(s -> {
            BhaavBookDTO dto = modelMapper.map(s, BhaavBookDTO.class);
            dto.setStateName(modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> {
                log.info("state not found id: {}", s.getState());
                return State.builder().build();
            }), StateDTO.class));
            dto.setMills(millRepo.findAllById(s.getMillIds()).stream().map(mill -> modelMapper.map(mill, MillDTO.class)).toList());
            return dto;
        }).toList();
    }

    // Get all Bhaav with pagination
    public Map<String, Object> getAllBhaav(int page, int size) throws AppException, InvalidArgumentException {
        // Create a Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Long millId = userMillRepo.findByUserId(userAuthProvider.getUser().getId()).orElse(UserMill.builder().build()).getMillId();
        Page<BhaavBook> saudaBookPage = bhaavBookRepo.findAllByMillId(millId, pageable);

        // Convert each SaudaBook entity to SaudaBookDTO
        List<BhaavBookDTO> saudaBookDTOs = saudaBookPage.getContent().stream().map(saudaBook -> {
            BhaavBookDTO dto = modelMapper.map(saudaBook, BhaavBookDTO.class);

            // Map State entity to get State Name
            dto.setStateName(modelMapper.map(
                    stateRepo.findById(saudaBook.getState())
                            .orElseGet(() -> {
                                log.info("State not found for SaudaBook ID: {}", saudaBook.getState());
                                return State.builder().build(); // Default empty state if not found
                            }),
                    StateDTO.class)
            );
            dto.setMills(millRepo.findAllById(saudaBook.getMillIds()).stream().map(mill -> modelMapper.map(mill, MillDTO.class)).toList());
            return dto; // Return the mapped DTO
        }).toList();

        // Return response as a Map
        return Map.of(
                "Content", saudaBookDTOs,
                "currentPage", (saudaBookPage.getNumber() + 1),
                "totalItems", saudaBookPage.getTotalElements(),
                "totalPages", saudaBookPage.getTotalPages()
        );
    }

    // Deactivate a Bhaav
    public BhaavBookDTO deActiveBhaav(BhaavBookDTO bhaavBookDTO) throws EntityNotFoundException {
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavBookDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        bhaavBook.setActive(bhaavBookDTO.isActive());
        BhaavBookDTO response = modelMapper.map(bhaavBookRepo.save(bhaavBook), BhaavBookDTO.class);
        response.setStateName(modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));
        response.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(mill -> modelMapper.map(mill, MillDTO.class)).toList());
        return response;
    }

    // Delete a Bhaav by ID
    public BhaavBookDTO deleteBhaav(Long id) throws AppException, EntityNotFoundException {
        BhaavBook bhaavBook = bhaavBookRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        bhaavBookRepo.delete(bhaavBook);
        BhaavBookDTO responseDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
        responseDTO.setStateName(modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));
        return responseDTO;
    }

    // Callback URL (WEBHOOK)
    public BhaavBookDTO makeRequest(SaudaResponseDTO saudaResponseDTO) throws EntityNotFoundException, InvalidArgumentException {
        DeliveryDate deliveryDate = deliveryDateRepo.findAll().get(0); // TODO: fetch delivery date using mill id
        BhaavBook bhaavBook = bhaavBookRepo.findById(saudaResponseDTO.getBhaavBookId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        if (!bhaavBook.isActive()) {
            notificationService.sendNonActiveMassage(saudaResponseDTO.getMerchantId());
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.requestSauda.ActiveAnyMore.message", null));
        }
        Merchant merchant = merchantRepo.findByWhatsappNumber(saudaResponseDTO.getWhatsappNumber()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("MerchantService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        BhaavResponse bhaavResponse = saudaResponseRepo.findByBhaavBookIdAndMerchantId(bhaavBook.getId(), merchant.getId()).orElse(
                BhaavResponse.builder()
                        .bhaavBookId(bhaavBook.getId())
                        .merchantId(merchant.getId())
                        .quantity(saudaResponseDTO.getQuantity())
                        .inNegotiationProcess(false)
                        .build());
        bhaavResponse.setState(saudaResponseDTO.getState());
        bhaavResponse.setMerchantRequestTruck(saudaResponseDTO.getTrucks());
        bhaavResponse.setQuantity(saudaResponseDTO.getQuantity());
        bhaavResponse.setMerchantStatus(saudaResponseDTO.getMerchantStatus().equalsIgnoreCase(ResponseStatus.REJECT.name())
                ? ResponseStatus.REJECT
                : (
                saudaResponseDTO.getMerchantRequestPrice().compareTo(bhaavBook.getPrice()) < 0 // if the merchant price is lower than the book price
                        ? ResponseStatus.ACCEPT
                        : ResponseStatus.REQUEST
        ));
        bhaavResponse.setMerchantRequestPrice(saudaResponseDTO.getMerchantRequestPrice());
        bhaavResponse.setApproveStatus(ResponseStatus.PENDING);
        if (!bhaavResponse.getSendMassageStatus().equals(MassageStatus.NONE))
            bhaavResponse.setSendMassageStatus(MassageStatus.REPLY);
        bhaavResponse.setExpectedDeliveryDate(LocalDateTime.now().plusDays(deliveryDate.getDeliveryDate()));
        saudaResponseRepo.save(bhaavResponse);
        BhaavBookDTO responseDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
        responseDTO.setStateName(modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        }), StateDTO.class));
        return responseDTO;
    }

    // Purpose executive collect all request information
    public List<SaudaResponseDTO> getAllRequest(Long bhaavBookId) {
        return saudaResponseRepo.findAllByBhaavBookId(bhaavBookId).stream().map(s -> {
            SaudaResponseDTO dto = modelMapper.map(s, SaudaResponseDTO.class);
            dto.setBasePrice(bhaavBookRepo.collectBasePrice(s.getBhaavBookId()));
            dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(s.getBhaavBookId()));
            dto.setMerchantName(merchantRepo.findById(s.getMerchantId()).orElse(Merchant.builder().build()).getName());
            dto.setStateName(modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> {
                log.info("state not exists with id: {}", s.getState());
                return State.builder().build();
            }), StateDTO.class));
            return dto;
        }).toList();
    }

    // Purpose executive actions
    public SaudaResponseDTO purchaseExecutiveProcess(SaudaResponseDTO saudaResponseDTO) throws AppException, InvalidArgumentException {
        DeliveryDate deliveryDate = deliveryDateRepo.findAll().get(0); // TODO: fetch delivery date using mill id
        BhaavResponse bhaavResponse = saudaResponseRepo.findById(saudaResponseDTO.getId()).orElseThrow(() -> {
            try {
                throw new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.saudaResponse.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException | EntityNotFoundException e) {
                throw new RuntimeException(e);
            }
        });

        bhaavResponse.setApproveStatus(
                saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REJECT.name()) ? ResponseStatus.REJECT :
                        saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name()) ? ResponseStatus.COMMIT :
                                saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REQUEST.name()) ? ResponseStatus.REQUEST : ResponseStatus.PENDING);

        bhaavResponse.setResponseTimeStamps(LocalDateTime.now());
        bhaavResponse.setResponseBy(userAuthProvider.getUser().getId());
        bhaavResponse.setExpectedDeliveryDate(LocalDate.now().plusDays(deliveryDate.getDeliveryDate()).atStartOfDay());

        if (saudaResponseDTO.isNegotiationCommit()) {
            bhaavResponse.setMerchantRequestPrice(saudaResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setMerchantRequestTruck(saudaResponseDTO.getOfficerNegotiatedTruck());
            bhaavResponse.setOfficerNegotiatedTruck(saudaResponseDTO.getOfficerNegotiatedTruck());
        }

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            bhaavResponse.setInNegotiationProcess(false);
            if (commitSaudaGenerate(bhaavResponse)) {
                saudaResponseRepo.save(bhaavResponse);
            } else {
                throw new AppException(massagesUtil.languageProcess("SaudaService.processForwardRequest.AppException.message", null));
            }
        } else {
            saudaResponseRepo.save(bhaavResponse);
        }

        SaudaResponseDTO dto = modelMapper.map(bhaavResponse, SaudaResponseDTO.class);
        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        dto.setMerchantName(merchantRepo.findById(bhaavResponse.getMerchantId()).orElse(Merchant.builder().build()).getName());
        dto.setStateName(modelMapper.map(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> {
            log.info("State not found with id : {}", bhaavResponse.getState());
            return State.builder().build();
        }), StateDTO.class));
        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationService.sendApproveNotification(bhaavResponse.getMerchantId(), bhaavResponse, dto); // Send success massage
        }
        return dto;
    }

    // Purchase Head sauda climes information
    public List<SaudaResponseDTO> getAllForwardRequest() {
        return Stream.concat(
                        saudaResponseRepo.findAllByApproveStatus(ResponseStatus.REQUEST).stream(),
                        saudaResponseRepo.findAllByInNegotiationProcess(true).stream()
                )
                .map(s -> {
                    SaudaResponseDTO dto = modelMapper.map(s, SaudaResponseDTO.class);
                    dto.setBasePrice(bhaavBookRepo.collectBasePrice(s.getBhaavBookId()));
                    dto.setMerchantName(merchantRepo.findById(s.getMerchantId()).orElse(Merchant.builder().build()).getName());
                    dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(s.getBhaavBookId()));
                    dto.setStateName(modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> {
                        log.info("State not found with id: {}", s.getState());
                        return State.builder().build();
                    }), StateDTO.class));
                    dto.setMill(
                            millRepo.findAllById(
                                    bhaavBookRepo.findById(s.getBhaavBookId()).orElse(BhaavBook.builder().build()).getMillIds()
                            ).stream().map(mill -> modelMapper.map(mill, MillDTO.class)).toList());
                    return dto;
                })
                .toList();
    }

    // Purchase Head Actions
    public SaudaResponseDTO processForwardRequest(SaudaResponseDTO saudaResponseDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        DeliveryDate deliveryDate = deliveryDateRepo.findAll().get(0); // TODO: fetch delivery date using mill id
        BhaavResponse bhaavResponse = saudaResponseRepo.findById(saudaResponseDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.saudaResponse.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        bhaavResponse.setApproveStatus(
                saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REJECT.name()) ? ResponseStatus.REJECT :
                        saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name()) ? ResponseStatus.COMMIT :
                                saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.NEGOTIATE.name()) ? ResponseStatus.NEGOTIATE : ResponseStatus.REQUEST);

        bhaavResponse.setResponseTimeStamps(LocalDateTime.now());
        bhaavResponse.setResponseBy(userAuthProvider.getUser().getId());
        bhaavResponse.setExpectedDeliveryDate(LocalDate.now().plusDays(deliveryDate.getDeliveryDate()).atStartOfDay());

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT) || bhaavResponse.getApproveStatus().equals(ResponseStatus.REJECT)) {
            bhaavResponse.setInNegotiationProcess(false);
        }
        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
            bhaavResponse.setOfficerNegotiatedPrice(saudaResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setOfficerNegotiatedTruck(saudaResponseDTO.getOfficerNegotiatedTruck());
            bhaavResponse.setInNegotiationProcess(true);
        }

        if (saudaResponseDTO.isNegotiationCommit()) {
            bhaavResponse.setMerchantRequestPrice(saudaResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setMerchantRequestTruck(saudaResponseDTO.getOfficerNegotiatedTruck());
            bhaavResponse.setOfficerNegotiatedTruck(saudaResponseDTO.getOfficerNegotiatedTruck());
        }

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            if (commitSaudaGenerate(bhaavResponse)) {
                saudaResponseRepo.save(bhaavResponse);
            } else {
                throw new AppException(massagesUtil.languageProcess("SaudaService.processForwardRequest.AppException.message", null));
            }
        } else {
            saudaResponseRepo.save(bhaavResponse);
        }

        SaudaResponseDTO dto = modelMapper.map(bhaavResponse, SaudaResponseDTO.class);
        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        dto.setMerchantName(merchantRepo.findById(bhaavResponse.getMerchantId()).orElse(Merchant.builder().build()).getName());
        dto.setStateName(modelMapper.map(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> {
            log.info("state not found with id: {}", bhaavResponse.getState());
            return State.builder().build();
        }), StateDTO.class));

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationService.sendApproveNotification(bhaavResponse.getMerchantId(), bhaavResponse, dto); // Send success massage
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
            notificationService.negotiationMassageSend(bhaavResponse.getMerchantId(), bhaavResponse.getBhaavBookId(), bhaavResponse);
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.REJECT)) {
            notificationService.sendRejectNotification(bhaavResponse.getMerchantId(), bhaavResponse); // Send reject massage
        }
        return dto;
    }

    // Get all commited sauda reports
    public List<SaudaBookDTO> getAllSauda() {
        return saudaBookRepo.findAllByStatusNot(SaudaStatus.CLOSED).stream().map(s -> {
            SaudaBookDTO dto = modelMapper.map(s, SaudaBookDTO.class);
            dto.setMerchant(modelMapper.map(merchantRepo.findById(s.getMerchantId()).orElse(Merchant.builder().build()), MerchantDTO.class));
            UserDTO userDTO;
            try {
                userDTO = modelMapper.map(userRepo.findById(s.getValidateBy()), UserDTO.class);
                userDTO.setMill(modelMapper.map(millRepo.findById(userMillRepo.findByUserId(userDTO.getId()).orElse(UserMill.builder().build()).getMillId()).orElse(Mill.builder().build()), MillDTO.class));
            } catch (Exception e) {
                log.error("Error in getting user", e);
                userDTO = UserDTO.builder().build();
            }
            dto.setValidateByUser(userDTO);
            dto.setStateDTO(modelMapper.map(stateRepo.findById(s.getState()).orElse(State.builder().build()), StateDTO.class));
            return dto;
        }).toList();
    }

    // Generate sauda request & commit via phone
    public SaudaResponseDTO requestWithCommit(SaudaResponseDTO saudaResponseDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        DeliveryDate deliveryDate = deliveryDateRepo.findAll().get(0); // TODO: fetch delivery date using mill id
        BhaavBook bhaavBook = bhaavBookRepo.findById(saudaResponseDTO.getBhaavBookId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        if (!bhaavBook.isActive()) {
            notificationService.sendNonActiveMassage(saudaResponseDTO.getMerchantId());
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.requestSauda.ActiveAnyMore.message", null));
        }

        Merchant merchant = merchantRepo.findById(saudaResponseDTO.getMerchantId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("MerchantService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        BhaavResponse bhaavResponse = saudaResponseRepo.findByBhaavBookIdAndMerchantId(bhaavBook.getId(), merchant.getId()).orElse(
                BhaavResponse.builder()
                        .bhaavBookId(bhaavBook.getId())
                        .merchantId(merchant.getId())
                        .build());
        bhaavResponse.setApproveStatus(ResponseStatus.COMMIT);
        bhaavResponse.setInNegotiationProcess(false);
        bhaavResponse.setMerchantRequestPrice(saudaResponseDTO.getOfficerNegotiatedPrice());
        bhaavResponse.setMerchantRequestTruck(saudaResponseDTO.getOfficerNegotiatedTruck());
        bhaavResponse.setQuantity(saudaResponseDTO.getQuantity());
        bhaavResponse.setMerchantStatus(ResponseStatus.ACCEPT);
        bhaavResponse.setResponseBy(userAuthProvider.getUser().getId());
        bhaavResponse.setResponseTimeStamps(LocalDateTime.now());
        bhaavResponse.setState(saudaResponseDTO.getState());
        bhaavResponse.setExpectedDeliveryDate(LocalDateTime.now().plusDays(deliveryDate.getDeliveryDate()));
        BhaavResponse finalBhaavResponse = saudaResponseRepo.save(bhaavResponse);

        if (finalBhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            finalBhaavResponse.setInNegotiationProcess(false);
            if (!commitSaudaGenerate(finalBhaavResponse)) {
                saudaResponseRepo.delete(finalBhaavResponse);
                throw new AppException(massagesUtil.languageProcess("SaudaService.processForwardRequest.AppException.message", null));
            }
        }

        SaudaResponseDTO dto = modelMapper.map(finalBhaavResponse, SaudaResponseDTO.class);
        dto.setBasePrice(bhaavBookRepo.collectBasePrice(finalBhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(finalBhaavResponse.getBhaavBookId()));
        dto.setMerchantName(merchantRepo.findById(finalBhaavResponse.getMerchantId()).orElse(Merchant.builder().build()).getName());
        dto.setStateName(modelMapper.map(stateRepo.findById(finalBhaavResponse.getState()).orElseGet(() -> {
            log.info("State id invalid : {}", finalBhaavResponse.getState());
            return State.builder().build();
        }), StateDTO.class));
        if (finalBhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationService.sendApproveNotification(finalBhaavResponse.getMerchantId(), finalBhaavResponse, dto); // Send success massage
        }
        return dto;
    }

    public Map<String, Object> collectTargetTruckStatus(Long bhaavBookId) throws EntityNotFoundException {
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavBookId).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        AtomicLong archivedTruck = new AtomicLong();

        saudaBookRepo.findAllByBhaavId(bhaavBookId).forEach(saudaBook -> {
            archivedTruck.addAndGet(saudaBook.getTruck());
        });

        return Map.of(
                "targetTruck", bhaavBook.getTrucks(),
                "archivedTruck", archivedTruck.get()
        );
    }

    // Helper Methods

    private boolean commitSaudaGenerate(BhaavResponse bhaavResponse) {
        try {
            DeliveryDate deliveryDate = deliveryDateRepo.findAll().get(0);
            List<String> saudaIds = saudaBookRepo.collectAllSaudaIds();
            String saudaId = generateSaudaId(saudaIds);
            SaudaBook saudaBook = saudaBookRepo.findBySaudaResponseId(bhaavResponse.getId()).orElse(SaudaBook.builder().build());
            saudaBook.setSaudaId(saudaId);
            saudaBook.setQuantity(bhaavResponse.getQuantity());
            saudaBook.setSaudaResponseId(bhaavResponse.getId());
            saudaBook.setBhaavId(bhaavResponse.getBhaavBookId());
            saudaBook.setMerchantId(bhaavResponse.getMerchantId());
            saudaBook.setState(bhaavResponse.getState());
            saudaBook.setTruck(bhaavResponse.getMerchantRequestTruck());
            saudaBook.setPrice(bhaavResponse.getMerchantRequestPrice());
            saudaBook.setValidateBy(userAuthProvider.getUser().getId());
            saudaBook.setExpectedDeliveryDate(LocalDate.now().plusDays(deliveryDate.getDeliveryDate()).atStartOfDay());
            saudaBook.setStatus(SaudaStatus.OPEN);
            saudaBookRepo.save(saudaBook);
            return true;
        } catch (Exception e) {
            log.error("Error in creating Sauda", e);
            return false;
        }
    }

    private String generateSaudaId(List<String> saudaIds) {
        SaudaIdParameter saudaIdParameter = saudaIdParameterRepo.findAll().get(0);

        String value;
        if (saudaIdParameter.getRandomValue().equals(SuffixFiledType.NUMBER)) {
            value = String.valueOf((int) (Math.random() * Math.pow(10, saudaIdParameter.getValueLength())));
        } else if (saudaIdParameter.getRandomValue().equals(SuffixFiledType.TEXT)) {
            value = generateRandomString(saudaIdParameter.getValueLength());
        } else if (saudaIdParameter.getRandomValue().equals(SuffixFiledType.DATE)) {
            value = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        } else if (saudaIdParameter.getRandomValue().equals(SuffixFiledType.DATE_TIME)) {
            value = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        } else {
            value = String.valueOf(LocalDateTime.now().atZone(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli());
        }

        String suffix;
        if (saudaIdParameter.getSuffix().equals(SuffixFiledType.DATE_TIME)) {
            suffix = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        } else if (saudaIdParameter.getSuffix().equals(SuffixFiledType.DATE)) {
            suffix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        } else if (saudaIdParameter.getSuffix().equals(SuffixFiledType.NUMBER)) {
            String sequenceValue = nextSequentialNumerical(saudaIdParameter.getLastSuffixSequence(), saudaIdParameter.getSuffixLength(), saudaIdParameter.getUpdatedAt());
            suffix = sequenceValue.substring((int) (sequenceValue.length() + 1 - saudaIdParameter.getSuffixLength()));
        } else if (saudaIdParameter.getSuffix().equals(SuffixFiledType.TEXT)) {
            suffix = nextSequentialAlphabetisation(saudaIdParameter.getLastSuffixSequence(), saudaIdParameter.getSuffixLength(), saudaIdParameter.getUpdatedAt());
        } else {
            suffix = String.valueOf(LocalDateTime.now().atZone(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli());
        }

        String saudaId = saudaIdParameter.getPrefix() + saudaIdParameter.getFieldSeparator().getValue() + value + saudaIdParameter.getFieldSeparator().getValue() + suffix;

        if (saudaIds.contains(saudaId)) {
            return generateSaudaId(saudaIds);
        } else {
            saudaIdParameter.setLastSuffixSequence(suffix);
            saudaIdParameterRepo.save(saudaIdParameter);
            return saudaId;
        }
    }

    private static String generateRandomString(Long length) {
        String ALPHABETIC_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        SecureRandom RANDOM = new SecureRandom();
        StringBuilder stringBuilder = new StringBuilder();

        for (int i = 0; i < length; i++) {
            int randomIndex = RANDOM.nextInt(ALPHABETIC_CHARACTERS.length());
            stringBuilder.append(ALPHABETIC_CHARACTERS.charAt(randomIndex));
        }
        return stringBuilder.toString();
    }

    private String nextSequentialNumerical(String lastSuffixSequence, Long length, LocalDateTime lastUpdatedAt) {
        if (!lastUpdatedAt.toLocalDate().isEqual(LocalDate.now())) {
            lastSuffixSequence = null;
        }
        if (!StringUtils.hasLength(lastSuffixSequence)) {
            return String.format("%0" + length + "d", 0);
        } else {
            Long nextValue = Long.parseLong(lastSuffixSequence) + 1;
            if (nextValue.toString().length() >= length) {
                return nextValue.toString().substring(nextValue.toString().length() - Math.toIntExact(length));
            } else {
                return String.format("%0" + length + "d", nextValue);
            }
        }
    }

    private String nextSequentialAlphabetisation(String lastSuffixSequence, Long length, LocalDateTime lastUpdatedAt) {
        if (!lastUpdatedAt.toLocalDate().isEqual(LocalDate.now())) {
            lastSuffixSequence = null;
        }

        if (lastSuffixSequence == null || lastSuffixSequence.isEmpty()) {
            return "A".repeat(Math.toIntExact(length));
        }
        char[] chars = lastSuffixSequence.toCharArray();
        int i = chars.length - 1;
        while (i >= 0) {
            if (chars[i] < 'Z') {
                chars[i]++;
                break;
            } else {
                chars[i] = 'A';
                i--;
            }
        }
        if (i == -1) {
            char[] newChars = new char[chars.length + 1];
            newChars[0] = 'A';
            System.arraycopy(chars, 0, newChars, 1, chars.length);
            chars = newChars;
        }
        String result = new String(chars);
        if (result.length() > length) {
            return result.substring(0, Math.toIntExact(length));
        } else if (result.length() < length) {
            return "A".repeat((int) (length - result.length())) + result;
        }
        return result;
    }
}
