/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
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
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.ListUtils;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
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
    private BhaavResponseRepo bhaavResponseRepo;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private PartyRepo partyRepo;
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
    @Autowired
    private PriceBookRepo priceBookRepo;
    @Autowired
    private SMSRecordRepo smsRecordRepo;
    @Autowired
    private DraftBhaavRepo draftBhaavRepo;
    @Autowired
    private SaudaTermRepo saudaTermRepo;
    @Autowired
    private UserService userService;

    public BhaavBookDTO createDraft(BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        DraftBhaav draftBhaav = modelMapper.map(bhaavBookDTO, DraftBhaav.class);

        Map<Long, BigDecimal> todayPriceBook = priceBookRepo.findAll().stream()
                .collect(Collectors.toMap(
                        PriceBook::getStateId,
                        PriceBook::getPrice
                ));
        draftBhaav.setPriceBook(todayPriceBook);
        draftBhaav.setMillIds(userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList());
        draftBhaav.setActive(true);
        DraftBhaav savedDraft = draftBhaavRepo.save(draftBhaav);

        BhaavBookDTO responseDTO = modelMapper.map(savedDraft, BhaavBookDTO.class);
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(savedDraft.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        responseDTO.setStateName(stateDTO);

        responseDTO.setMills(millRepo.findAllById(savedDraft.getMillIds()).stream().map(mill -> {
            MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
            millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
            millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
            millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
            StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class); // TODO: Added local sql data for state
            millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
            millDTO.setState(millState);
            return millDTO;
        }).toList());
        return responseDTO;
    }

    public BhaavBookDTO editDraft(BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        DraftBhaav draftBhaav = draftBhaavRepo.findById(bhaavBookDTO.getId()).orElse(DraftBhaav.builder().build());

        PartialUpdateUtil.updateIfNotNull(userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList(), draftBhaav::setMillIds);
        PartialUpdateUtil.updateBooleanIfNotNull(bhaavBookDTO.getActive(), draftBhaav::setActive);
        PartialUpdateUtil.updateIfNotNull(bhaavBookDTO.getTrucks(), draftBhaav::setTrucks);
        PartialUpdateUtil.updateIfNotNull(bhaavBookDTO.getPrice(), draftBhaav::setPrice);
        PartialUpdateUtil.updateIfNotNull(bhaavBookDTO.getExpectedDeliveryDate(), draftBhaav::setExpectedDeliveryDate);
        PartialUpdateUtil.updateIfNotNull(bhaavBookDTO.getState(), draftBhaav::setState);
        PartialUpdateUtil.updateIfNotNull(bhaavBookDTO.getRequestType(), draftBhaav::setRequestType);
        PartialUpdateUtil.updateBooleanIfNotNull(bhaavBookDTO.getApproved(), draftBhaav::setApproved);
        DraftBhaav savedDraft = draftBhaavRepo.save(draftBhaav);

        BhaavBookDTO responseDTO = modelMapper.map(savedDraft, BhaavBookDTO.class);
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(savedDraft.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        responseDTO.setStateName(stateDTO);

        responseDTO.setMills(millRepo.findAllById(savedDraft.getMillIds()).stream().map(mill -> {
            MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
            millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
            millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
            millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
            StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
            millDTO.setState(millState);
            return millDTO;
        }).toList());
        return responseDTO;
    }

    //TODO:Pending Mill Ids implementation require
    public List<BhaavBookDTO> getAllDraft(LocalDateTime dateTime) throws AppException, InvalidArgumentException {
        LocalDate dateOnly = dateTime.toLocalDate();
        List<Long> millIds = userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList();

        return draftBhaavRepo.findAllByMillIdAndCreatedAtBetween(millIds, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(draftBhaav -> {
            BhaavBookDTO responseDTO = modelMapper.map(draftBhaav, BhaavBookDTO.class);
            StateDTO stateDTO = modelMapper.map(stateRepo.findById(draftBhaav.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
            responseDTO.setStateName(stateDTO);

            responseDTO.setMills(millRepo.findAllById(draftBhaav.getMillIds()).stream().map(mill -> {
                MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                millDTO.setState(millState);
                return millDTO;
            }).toList());
            return responseDTO;
        }).toList();
    }

    public List<BhaavBookDTO> getAllRequestDraft(LocalDateTime dateTime) throws AppException, InvalidArgumentException {
        LocalDate dateOnly = dateTime.toLocalDate();
        List<Long> millIds = userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList();

        return draftBhaavRepo.findByApprovedFalseAndDraftFalseAndActiveTrueAndCreatedAtBetween(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream()
                .filter(draftBhaav -> ListUtils.isContain(millIds, draftBhaav.getMillIds()))
                .map(draftBhaav -> {
                    BhaavBookDTO responseDTO = modelMapper.map(draftBhaav, BhaavBookDTO.class);
                    StateDTO stateDTO = modelMapper.map(stateRepo.findById(draftBhaav.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
                    responseDTO.setStateName(stateDTO);
                    BigDecimal priceBookBasePrice = draftBhaav.getPriceBook().getOrDefault(draftBhaav.getState(), draftBhaav.getPrice());
                    responseDTO.setPriceBookBasePrice(priceBookBasePrice);
                    responseDTO.setMills(millRepo.findAllById(draftBhaav.getMillIds()).stream().map(mill -> {
                        MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                        millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                        millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                        millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                        StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                        millDTO.setState(millState);
                        return millDTO;
                    }).toList());

                    User user = userRepo.findById(draftBhaav.getCreatedBy()).orElse(User.builder().build());
                    UserDTO userDTO = modelMapper.map(user, UserDTO.class);
                    userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(draftBhaav.getCreatedBy()).stream().map(UserMill::getMillId).toList()).stream().map(
                            mill -> {
                                MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                                StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                                millDTO.setState(millState);
                                return millDTO;
                            }
                    ).toList());
                    userDTO.setRole(userService.collectRoleBase(user));
                    responseDTO.setCreatedUser(userDTO);
                    return responseDTO;
                }).toList();
    }

    public BhaavBookDTO processBhaav(BhaavBookDTO bhaavBookDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        DraftBhaav draftBhaav = draftBhaavRepo.findById(bhaavBookDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        BhaavBook bhaavBook = BhaavBook.builder()
                .trucks(draftBhaav.getTrucks())
                .price(draftBhaav.getPrice())
                .expectedDeliveryDate(draftBhaav.getExpectedDeliveryDate())
                .state(draftBhaav.getState())
                .active(true)
                .millIds(draftBhaav.getMillIds())
                .priceBook(draftBhaav.getPriceBook())
                .build();

        bhaavBook = bhaavBookRepo.save(bhaavBook);
        bhaavBookDTO.setRequestType(draftBhaav.getRequestType());
        notificationService.sendNotification(bhaavBookDTO, bhaavBook);

        draftBhaavRepo.delete(draftBhaav); // TODO: change it to display false , remove all delete from code
        BhaavBookDTO responseDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        responseDTO.setStateName(stateDTO);
        responseDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(mill -> { // TODO: add in mill service and fetch every where
            MillDTO millDTO = modelMapper.map(mill, MillDTO.class); // TODO: generate catch in every mill insertion
            millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
            millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
            millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
            StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
            millDTO.setState(millState);
            return millDTO;
        }).toList());
        return responseDTO;
    }

    // Create a new Bhaav
    public BhaavBookDTO createBhaav(BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        if (!NotificationRequestType.isTypeExist(bhaavBookDTO.getRequestType())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.createBhaav.InvalidArgumentException.message", null));
        }
        Map<Long, BigDecimal> todayPriceBook = priceBookRepo.findAll().stream()
                .collect(Collectors.toMap(
                        PriceBook::getStateId,
                        PriceBook::getPrice
                ));

        BhaavBook bhaavBook = BhaavBook.builder()
                .trucks(bhaavBookDTO.getTrucks())
                .price(bhaavBookDTO.getPrice())
                .expectedDeliveryDate(bhaavBookDTO.getExpectedDeliveryDate())
                .state(bhaavBookDTO.getState())
                .active(true)
                .millIds(userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList())
                .priceBook(todayPriceBook)
                .build();
        try {
            bhaavBook = bhaavBookRepo.save(bhaavBook);
        } catch (Exception e) {
            log.error("Error in creating Sauda", e);
            throw new AppException(massagesUtil.languageProcess("SaudaService.createBhaav.AppException.message", null));
        }
        notificationService.sendNotification(bhaavBookDTO, bhaavBook);
        BhaavBookDTO responseDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);

        StateDTO stateDTO = modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        responseDTO.setStateName(stateDTO);

        responseDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(mill -> {
            MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
            millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
            millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
            millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
            StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
            millDTO.setState(millState);
            return millDTO;
        }).toList());
        return responseDTO;

    }

    public List<BhaavBookDTO> getAllBhaavBaseOnDate(LocalDateTime dateTime) throws AppException, InvalidArgumentException {
        LocalDate dateOnly = dateTime.toLocalDate();
//        Long millId = userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).orElse(UserMill.builder().build()).getMillId();
        List<Long> millId = userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList();
        List<BhaavBook> bhaavBook = bhaavBookRepo.findAllByMillIdAndCreatedAtBetween(millId, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay());

        return bhaavBook.stream().map(s -> {
            BhaavBookDTO dto = modelMapper.map(s, BhaavBookDTO.class);
            StateDTO stateDTO = modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
            dto.setStateName(stateDTO);

            dto.setMills(millRepo.findAllById(s.getMillIds()).stream().map(mill -> {
                MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                millDTO.setState(millState);
                return millDTO;
            }).toList());

            return dto;
        }).toList();
    }

    // Get all Bhaav with pagination
    public Map<String, Object> getAllBhaav(int page, int size) {
        // Create a Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<BhaavBook> saudaBookPage = bhaavBookRepo.findAll(pageable);

        // Convert each SaudaBook entity to SaudaBookDTO
        List<BhaavBookDTO> saudaBookDTOs = saudaBookPage.getContent().stream().map(bhaavBook -> {
            BhaavBookDTO dto = modelMapper.map(bhaavBook, BhaavBookDTO.class);
            StateDTO stateDTO = modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
            dto.setStateName(stateDTO);

            dto.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(mill -> {
                MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                millDTO.setState(millState);
                return millDTO;
            }).toList());
            return dto;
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
        PartialUpdateUtil.updateBooleanIfNotNull(bhaavBookDTO.getActive(), bhaavBook::setActive);
        BhaavBookDTO response = modelMapper.map(bhaavBookRepo.save(bhaavBook), BhaavBookDTO.class);
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        response.setStateName(stateDTO);

        response.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(mill -> {
            MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
            millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
            millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
            millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
            StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
            millDTO.setState(millState);
            return millDTO;
        }).toList());
        return response;
    }

//    // Delete a Bhaav by ID
//    public BhaavBookDTO deleteBhaav(Long id) throws EntityNotFoundException {
//        BhaavBook bhaavBook = bhaavBookRepo.findById(id).orElseThrow(() -> {
//            try {
//                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
//            } catch (InvalidArgumentException e) {
//                throw new RuntimeException(e);
//            }
//        });
//        bhaavBookRepo.delete(bhaavBook);
//        BhaavBookDTO responseDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
//        responseDTO.setStateName(modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseThrow(() -> {
//            try {
//                return new EntityNotFoundException(massagesUtil.languageProcess("StateService.global.EntityNotFoundException.message", null));
//            } catch (InvalidArgumentException e) {
//                throw new RuntimeException(e);
//            }
//        }), StateDTO.class));
//        return responseDTO;
//    }

    // Callback URL (WEBHOOK)
    public BhaavBookDTO makeRequest(BhaavResponseDTO bhaavResponseDTO) throws EntityNotFoundException, InvalidArgumentException {
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavResponseDTO.getBhaavBookId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        DeliveryDate deliveryDate = deliveryDateRepo.findByMillId(bhaavBook.getMillIds().get(0)).orElse(DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());

        if (!bhaavBook.isActive()) {
            notificationService.sendNonActiveMassage(bhaavResponseDTO.getBrokerId());
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.requestSauda.ActiveAnyMore.message", null));
        }
        BhaavResponse bhaavResponse;
        BigDecimal priceBookBasePrice = bhaavBook.getPriceBook().getOrDefault(bhaavResponseDTO.getState(), bhaavBook.getPrice());

        if (brokerRepo.existsByWhatsappNumber(bhaavResponseDTO.getWhatsappNumber())) {
            Broker broker = brokerRepo.findByWhatsappNumber(bhaavResponseDTO.getWhatsappNumber()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavBook.getId(), broker.getId()).orElse(
                    BhaavResponse.builder()
                            .bhaavBookId(bhaavBook.getId())
                            .brokerId(broker.getId())
                            .quantity(bhaavResponseDTO.getQuantity())
                            .inNegotiationProcess(false)
                            .priceBookBasePrice(priceBookBasePrice)
                            .saudaTermId(null)
                            .build());
        } else if (partyRepo.existsByWhatsappNumber(bhaavResponseDTO.getWhatsappNumber())) {
            Party party = partyRepo.findByWhatsappNumber(bhaavResponseDTO.getWhatsappNumber()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndPartyId(bhaavBook.getId(), party.getId()).orElse(
                    BhaavResponse.builder()
                            .bhaavBookId(bhaavBook.getId())
                            .partyId(party.getId())
                            .quantity(bhaavResponseDTO.getQuantity())
                            .inNegotiationProcess(false)
                            .priceBookBasePrice(priceBookBasePrice)
                            .saudaTermId(null)
                            .build());
        } else {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        bhaavResponse.setState(bhaavResponseDTO.getState());
        bhaavResponse.setBrokerRequestTruck(bhaavResponseDTO.getTrucks());
        bhaavResponse.setQuantity(bhaavResponseDTO.getQuantity());
        bhaavResponse.setBrokerStatus(bhaavResponseDTO.getBrokerStatus().equalsIgnoreCase(ResponseStatus.REJECT.name())
                ? ResponseStatus.REJECT
                : (
                bhaavResponseDTO.getBrokerRequestPrice().compareTo(bhaavBook.getPrice()) < 0 // if the broker price is lower than the book price
                        ? ResponseStatus.ACCEPT
                        : ResponseStatus.REQUEST
        ));
        bhaavResponse.setBrokerRequestPrice(bhaavResponseDTO.getBrokerRequestPrice());
        bhaavResponse.setLatestResponsePrice(bhaavResponseDTO.getBrokerRequestPrice());
        bhaavResponse.setApproveStatus(ResponseStatus.PENDING);
        if (!bhaavResponse.getSendMassageStatus().equals(MassageStatus.NONE))
            bhaavResponse.setSendMassageStatus(MassageStatus.REPLY);
        bhaavResponse.setExpectedDeliveryDate(LocalDateTime.now().plusDays(deliveryDate.getDeliveryDate()));

        if (bhaavResponse.getSaudaTermId() == null) {
            SaudaTerm saudaTerm;
            if (bhaavResponse.getId() == null)
                saudaTerm = saudaTermRepo.save(SaudaTerm.builder().build());
            else
                saudaTerm = saudaTermRepo.save(saudaTermRepo.findByBhaavResponseId(bhaavResponse.getId()).orElse(SaudaTerm.builder().build()));
            bhaavResponse.setSaudaTermId(saudaTerm.getId());
        }

        bhaavResponseRepo.save(bhaavResponse);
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
    public List<BhaavResponseDTO> getAllRequest(Long bhaavBookId) {
        return bhaavResponseRepo.findAllByBhaavBookId(bhaavBookId).stream().map(s -> {
            BhaavResponseDTO dto = modelMapper.map(s, BhaavResponseDTO.class);

            dto.setBasePrice(bhaavBookRepo.collectBasePrice(s.getBhaavBookId()));
            dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(s.getBhaavBookId()));
            if (s.getBrokerId() != null) {
                Broker broker = brokerRepo.findById(s.getBrokerId()).orElse(Broker.builder().build());
                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                brokerDTO.setStateName(brokerState);

                dto.setBroker(brokerDTO);
            } else if (s.getPartyId() != null) {
                Party party = partyRepo.findById(s.getPartyId()).orElse(Party.builder().build());
                PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                partyDto.setStateName(partyState);

                dto.setParty(partyDto);
            }
            StateDTO stateDTO = modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
            dto.setStateName(stateDTO);
            dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(s.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
            if (s.getApproveStatus().equals(ResponseStatus.COMMIT)) {
                dto.setSaudaId(saudaBookRepo.findByBhaavResponseId(s.getId()).orElse(SaudaBook.builder().build()).getSaudaId());
            }
            return dto;
        }).toList();
    }

    // Purpose executive actions
    public BhaavResponseDTO purchaseExecutiveProcess(BhaavResponseDTO bhaavResponseDTO) throws AppException, InvalidArgumentException {
        BhaavResponse bhaavResponse = bhaavResponseRepo.findById(bhaavResponseDTO.getId()).orElseThrow(() -> {
            try {
                throw new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException | EntityNotFoundException e) {
                throw new RuntimeException(e);
            }
        });
        Long millId = userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList().get(0);
        DeliveryDate deliveryDate = deliveryDateRepo.findByMillId(millId).orElse(DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());
        bhaavResponse.setApproveStatus(
                bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REJECT.name()) ? ResponseStatus.REJECT :
                        bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name()) ? ResponseStatus.COMMIT :
                                bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REQUEST.name()) ? ResponseStatus.REQUEST :
                                        bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.NEGOTIATE.name()) ? ResponseStatus.NEGOTIATE : ResponseStatus.PENDING);

        bhaavResponse.setResponseTimeStamps(LocalDateTime.now());
        bhaavResponse.setResponseBy(userAuthProvider.getUser().getId());
        bhaavResponse.setExpectedDeliveryDate(LocalDate.now().plusDays(deliveryDate.getDeliveryDate()).atStartOfDay());

        if (bhaavResponseDTO.isNegotiationCommit()) {
            PartialUpdateUtil.updateIfNotNull(bhaavResponseDTO.getPartyId(), bhaavResponse::setPartyId);
            PartialUpdateUtil.updateIfNotNull(bhaavResponseDTO.getBrokerId(), bhaavResponse::setBrokerId);
            bhaavResponse.setBrokerRequestPrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setBrokerRequestTruck(bhaavResponseDTO.getOfficerNegotiatedTruck());
            bhaavResponse.setOfficerNegotiatedTruck(bhaavResponseDTO.getOfficerNegotiatedTruck());
            bhaavResponseDTO.getSaudaTerm().setId(bhaavResponse.getSaudaTermId());
            SaudaTerm saudaTerm = updateSaudaTerm(bhaavResponseDTO.getSaudaTerm(), bhaavResponse.getId());
            if (!Objects.equals(saudaTerm.getId(), bhaavResponse.getSaudaTermId()))
                bhaavResponse.setSaudaTermId(saudaTerm.getId());
        }

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) { // TODO: Negotiation process
            bhaavResponse.setOfficerNegotiatedPrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setLatestResponsePrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setOfficerNegotiatedTruck(bhaavResponseDTO.getOfficerNegotiatedTruck());
            bhaavResponse.setInNegotiationProcess(true);
        }

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            bhaavResponseDTO.getSaudaTerm().setId(bhaavResponse.getSaudaTermId());
            SaudaTerm saudaTerm = updateSaudaTerm(bhaavResponseDTO.getSaudaTerm(), bhaavResponse.getId());
            if (!Objects.equals(saudaTerm.getId(), bhaavResponse.getSaudaTermId()))
                bhaavResponse.setSaudaTermId(saudaTerm.getId());

            bhaavResponse.setInNegotiationProcess(false);
            if (commitSaudaGenerate(bhaavResponse)) {
                bhaavResponseRepo.save(bhaavResponse);
            } else {
                throw new AppException(massagesUtil.languageProcess("SaudaService.processForwardRequest.AppException.message", null));
            }
        } else {
            bhaavResponseRepo.save(bhaavResponse);
        }

        BhaavResponseDTO dto = modelMapper.map(bhaavResponse, BhaavResponseDTO.class);
        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        if (bhaavResponse.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build());
            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
            StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
            brokerDTO.setStateName(brokerState);

            dto.setBroker(brokerDTO);
        } else if (bhaavResponse.getPartyId() != null) {
            Party party = partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build());
            PartyDto partyDto = modelMapper.map(party, PartyDto.class);
            partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
            partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
            StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
            partyDto.setStateName(partyState);

            dto.setParty(partyDto);
        }
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        dto.setStateName(stateDTO);
        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(bhaavResponse.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationService.sendApproveNotification(bhaavResponse.getBrokerId(), bhaavResponse, dto); // Send success massage
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
            notificationService.negotiationMassageSend(bhaavResponse.getBrokerId(), bhaavResponse.getBhaavBookId(), bhaavResponse);
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.REJECT)) {
            notificationService.sendRejectNotification(bhaavResponse.getBrokerId(), bhaavResponse); // Send reject massage
        }
        return dto;
    }

    // Purchase Head sauda climes information
    public List<BhaavResponseDTO> getAllForwardRequest(LocalDateTime dateTime) throws AppException, InvalidArgumentException {
        Set<Long> allowBhaavIds = userMillRepo.findAllByUserId(userAuthProvider.getUser().getId())
                .stream()
                .flatMap(userMill -> bhaavBookRepo.findAllByMillId(userMill.getMillId()).stream())
                .map(BhaavBook::getId)
                .collect(Collectors.toSet());

        LocalDate dateOnly = dateTime.toLocalDate();

        return Stream.concat(
                        bhaavResponseRepo.findAllByApproveStatusAndCreatedAtBetween(ResponseStatus.REQUEST, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream(),
                        bhaavResponseRepo.findAllByInNegotiationProcessTrueAndCreatedAtBetween(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream()
                ).distinct().filter(bhaavResponse -> allowBhaavIds.contains(bhaavResponse.getBhaavBookId()))
                .map(s -> {
                    BhaavResponseDTO dto = modelMapper.map(s, BhaavResponseDTO.class);
                    dto.setBasePrice(bhaavBookRepo.collectBasePrice(s.getBhaavBookId()));
                    dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(s.getBhaavBookId()));
                    if (s.getBrokerId() != null) {
                        Broker broker = brokerRepo.findById(s.getBrokerId()).orElse(Broker.builder().build());
                        BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                        brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                        brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                        StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                        brokerDTO.setStateName(brokerState);

                        dto.setBroker(brokerDTO);
                    } else if (s.getPartyId() != null) {
                        Party party = partyRepo.findById(s.getPartyId()).orElse(Party.builder().build());
                        PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                        partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                        partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                        StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                        partyDto.setStateName(partyState);

                        dto.setParty(partyDto);
                    }
                    StateDTO stateDTO = modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
                    dto.setStateName(stateDTO);
                    dto.setMill(millRepo.findAllById(bhaavBookRepo.findById(s.getBhaavBookId()).orElse(BhaavBook.builder().build()).getMillIds()).stream().map(mill -> {
                        MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                        millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                        millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                        millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                        StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                        millDTO.setState(millState);
                        return millDTO;
                    }).toList());
                    dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(s.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
                    return dto;
                })
                .toList();
    }

    // Purchase Head Actions
    public BhaavResponseDTO processForwardRequest(BhaavResponseDTO bhaavResponseDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        BhaavResponse bhaavResponse = bhaavResponseRepo.findById(bhaavResponseDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavResponse.getBhaavBookId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        DeliveryDate deliveryDate = deliveryDateRepo.findAnyByMillIds(bhaavBook.getMillIds()).orElse(DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());

        bhaavResponse.setApproveStatus(
                bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REJECT.name()) ? ResponseStatus.REJECT :
                        bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name()) ? ResponseStatus.COMMIT :
                                bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.NEGOTIATE.name()) ? ResponseStatus.NEGOTIATE : ResponseStatus.REQUEST);

        bhaavResponse.setResponseTimeStamps(LocalDateTime.now());
        bhaavResponse.setResponseBy(userAuthProvider.getUser().getId());
        bhaavResponse.setExpectedDeliveryDate(LocalDate.now().plusDays(deliveryDate.getDeliveryDate()).atStartOfDay());

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT) || bhaavResponse.getApproveStatus().equals(ResponseStatus.REJECT)) {
            bhaavResponse.setInNegotiationProcess(false);
        }

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
            bhaavResponse.setOfficerNegotiatedPrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setLatestResponsePrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setOfficerNegotiatedTruck(bhaavResponseDTO.getOfficerNegotiatedTruck());
            bhaavResponse.setInNegotiationProcess(true);
        }

        if (bhaavResponseDTO.isNegotiationCommit()) {
            PartialUpdateUtil.updateIfNotNull(bhaavResponseDTO.getPartyId(), bhaavResponse::setPartyId);
            PartialUpdateUtil.updateIfNotNull(bhaavResponseDTO.getBrokerId(), bhaavResponse::setBrokerId);
            bhaavResponse.setBrokerRequestPrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setLatestResponsePrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setBrokerRequestTruck(bhaavResponseDTO.getOfficerNegotiatedTruck());
            bhaavResponse.setOfficerNegotiatedTruck(bhaavResponseDTO.getOfficerNegotiatedTruck());
            bhaavResponseDTO.getSaudaTerm().setId(bhaavResponse.getSaudaTermId());
            SaudaTerm saudaTerm = updateSaudaTerm(bhaavResponseDTO.getSaudaTerm(), bhaavResponse.getId());
            if (!Objects.equals(saudaTerm.getId(), bhaavResponse.getSaudaTermId()))
                bhaavResponse.setSaudaTermId(saudaTerm.getId());
        }

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            bhaavResponseDTO.getSaudaTerm().setId(bhaavResponse.getSaudaTermId());
            SaudaTerm saudaTerm = updateSaudaTerm(bhaavResponseDTO.getSaudaTerm(), bhaavResponse.getId());
            if (!Objects.equals(saudaTerm.getId(), bhaavResponse.getSaudaTermId()))
                bhaavResponse.setSaudaTermId(saudaTerm.getId());

            if (commitSaudaGenerate(bhaavResponse)) {
                bhaavResponseRepo.save(bhaavResponse);
            } else {
                throw new AppException(massagesUtil.languageProcess("SaudaService.processForwardRequest.AppException.message", null));
            }
        } else {
            bhaavResponseRepo.save(bhaavResponse);
        }

        BhaavResponseDTO dto = modelMapper.map(bhaavResponse, BhaavResponseDTO.class);
        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        if (bhaavResponse.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build());
            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
            StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
            brokerDTO.setStateName(brokerState);

            dto.setBroker(brokerDTO);
        } else if (bhaavResponse.getPartyId() != null) {
            Party party = partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build());
            PartyDto partyDto = modelMapper.map(party, PartyDto.class);
            partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
            partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
            StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
            partyDto.setStateName(partyState);

            dto.setParty(partyDto);
        }
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        dto.setStateName(stateDTO);
        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(bhaavResponse.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationService.sendApproveNotification(bhaavResponse.getBrokerId(), bhaavResponse, dto); // Send success massage
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
            notificationService.negotiationMassageSend(bhaavResponse.getBrokerId(), bhaavResponse.getBhaavBookId(), bhaavResponse); // Send negotiation massage
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.REJECT)) {
            notificationService.sendRejectNotification(bhaavResponse.getBrokerId(), bhaavResponse); // Send reject massage
        }
        return dto;
    }

    // Get all commited sauda reports
    public List<DeliveryTrackingDTO> getAllSauda(LocalDateTime dateTime) throws AppException, InvalidArgumentException {
        Set<Long> allowBhaavIds = userMillRepo.findAllByUserId(userAuthProvider.getUser().getId())
                .stream()
                .flatMap(userMill -> bhaavBookRepo.findAllByMillId(userMill.getMillId()).stream())
                .map(BhaavBook::getId)
                .collect(Collectors.toSet());

        LocalDate dateOnly = dateTime.toLocalDate();
        DeliveryDate deliveryDate = DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build();

        return saudaBookRepo.findAllByCreatedAtBetweenAndStatusNot(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay(), SaudaStatus.CLOSED).stream().filter(
                saudaBook -> allowBhaavIds.contains(saudaBook.getBhaavId())
        ).map(s -> {
            SaudaBookDTO dto = modelMapper.map(s, SaudaBookDTO.class);
            List<Long> mills = bhaavBookRepo.findById(s.getBhaavId()).orElse(BhaavBook.builder().millIds(new ArrayList<>()).build()).getMillIds();

            if (!ListUtils.isContain(deliveryDate.getMillIds(), mills)) {
                DeliveryDate fetchAnyDeliveryDate = deliveryDateRepo.findAnyByMillIds(mills).orElse(
                        DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());
                deliveryDate.setDeliveryDate(fetchAnyDeliveryDate.getDeliveryDate());
                deliveryDate.setMaximumDeliveryDate(fetchAnyDeliveryDate.getMaximumDeliveryDate());
                deliveryDate.setMillIds(fetchAnyDeliveryDate.getMillIds());
            }

            try {
                User user = userRepo.findById(s.getValidateBy()).orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("UserService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
                UserDTO userDTO = modelMapper.map(user, UserDTO.class);
                userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(s.getValidateBy()).stream().map(UserMill::getMillId).toList()).stream().map(
                        mill -> {
                            MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                            millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                            millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                            millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                            StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                            millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                            millDTO.setState(millState);
                            return millDTO;
                        }
                ).toList());
                userDTO.setRole(userService.collectRoleBase(user));
                dto.setValidateUser(userDTO);
            } catch (Exception e) {
                log.error("Error in getting user", e);
                UserDTO userDTO = UserDTO.builder().build();
                dto.setValidateUser(userDTO);
            }

            // Party Broker Mapping
            if (s.getBrokerId() != null) {
                Broker broker = brokerRepo.findById(s.getBrokerId()).orElse(Broker.builder().build());
                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                brokerDTO.setStateName(brokerState);

                dto.setBroker(brokerDTO);
            } else if (s.getPartyId() != null) {
                Party party = partyRepo.findById(s.getPartyId()).orElse(Party.builder().build());
                PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                partyDto.setStateName(partyState);

                dto.setParty(partyDto);
            }

            // BhaavBookDTO Mapping
            BhaavBook bhaavBook = bhaavBookRepo.findById(s.getBhaavId()).orElse(BhaavBook.builder().build());
            BhaavBookDTO bhaavBookDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
            StateDTO bhaavState = modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            bhaavState.setStateName(LanguageDetect.getFieldValue(bhaavState, "stateName"));
            bhaavBookDTO.setStateName(bhaavState);

            bhaavBookDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(mill -> {
                MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                millDTO.setState(millState);
                return millDTO;
            }).toList());

            dto.setBhaav(bhaavBookDTO);

            StateDTO state = modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            state.setStateName(LanguageDetect.getFieldValue(state, "stateName"));
            dto.setState(state);

            // Traffic Color
            LocalDate today = LocalDate.now();
            LocalDate expectedDeliveryDate = LocalDate.from(s.getExpectedDeliveryDate());
            long daysDifference = ChronoUnit.DAYS.between(expectedDeliveryDate, today);
            long warningDays = deliveryDate.getMaximumDeliveryDate() - deliveryDate.getDeliveryDate();

            // Return
            return DeliveryTrackingDTO.builder()
                    .saudaBookDTO(dto)
                    .trafficColor(
                            daysDifference <= 0 ? TrafficColor.GREEN :
                                    daysDifference <= warningDays ? TrafficColor.YELLOW : TrafficColor.RED
                    )
                    .build();
        }).toList();
    }

    // Get all commited sauda reports
    public List<DeliveryTrackingDTO> getAllSaudaByPartyOrBroker(BhaavResponseDTO bhaavResponseDTO) throws AppException, InvalidArgumentException {
        Set<Long> allowBhaavIds = userMillRepo.findAllByUserId(userAuthProvider.getUser().getId())
                .stream()
                .flatMap(userMill -> bhaavBookRepo.findAllByMillId(userMill.getMillId()).stream())
                .map(BhaavBook::getId)
                .collect(Collectors.toSet());

        DeliveryDate deliveryDate = DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build();

        if (bhaavResponseDTO.getBrokerId() != null) {
            return saudaBookRepo.findAllByBrokerIdAndStatusNot(bhaavResponseDTO.getBrokerId(), SaudaStatus.CLOSED).stream().filter(
                    saudaBook -> allowBhaavIds.contains(saudaBook.getBhaavId())
            ).map(s -> {
                SaudaBookDTO dto = modelMapper.map(s, SaudaBookDTO.class);
                List<Long> mills = bhaavBookRepo.findById(s.getBhaavId()).orElse(BhaavBook.builder().millIds(new ArrayList<>()).build()).getMillIds();

                if (!ListUtils.isContain(deliveryDate.getMillIds(), mills)) {
                    DeliveryDate fetchAnyDeliveryDate = deliveryDateRepo.findAnyByMillIds(mills).orElse(
                            DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());
                    deliveryDate.setDeliveryDate(fetchAnyDeliveryDate.getDeliveryDate());
                    deliveryDate.setMaximumDeliveryDate(fetchAnyDeliveryDate.getMaximumDeliveryDate());
                    deliveryDate.setMillIds(fetchAnyDeliveryDate.getMillIds());
                }

                try {
                    User user = userRepo.findById(s.getValidateBy()).orElseThrow(() -> {
                        try {
                            return new EntityNotFoundException(massagesUtil.languageProcess("UserService.global.EntityNotFoundException.message", null));
                        } catch (InvalidArgumentException e) {
                            throw new RuntimeException(e);
                        }
                    });
                    UserDTO userDTO = modelMapper.map(user, UserDTO.class);
                    userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(s.getValidateBy()).stream().map(UserMill::getMillId).toList()).stream().map(
                            mill -> {
                                MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                                StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                                millDTO.setState(millState);
                                return millDTO;
                            }
                    ).toList());
                    userDTO.setRole(userService.collectRoleBase(user));
                    dto.setValidateUser(userDTO);
                } catch (Exception e) {
                    log.error("Error in getting user", e);
                    UserDTO userDTO = UserDTO.builder().build();
                    dto.setValidateUser(userDTO);
                }

                // Party Broker Mapping
                if (s.getBrokerId() != null) {
                    Broker broker = brokerRepo.findById(s.getBrokerId()).orElse(Broker.builder().build());
                    BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                    StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                    brokerDTO.setStateName(brokerState);

                    dto.setBroker(brokerDTO);
                } else if (s.getPartyId() != null) {
                    Party party = partyRepo.findById(s.getPartyId()).orElse(Party.builder().build());
                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                    partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                    partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                    StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                    partyDto.setStateName(partyState);

                    dto.setParty(partyDto);
                }

                // BhaavBookDTO Mapping
                BhaavBook bhaavBook = bhaavBookRepo.findById(s.getBhaavId()).orElse(BhaavBook.builder().build());
                BhaavBookDTO bhaavBookDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
                StateDTO bhaavState = modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                bhaavState.setStateName(LanguageDetect.getFieldValue(bhaavState, "stateName"));
                bhaavBookDTO.setStateName(bhaavState);

                bhaavBookDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(mill -> {
                    MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                    millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                    millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                    millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                    StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                    millDTO.setState(millState);
                    return millDTO;
                }).toList());

                dto.setBhaav(bhaavBookDTO);

                StateDTO state = modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                state.setStateName(LanguageDetect.getFieldValue(state, "stateName"));
                dto.setState(state);

                // Traffic Color
                LocalDate today = LocalDate.now();
                LocalDate expectedDeliveryDate = LocalDate.from(s.getExpectedDeliveryDate());
                long daysDifference = ChronoUnit.DAYS.between(expectedDeliveryDate, today);
                long warningDays = deliveryDate.getMaximumDeliveryDate() - deliveryDate.getDeliveryDate();

                // Return
                return DeliveryTrackingDTO.builder()
                        .saudaBookDTO(dto)
                        .trafficColor(
                                daysDifference <= 0 ? TrafficColor.GREEN :
                                        daysDifference <= warningDays ? TrafficColor.YELLOW : TrafficColor.RED
                        )
                        .build();
            }).toList();
        } else if (bhaavResponseDTO.getPartyId() != null) {
            return saudaBookRepo.findAllByPartyIdAndStatusNot(bhaavResponseDTO.getPartyId(), SaudaStatus.CLOSED).stream().filter(
                    saudaBook -> allowBhaavIds.contains(saudaBook.getBhaavId())
            ).map(s -> {
                SaudaBookDTO dto = modelMapper.map(s, SaudaBookDTO.class);
                List<Long> mills = bhaavBookRepo.findById(s.getBhaavId()).orElse(BhaavBook.builder().millIds(new ArrayList<>()).build()).getMillIds();

                if (!ListUtils.isContain(deliveryDate.getMillIds(), mills)) {
                    DeliveryDate fetchAnyDeliveryDate = deliveryDateRepo.findAnyByMillIds(mills).orElse(
                            DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());
                    deliveryDate.setDeliveryDate(fetchAnyDeliveryDate.getDeliveryDate());
                    deliveryDate.setMaximumDeliveryDate(fetchAnyDeliveryDate.getMaximumDeliveryDate());
                    deliveryDate.setMillIds(fetchAnyDeliveryDate.getMillIds());
                }

                try {
                    User user = userRepo.findById(s.getValidateBy()).orElseThrow(() -> {
                        try {
                            return new EntityNotFoundException(massagesUtil.languageProcess("UserService.global.EntityNotFoundException.message", null));
                        } catch (InvalidArgumentException e) {
                            throw new RuntimeException(e);
                        }
                    });
                    UserDTO userDTO = modelMapper.map(user, UserDTO.class);
                    userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(s.getValidateBy()).stream().map(UserMill::getMillId).toList()).stream().map(
                            mill -> {
                                MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                                StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                                millDTO.setState(millState);
                                return millDTO;
                            }
                    ).toList());
                    userDTO.setRole(userService.collectRoleBase(user));
                    dto.setValidateUser(userDTO);
                } catch (Exception e) {
                    log.error("Error in getting user", e);
                    UserDTO userDTO = UserDTO.builder().build();
                    dto.setValidateUser(userDTO);
                }

                // Party Broker Mapping
                if (s.getBrokerId() != null) {
                    Broker broker = brokerRepo.findById(s.getBrokerId()).orElse(Broker.builder().build());
                    BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                    brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                    brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                    StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                    brokerDTO.setStateName(brokerState);

                    dto.setBroker(brokerDTO);
                } else if (s.getPartyId() != null) {
                    Party party = partyRepo.findById(s.getPartyId()).orElse(Party.builder().build());
                    PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                    partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                    partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                    StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                    partyDto.setStateName(partyState);

                    dto.setParty(partyDto);
                }

                // BhaavBookDTO Mapping
                BhaavBook bhaavBook = bhaavBookRepo.findById(s.getBhaavId()).orElse(BhaavBook.builder().build());
                BhaavBookDTO bhaavBookDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
                StateDTO bhaavState = modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                bhaavState.setStateName(LanguageDetect.getFieldValue(bhaavState, "stateName"));
                bhaavBookDTO.setStateName(bhaavState);

                bhaavBookDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(mill -> {
                    MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                    millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                    millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                    millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                    StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                    millDTO.setState(millState);
                    return millDTO;
                }).toList());

                dto.setBhaav(bhaavBookDTO);

                StateDTO state = modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                state.setStateName(LanguageDetect.getFieldValue(state, "stateName"));
                dto.setState(state);

                // Traffic Color
                LocalDate today = LocalDate.now();
                LocalDate expectedDeliveryDate = LocalDate.from(s.getExpectedDeliveryDate());
                long daysDifference = ChronoUnit.DAYS.between(expectedDeliveryDate, today);
                long warningDays = deliveryDate.getMaximumDeliveryDate() - deliveryDate.getDeliveryDate();

                // Return
                return DeliveryTrackingDTO.builder()
                        .saudaBookDTO(dto)
                        .trafficColor(
                                daysDifference <= 0 ? TrafficColor.GREEN :
                                        daysDifference <= warningDays ? TrafficColor.YELLOW : TrafficColor.RED
                        )
                        .build();
            }).toList();
        } else {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }

    }

    // Generate sauda request & commit via phone
    public BhaavResponseDTO requestWithCommit(BhaavResponseDTO bhaavResponseDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        Long millId = userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList().get(0);
        DeliveryDate deliveryDate = deliveryDateRepo.findByMillId(millId).orElse(DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavResponseDTO.getBhaavBookId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        if (!bhaavBook.isActive()) {
            notificationService.sendNonActiveMassage(bhaavResponseDTO.getBrokerId());
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.requestSauda.ActiveAnyMore.message", null));
        }
        BigDecimal priceBookBasePrice = bhaavBook.getPriceBook().getOrDefault(bhaavResponseDTO.getState(), bhaavBook.getPrice());
        BhaavResponse bhaavResponse;
        if (bhaavResponseDTO.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(bhaavResponseDTO.getBrokerId()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavBook.getId(), broker.getId()).orElse(
                    BhaavResponse.builder()
                            .bhaavBookId(bhaavBook.getId())
                            .brokerId(broker.getId())
                            .priceBookBasePrice(priceBookBasePrice)
                            .build());
        } else if (bhaavResponseDTO.getPartyId() != null) {
            Party party = partyRepo.findById(bhaavResponseDTO.getPartyId()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndPartyId(bhaavBook.getId(), party.getId()).orElse(
                    BhaavResponse.builder()
                            .bhaavBookId(bhaavBook.getId())
                            .partyId(party.getId())
                            .priceBookBasePrice(priceBookBasePrice)
                            .build());
        } else {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        if (bhaavResponseDTO.getApproveStatus() != null) {
            if (bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REQUEST.name())) {
                bhaavResponse.setApproveStatus(ResponseStatus.REQUEST);
                bhaavResponse.setInNegotiationProcess(true);
            } else {
                bhaavResponse.setApproveStatus(ResponseStatus.COMMIT);
                bhaavResponse.setInNegotiationProcess(false);
            }
        } else {
            bhaavResponse.setApproveStatus(ResponseStatus.COMMIT);
            bhaavResponse.setInNegotiationProcess(false);
        }

        // First, Create Default Sauda Term and add it in bhaavResponse
        SaudaTerm saudaTerm = updateSaudaTerm(bhaavResponseDTO.getSaudaTerm(), null);
        if (!Objects.equals(saudaTerm.getId(), bhaavResponse.getSaudaTermId()))
            bhaavResponse.setSaudaTermId(saudaTerm.getId());

        bhaavResponse.setBrokerRequestPrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
        bhaavResponse.setLatestResponsePrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
        bhaavResponse.setBrokerRequestTruck(bhaavResponseDTO.getOfficerNegotiatedTruck());
        bhaavResponse.setQuantity(bhaavResponseDTO.getQuantity());
        if (bhaavResponseDTO.getApproveStatus() != null) {
            if (bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REQUEST.name())) {
                bhaavResponse.setBrokerStatus(ResponseStatus.REQUEST);
            } else {
                bhaavResponse.setBrokerStatus(ResponseStatus.ACCEPT);
            }
        } else {
            bhaavResponse.setBrokerStatus(ResponseStatus.ACCEPT);
        }
        bhaavResponse.setResponseBy(userAuthProvider.getUser().getId());
        bhaavResponse.setResponseTimeStamps(LocalDateTime.now());
        bhaavResponse.setState(bhaavResponseDTO.getState());
        bhaavResponse.setExpectedDeliveryDate(LocalDateTime.now().plusDays(deliveryDate.getDeliveryDate()));
        BhaavResponse finalBhaavResponse = bhaavResponseRepo.save(bhaavResponse);

        if (finalBhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            // Update Sauda Term
            bhaavResponseDTO.getSaudaTerm().setId(bhaavResponse.getSaudaTermId());
            SaudaTerm updateSaudaTerm = updateSaudaTerm(bhaavResponseDTO.getSaudaTerm(), bhaavResponse.getId());
            if (!Objects.equals(updateSaudaTerm.getId(), bhaavResponse.getSaudaTermId()))
                bhaavResponse.setSaudaTermId(updateSaudaTerm.getId());

            finalBhaavResponse.setInNegotiationProcess(false);
            if (!commitSaudaGenerate(finalBhaavResponse)) {
                bhaavResponseRepo.delete(finalBhaavResponse);
                throw new AppException(massagesUtil.languageProcess("SaudaService.processForwardRequest.AppException.message", null));
            }
        }

        BhaavResponseDTO dto = modelMapper.map(finalBhaavResponse, BhaavResponseDTO.class);
        dto.setBasePrice(bhaavBookRepo.collectBasePrice(finalBhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(finalBhaavResponse.getBhaavBookId()));
        if (finalBhaavResponse.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(finalBhaavResponse.getBrokerId()).orElse(Broker.builder().build());
            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
            StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
            brokerDTO.setStateName(brokerState);

            dto.setBroker(brokerDTO);
        } else if (finalBhaavResponse.getPartyId() != null) {
            Party party = partyRepo.findById(finalBhaavResponse.getPartyId()).orElse(Party.builder().build());
            PartyDto partyDto = modelMapper.map(party, PartyDto.class);
            partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
            partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
            StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
            partyDto.setStateName(partyState);

            dto.setParty(partyDto);
        }
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(finalBhaavResponse.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        dto.setStateName(stateDTO);
        if (finalBhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationService.sendApproveNotification(finalBhaavResponse.getBrokerId(), finalBhaavResponse, dto); // Send success massage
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

    public Map<String, Object> sendSMSToUnReceivedUser(BhaavBookDTO bhaavBookDTO) throws EntityNotFoundException {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavBookDTO.getId()).orElse(SMSRecord.builder().brokerIds(new ArrayList<>()).partiesIds(new ArrayList<>()).build());
        List<Long> brokerIds;
        if (smsRecord.getBrokerIds() == null || smsRecord.getBrokerIds().isEmpty())
            brokerIds = brokerRepo.findAllByBlockFalse().stream().map(Broker::getId).toList();
        else
            brokerIds = brokerRepo.findAllByIdNotInAndBlockFalse(smsRecord.getBrokerIds()).stream().map(Broker::getId).toList();

        List<Long> partyIds;
        if (smsRecord.getPartiesIds() == null || smsRecord.getPartiesIds().isEmpty())
            partyIds = partyRepo.findAllByBlockFalse().stream().map(Party::getId).toList();
        else
            partyIds = partyRepo.findAllByIdNotInAndBlockFalse(smsRecord.getBrokerIds()).stream().map(Party::getId).toList();


        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavBookDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        if (bhaavBookDTO.getRequestType().equalsIgnoreCase(NotificationRequestType.INDIVIDUAL.name()))
            notificationService.sendNotification(bhaavBookDTO, bhaavBook);
        else {
            bhaavBookDTO.setBrokerIds(brokerIds);
            bhaavBookDTO.setPartyIds(partyIds);
            bhaavBookDTO.setRequestType(NotificationRequestType.INDIVIDUAL.name());
            notificationService.sendNotification(bhaavBookDTO, bhaavBook);
        }
        return Map.of();
    }

    public Map<String, Object> collectGetSMSCount(Long bhaavBookId) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavBookId).orElse(SMSRecord.builder().brokerIds(new ArrayList<>()).partiesIds(new ArrayList<>()).build());
        return Map.of(
                "smsCount", (smsRecord.getBrokerIds().size() + smsRecord.getPartiesIds().size())
        );
    }

    public BhaavResponseDTO cancelSauda(Long bhaavResponseId) throws InvalidArgumentException, EntityNotFoundException {
        BhaavResponse bhaavResponse = bhaavResponseRepo.findById(bhaavResponseId).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        SaudaBook saudaBook = saudaBookRepo.findByBhaavResponseId(bhaavResponseId).orElseThrow(() -> {
            try {
                return new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.invalid.sauda.InvalidArgumentException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        saudaBookRepo.delete(saudaBook);

//        bhaavResponse.setApproveStatus(ResponseStatus.PENDING);
        bhaavResponse.setApproveStatus(ResponseStatus.REJECT);
        bhaavResponse = bhaavResponseRepo.save(bhaavResponse);
        BhaavResponseDTO dto = modelMapper.map(bhaavResponse, BhaavResponseDTO.class);

        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        if (bhaavResponse.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build());
            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
            brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
            brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
            StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
            brokerDTO.setStateName(brokerState);

            dto.setBroker(brokerDTO);
        } else if (bhaavResponse.getPartyId() != null) {
            Party party = partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build());
            PartyDto partyDto = modelMapper.map(party, PartyDto.class);
            partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
            partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
            StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
            partyDto.setStateName(partyState);

            dto.setParty(partyDto);
        }
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        dto.setStateName(stateDTO);
        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(bhaavResponse.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
        return dto;
    }

    public List<DeliveryTrackingDTO> getAllSaudaWithoutDateAndTime() throws AppException, InvalidArgumentException {
        Set<Long> allowBhaavIds = userMillRepo.findAllByUserId(userAuthProvider.getUser().getId())
                .stream()
                .flatMap(userMill -> bhaavBookRepo.findAllByMillId(userMill.getMillId()).stream())
                .map(BhaavBook::getId)
                .collect(Collectors.toSet());

        DeliveryDate deliveryDate = DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build();

        return saudaBookRepo.findAllByStatusNot(SaudaStatus.CLOSED).stream().filter(
                saudaBook -> allowBhaavIds.contains(saudaBook.getBhaavId())
        ).map(s -> {
            SaudaBookDTO dto = modelMapper.map(s, SaudaBookDTO.class);
            List<Long> mills = bhaavBookRepo.findById(s.getBhaavId()).orElse(BhaavBook.builder().millIds(new ArrayList<>()).build()).getMillIds();

            if (!ListUtils.isContain(deliveryDate.getMillIds(), mills)) {
                DeliveryDate fetchAnyDeliveryDate = deliveryDateRepo.findAnyByMillIds(mills).orElse(
                        DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());
                deliveryDate.setDeliveryDate(fetchAnyDeliveryDate.getDeliveryDate());
                deliveryDate.setMaximumDeliveryDate(fetchAnyDeliveryDate.getMaximumDeliveryDate());
                deliveryDate.setMillIds(fetchAnyDeliveryDate.getMillIds());
            }

            try {
                User user = userRepo.findById(s.getValidateBy()).orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("UserService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
                UserDTO userDTO = modelMapper.map(user, UserDTO.class);
                userDTO.setMill(millRepo.findAllById(userMillRepo.findAllByUserId(s.getValidateBy()).stream().map(UserMill::getMillId).toList()).stream().map(
                        mill -> {
                            MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                            millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                            millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                            millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                            StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                            millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                            millDTO.setState(millState);
                            return millDTO;
                        }
                ).toList());
                userDTO.setRole(userService.collectRoleBase(user));
                dto.setValidateUser(userDTO);
            } catch (Exception e) {
                log.error("Error in getting user", e);
                UserDTO userDTO = UserDTO.builder().build();
                dto.setValidateUser(userDTO);
            }

            // Party Broker Mapping
            if (s.getBrokerId() != null) {
                Broker broker = brokerRepo.findById(s.getBrokerId()).orElse(Broker.builder().build());
                BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
                brokerDTO.setName(LanguageDetect.getFieldValue(brokerDTO, "name"));
                brokerDTO.setAddress(LanguageDetect.getFieldValue(brokerDTO, "address"));
                StateDTO brokerState = modelMapper.map(stateRepo.findById(broker.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                brokerState.setStateName(LanguageDetect.getFieldValue(brokerState, "stateName"));
                brokerDTO.setStateName(brokerState);

                dto.setBroker(brokerDTO);
            } else if (s.getPartyId() != null) {
                Party party = partyRepo.findById(s.getPartyId()).orElse(Party.builder().build());
                PartyDto partyDto = modelMapper.map(party, PartyDto.class);
                partyDto.setName(LanguageDetect.getFieldValue(partyDto, "name"));
                partyDto.setAddress(LanguageDetect.getFieldValue(partyDto, "address"));
                StateDTO partyState = modelMapper.map(stateRepo.findById(party.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                partyState.setStateName(LanguageDetect.getFieldValue(partyState, "stateName"));
                partyDto.setStateName(partyState);

                dto.setParty(partyDto);
            }

            // BhaavBookDTO Mapping
            BhaavBook bhaavBook = bhaavBookRepo.findById(s.getBhaavId()).orElse(BhaavBook.builder().build());
            BhaavBookDTO bhaavBookDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
            StateDTO bhaavState = modelMapper.map(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            bhaavState.setStateName(LanguageDetect.getFieldValue(bhaavState, "stateName"));
            bhaavBookDTO.setStateName(bhaavState);

            bhaavBookDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(mill -> {
                MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                millDTO.setState(millState);
                return millDTO;
            }).toList());

            dto.setBhaav(bhaavBookDTO);

            StateDTO state = modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
            state.setStateName(LanguageDetect.getFieldValue(state, "stateName"));
            dto.setState(state);

            // Traffic Color
            LocalDate today = LocalDate.now();
            LocalDate expectedDeliveryDate = LocalDate.from(s.getExpectedDeliveryDate());
            long daysDifference = ChronoUnit.DAYS.between(expectedDeliveryDate, today);
            long warningDays = deliveryDate.getMaximumDeliveryDate() - deliveryDate.getDeliveryDate();

            // Return
            return DeliveryTrackingDTO.builder()
                    .saudaBookDTO(dto)
                    .trafficColor(
                            daysDifference <= 0 ? TrafficColor.GREEN :
                                    daysDifference <= warningDays ? TrafficColor.YELLOW : TrafficColor.RED
                    )
                    .build();
        }).toList();
    }


    // Helper Methods

    private boolean commitSaudaGenerate(BhaavResponse bhaavResponse) {
        try {
            DeliveryDate deliveryDate = deliveryDateRepo.findAll().get(0);
            List<String> saudaIds = saudaBookRepo.collectAllSaudaIds();
            String saudaId = generateSaudaId(saudaIds);
            SaudaBook saudaBook = saudaBookRepo.findByBhaavResponseId(bhaavResponse.getId()).orElse(SaudaBook.builder().build());
            saudaBook.setSaudaId(saudaId);
            saudaBook.setQuantity(bhaavResponse.getQuantity());
            saudaBook.setBhaavResponseId(bhaavResponse.getId());
            saudaBook.setBhaavId(bhaavResponse.getBhaavBookId());
            saudaBook.setBrokerId(bhaavResponse.getBrokerId());
            saudaBook.setPartyId(bhaavResponse.getPartyId());
            saudaBook.setState(bhaavResponse.getState());
            saudaBook.setTruck(bhaavResponse.getBrokerRequestTruck());
            saudaBook.setPrice(bhaavResponse.getBrokerRequestPrice());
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

    private SaudaTerm updateSaudaTerm(SaudaTermDTO saudaTermDTO, Long bhaavResponseId) {
        SaudaTerm saudaTerm;
        if (saudaTermDTO.getId() == null)
            saudaTerm = SaudaTerm.builder().build();
        else
            saudaTerm = saudaTermRepo.findById(saudaTermDTO.getId()).orElse(SaudaTerm.builder().build());
        PartialUpdateUtil.updateIfNotNull(bhaavResponseId, saudaTerm::setBhaavResponseId);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getWeightment(), saudaTerm::setWeightment);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getFinalWeightment(), saudaTerm::setFinalWeightment);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getPaymentTerm(), saudaTerm::setPaymentTerm);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getPacking(), saudaTerm::setPacking);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getFreight(), saudaTerm::setFreight);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getSaudaRetention(), saudaTerm::setSaudaRetention);
        return saudaTermRepo.save(saudaTerm);
    }
}
