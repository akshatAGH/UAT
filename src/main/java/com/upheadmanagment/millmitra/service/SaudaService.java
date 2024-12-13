/*
 *
 *  * Copyright (c) Uphead Management 2024.  All rights reserved.
 *  * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  * including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.BhaavBookDTO;
import com.upheadmanagment.millmitra.dto.MillDTO;
import com.upheadmanagment.millmitra.dto.SaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.StateDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.MassageStatus;
import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.enums.ResponseStatus;
import com.upheadmanagment.millmitra.enums.SuffixFiledType;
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

    public BhaavBookDTO createBhaav(BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException, EntityNotFoundException {
        if (!NotificationRequestType.isTypeExist(bhaavBookDTO.getRequestType())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.createBhaav.InvalidArgumentException.message", null));
        }
        BhaavBook bhaavBook = BhaavBook.builder()
                .quantity(bhaavBookDTO.getQuantity())
                .trucks(bhaavBookDTO.getTrucks())
                .price(bhaavBookDTO.getPrice())
                .deliveryDate(LocalDateTime.parse(bhaavBookDTO.getDeliveryDate()))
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

    public BhaavBookDTO makeRequest(SaudaResponseDTO saudaResponseDTO) throws EntityNotFoundException, InvalidArgumentException {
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

        SaudaResponse saudaResponse = saudaResponseRepo.findByBhaavBookIdAndMerchantId(bhaavBook.getId(), merchant.getId()).orElse(
                SaudaResponse.builder()
                        .bhaavBookId(bhaavBook.getId())
                        .merchantId(merchant.getId())
                        .inNegotiationProcess(false)
                        .build());
        saudaResponse.setState(saudaResponseDTO.getState());
        saudaResponse.setQuantity(saudaResponseDTO.getQuantity());
        saudaResponse.setMerchantStatus(saudaResponseDTO.getMerchantStatus().equalsIgnoreCase(ResponseStatus.REJECT.name())
                ? ResponseStatus.REJECT
                : (
                saudaResponseDTO.getMerchantRequestPrice().compareTo(bhaavBook.getPrice()) < 0 // if merchant price is less than book price
                        ? ResponseStatus.ACCEPT
                        : ResponseStatus.REQUEST
        ));
        saudaResponse.setMerchantRequestPrice(saudaResponseDTO.getMerchantRequestPrice());
        saudaResponse.setApproveStatus(ResponseStatus.PENDING);
        if (!saudaResponse.getSendMassageStatus().equals(MassageStatus.NONE))
            saudaResponse.setSendMassageStatus(MassageStatus.REPLY);
        saudaResponseRepo.save(saudaResponse);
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

    public List<SaudaResponseDTO> getAllRequest(Long bhaavBookId) {
        return saudaResponseRepo.findAllByBhaavBookId(bhaavBookId).stream().map(s -> {
            SaudaResponseDTO dto = modelMapper.map(s, SaudaResponseDTO.class);
            dto.setBasePrice(bhaavBookRepo.collectBasePrice(s.getBhaavBookId()));
            dto.setDeliveryDate(bhaavBookRepo.findDeliveryDateById(s.getBhaavBookId()));
            dto.setMerchantName(merchantRepo.findById(s.getMerchantId()).orElse(Merchant.builder().build()).getName());
            dto.setStateName(modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> {
                log.info("state not found with id: {}", s.getState());
                return State.builder().build();
            }), StateDTO.class));
            return dto;
        }).toList();
    }

    public SaudaResponseDTO purchaseExecutiveProcess(SaudaResponseDTO saudaResponseDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        SaudaResponse saudaResponse = saudaResponseRepo.findById(saudaResponseDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.saudaResponse.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        saudaResponse.setApproveStatus(
                saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REJECT.name()) ? ResponseStatus.REJECT :
                        saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name()) ? ResponseStatus.COMMIT :
                                saudaResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REQUEST.name()) ? ResponseStatus.REQUEST : ResponseStatus.PENDING);

        saudaResponse.setResponseTimeStamps(LocalDateTime.now());
        saudaResponse.setResponseBy(userAuthProvider.getUser().getId());
        saudaResponseRepo.save(saudaResponse);
        SaudaResponseDTO dto = modelMapper.map(saudaResponse, SaudaResponseDTO.class);
        dto.setBasePrice(bhaavBookRepo.collectBasePrice(saudaResponse.getBhaavBookId()));
        dto.setDeliveryDate(bhaavBookRepo.findDeliveryDateById(saudaResponse.getBhaavBookId()));
        dto.setMerchantName(merchantRepo.findById(saudaResponse.getMerchantId()).orElse(Merchant.builder().build()).getName());
        dto.setStateName(modelMapper.map(stateRepo.findById(saudaResponse.getState()).orElseGet(() -> {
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
                    dto.setBasePrice(bhaavBookRepo.collectBasePrice(s.getBhaavBookId()));
                    dto.setDeliveryDate(bhaavBookRepo.findDeliveryDateById(s.getBhaavBookId()));
                    dto.setMerchantName(merchantRepo.findById(s.getMerchantId()).orElse(Merchant.builder().build()).getName());
                    dto.setStateName(modelMapper.map(stateRepo.findById(s.getState()).orElseGet(() -> {
                        log.info("state not found with id: {}", s.getState());
                        return State.builder().build();
                    }), StateDTO.class));
                    return dto;
                })
                .toList();
    }

    public SaudaResponseDTO processForwardRequest(SaudaResponseDTO saudaResponseDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        SaudaResponse saudaResponse = saudaResponseRepo.findById(saudaResponseDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.saudaResponse.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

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
        SaudaResponseDTO dto = modelMapper.map(saudaResponse, SaudaResponseDTO.class);
        dto.setBasePrice(bhaavBookRepo.collectBasePrice(saudaResponse.getBhaavBookId()));
        dto.setDeliveryDate(bhaavBookRepo.findDeliveryDateById(saudaResponse.getBhaavBookId()));
        dto.setMerchantName(merchantRepo.findById(saudaResponse.getMerchantId()).orElse(Merchant.builder().build()).getName());
        dto.setStateName(modelMapper.map(stateRepo.findById(saudaResponse.getState()).orElseGet(() -> {
            log.info("state not found with id: {}", saudaResponse.getState());
            return State.builder().build();
        }), StateDTO.class));

        if (saudaResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationService.sendApproveNotification(saudaResponse.getMerchantId(), saudaResponse, dto); // Send success massage
        } else if (saudaResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
            notificationService.negotiationMassageSend(saudaResponse.getMerchantId(), saudaResponse.getBhaavBookId(), saudaResponse);
        } else if (saudaResponse.getApproveStatus().equals(ResponseStatus.REJECT)) {
            notificationService.sendRejectNotification(saudaResponse.getMerchantId(), saudaResponse); // Send reject massage
        }
        return dto;
    }

    //    public boolean commitSaudaGenerate(SaudaResponse saudaResponse){
//
//    }
//
    public String generateSaudaId() {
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
            saudaIdParameter.setLastSuffixSequence(suffix);
            saudaIdParameterRepo.save(saudaIdParameter);
        } else if (saudaIdParameter.getSuffix().equals(SuffixFiledType.TEXT)) {
            suffix = nextSequentialAlphabetisation(saudaIdParameter.getLastSuffixSequence(), saudaIdParameter.getSuffixLength(), saudaIdParameter.getUpdatedAt());
            saudaIdParameter.setLastSuffixSequence(suffix);
            saudaIdParameterRepo.save(saudaIdParameter);
        } else {
            suffix = String.valueOf(LocalDateTime.now().atZone(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli());
        }

        return saudaIdParameter.getPrefix() + saudaIdParameter.getFieldSeparator().getValue() + value + saudaIdParameter.getFieldSeparator().getValue() + suffix;
    }

    public static String generateRandomString(Long length) {
        String ALPHABETIC_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        SecureRandom RANDOM = new SecureRandom();
        StringBuilder stringBuilder = new StringBuilder();

        for (int i = 0; i < length; i++) {
            int randomIndex = RANDOM.nextInt(ALPHABETIC_CHARACTERS.length());
            stringBuilder.append(ALPHABETIC_CHARACTERS.charAt(randomIndex));
        }
        return stringBuilder.toString();
    }

    public String nextSequentialNumerical(String lastSuffixSequence, Long length, LocalDateTime lastUpdatedAt) {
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

    public String nextSequentialAlphabetisation(String lastSuffixSequence, Long length, LocalDateTime lastUpdatedAt) {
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
