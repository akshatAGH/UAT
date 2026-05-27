/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.sauda.purchase;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.PurchaseSupplier;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.PurchaseSuppliersId;
import com.upheadmanagment.millmitra.dto.request_response.dispatch.DeliveryTrackingDTO;
import com.upheadmanagment.millmitra.dto.request_response.notification.PurchaseCallBackRequest;
import com.upheadmanagment.millmitra.dto.request_response.notification.PurchaseNegotiateInformation;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.*;
import com.upheadmanagment.millmitra.dto.request_response.sauda.purchase.SaudaPriceHistoryDTO;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.AllSaudaReport;
import com.upheadmanagment.millmitra.dto.request_response.setting.purchase.StateDTO;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.notification.SMSRecord;
import com.upheadmanagment.millmitra.entity.prices.PriceBook;
import com.upheadmanagment.millmitra.entity.sauda.purchase.*;
import com.upheadmanagment.millmitra.entity.settings.purchase.DeliveryDate;
import com.upheadmanagment.millmitra.entity.settings.purchase.SaudaIdParameter;
import com.upheadmanagment.millmitra.entity.settings.purchase.State;
import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.global.MassageStatus;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.enums.global.Separator;
import com.upheadmanagment.millmitra.enums.purchase.SaudaStatus;
import com.upheadmanagment.millmitra.enums.purchase.TrafficColor;
import com.upheadmanagment.millmitra.enums.purchase.form.SuffixFiledType;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.inward.InboundDetailsRepo;
import com.upheadmanagment.millmitra.repository.inward.QualityCheckReportRepo;
import com.upheadmanagment.millmitra.repository.inward.ShipmentRepo;
import com.upheadmanagment.millmitra.repository.prices.PriceBookRepo;
import com.upheadmanagment.millmitra.repository.sauda.purchase.*;
import com.upheadmanagment.millmitra.repository.sauda.purchase.SaudaPriceHistoryRepo;
import com.upheadmanagment.millmitra.repository.setting.DeliveryDateRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.repository.setting.StateRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.auth.UserService;
import com.upheadmanagment.millmitra.service.contactmanagement.BrokerPartyAndSegmentationService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.service.notification.NotificationServicePurchase;
import com.upheadmanagment.millmitra.service.setting.MillService;
import com.upheadmanagment.millmitra.service.setting.purchase.StateService;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.ListUtils;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import com.upheadmanagment.millmitra.service.notification.MailSender;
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
public class SaudaService extends BaseService {
    @Autowired
    private BhaavBookRepo bhaavBookRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private NotificationServicePurchase notificationServicePurchase;
    @Autowired
    private MailSender mailNotifier;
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
    @Autowired
    private BrokerPartyAndSegmentationService brokerPartyAndSegmentationService;
    @Autowired
    private MillService millService;
    @Autowired
    private StateService stateService;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private InboundDetailsRepo inboundDetailsRepo;
    @Autowired
    private ShipmentRepo shipmentRepo;
    @Autowired
    private QualityCheckReportRepo qualityCheckReportRepo;
    @Autowired
    private SaudaPriceHistoryRepo saudaPriceHistoryRepo;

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

    // Issue & Optimization :
    //  1. In createDraft method, Remove unused object from response Like mill & State
    @Transactional
    public BhaavBookDTO createDraft(BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();
        DraftBhaav draftBhaav = modelMapper.map(bhaavBookDTO, DraftBhaav.class);
        draftBhaav.setPrice(bhaavBookDTO.getPrice());
        draftBhaav.setState(bhaavBookDTO.getState());
        draftBhaav.setTrucks(bhaavBookDTO.getTrucks());
        Map<Long, BigDecimal> todayPriceBook = priceBookRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream()
                .collect(Collectors.toMap(
                        PriceBook::getStateId,
                        PriceBook::getPrice,
                        BigDecimal::max
                ));
        draftBhaav.setPriceBook(todayPriceBook);
        draftBhaav.setMillIds(userAuthProvider.getUserDetails().getMills());
        draftBhaav.setActive(true);
        DraftBhaav savedDraft = draftBhaavRepo.save(draftBhaav);

        BhaavBookDTO responseDTO = modelMapper.map(savedDraft, BhaavBookDTO.class);
        responseDTO.setStateName(stateService.mapFromStateEntity(stateRepo.findById(savedDraft.getState()).orElseGet(() -> State.builder().build())));
        responseDTO.setMills(millRepo.findAllById(savedDraft.getMillIds()).stream().map(millService::mapFromMillEntity).toList());

        if (draftBhaav.isActive() && !draftBhaav.isDraft()) {
            firebaseService.sendNotification(
                    "Base Price Approval Required",
                    user.getFirstName() + " " + user.getLastName() + " has requested approval of base price " + draftBhaav.getPrice() + " for " + responseDTO.getStateName().getStateName(),
                    "dashboard",
                    Roles.PURCHASE_HEAD,
                    Map.of("index", "1", "subindex", "0")
            );
        }

        return responseDTO;
    }

    @Transactional
    public BhaavBookDTO editDraft(BhaavBookDTO bhaavBookDTO) throws AppException, InvalidArgumentException {
        DraftBhaav draftBhaav = draftBhaavRepo.findById(bhaavBookDTO.getId()).orElse(DraftBhaav.builder().build());

        PartialUpdateUtil.updateIfNotNull(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()), draftBhaav::setMillIds);
        PartialUpdateUtil.updateBooleanIfNotNull(bhaavBookDTO.getActive(), draftBhaav::setActive);
//        if (bhaavBookDTO.getTrucks() >= 0)
//            PartialUpdateUtil.updateIfNotNull(bhaavBookDTO.getTrucks(), draftBhaav::setTrucks);
        PartialUpdateUtil.updateIfNotNull(bhaavBookDTO.getPrice(), draftBhaav::setPrice);
//        PartialUpdateUtil.updateIfNotNull(bhaavBookDTO.getExpectedDeliveryDate(), draftBhaav::setExpectedDeliveryDate);
//        PartialUpdateUtil.updateIfNotNull(bhaavBookDTO.getState(), draftBhaav::setState);
        PartialUpdateUtil.updateIfNotNull(bhaavBookDTO.getRequestType(), draftBhaav::setRequestType);
        PartialUpdateUtil.updateBooleanIfNotNull(bhaavBookDTO.getApproved(), draftBhaav::setApproved);
        DraftBhaav savedDraft = draftBhaavRepo.save(draftBhaav);

        BhaavBookDTO responseDTO = modelMapper.map(savedDraft, BhaavBookDTO.class);
        responseDTO.setStateName(stateService.mapFromStateEntity(stateRepo.findById(savedDraft.getState()).orElseGet(() -> State.builder().build())));
        responseDTO.setMills(millRepo.findAllById(savedDraft.getMillIds()).stream().map(millService::mapFromMillEntity).toList());


        String stateName = stateRepo.findById(savedDraft.getState()).orElse(State.builder().build()).getStateName();
        String status = !savedDraft.isActive() ? "Rejected" :
                (savedDraft.isApproved() ?
                        (Objects.nonNull(bhaavBookDTO.getPrice()) && bhaavBookDTO.getPrice().compareTo(BigDecimal.ZERO) > 0 ? "Updated" : "Approved")
                        : "Approved");

        if (savedDraft.isActive() && !savedDraft.isDraft()) {
            firebaseService.sendNotification(
                    "Sauda " + status,
                    "Base price of " + savedDraft.getPrice() + " for " + stateName + " has been " + status.toLowerCase(),
                    "dashboard",
                    Roles.PURCHASE_HEAD,
                    Map.of(
                            "index", "1", "subindex", "0"
                    )
            );
        }

        return responseDTO;
    }

    public List<BhaavBookDTO> getAllDraft(LocalDateTime dateTime) throws JsonProcessingException {
        LocalDate dateOnly = dateTime.toLocalDate();
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        return draftBhaavRepo.findAllByMillIdAndCreatedAtBetween(millsJson, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream().map(draftBhaav -> {
            BhaavBookDTO responseDTO = modelMapper.map(draftBhaav, BhaavBookDTO.class);
            responseDTO.setStateName(stateService.mapFromStateEntity(stateRepo.findById(draftBhaav.getState()).orElseGet(() -> State.builder().build())));
            responseDTO.setMills(millRepo.findAllById(draftBhaav.getMillIds()).stream().map(millService::mapFromMillEntity).toList());
            return responseDTO;
        }).toList();
    }

    public List<BhaavBookDTO> getAllRequestDraft(LocalDateTime dateTime) {
        LocalDate dateOnly = dateTime.toLocalDate();
        List<Long> millIds = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());

        return draftBhaavRepo.findByApprovedFalseAndDraftFalseAndActiveTrueAndCreatedAtBetween(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream()
                .filter(draftBhaav -> ListUtils.isContain(millIds, draftBhaav.getMillIds()))
                .map(draftBhaav -> {
                    BhaavBookDTO responseDTO = modelMapper.map(draftBhaav, BhaavBookDTO.class);
                    responseDTO.setStateName(stateService.mapFromStateEntity(stateRepo.findById(draftBhaav.getState()).orElseGet(() -> State.builder().build())));
                    BigDecimal priceBookBasePrice = draftBhaav.getPriceBook().getOrDefault(draftBhaav.getState(), draftBhaav.getPrice());
                    responseDTO.setPriceBookBasePrice(priceBookBasePrice);
                    responseDTO.setMills(millRepo.findAllById(draftBhaav.getMillIds()).stream().map(millService::mapFromMillEntity).toList());
                    responseDTO.setCreatedUser(userService.mapFromUserEntity(userRepo.findById(draftBhaav.getCreatedBy()).orElse(User.builder().build())));
                    return responseDTO;
                }).toList();
    }

    @Transactional
    public BhaavBookDTO processBhaav(BhaavBookDTO bhaavBookDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        DraftBhaav draftBhaav = draftBhaavRepo.findById(bhaavBookDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null)));

        BhaavBook bhaavBook = BhaavBook.builder()
                .trucks(draftBhaav.getTrucks())
                .price(draftBhaav.getPrice())
                .expectedDeliveryDate(draftBhaav.getExpectedDeliveryDate())
                .state(draftBhaav.getState())
                .active(true)
                .millIds(draftBhaav.getMillIds())
                .priceBook(draftBhaav.getPriceBook())
                .build();

        if (bhaavBook.getTrucks() <= 0 || bhaavBook.getPrice().compareTo(BigDecimal.ZERO) <= 0) { // return error if quantity or price is zero
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.createBhaav.withZeroQuantityAndPrice.message", null));
        }

        bhaavBook = bhaavBookRepo.save(bhaavBook);
        bhaavBookDTO.setRequestType(draftBhaav.getRequestType());

//        draftBhaav.setDeleted(true);
//        draftBhaavRepo.save(draftBhaav);
        draftBhaavRepo.delete(draftBhaav);
        BhaavBookDTO responseDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
        responseDTO.setStateName(stateService.mapFromStateEntity(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build())));
        responseDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(millService::mapFromMillEntity).toList());
        responseDTO.setCreatedUser(userService.mapFromUserEntity(userRepo.findById(bhaavBook.getCreatedBy()).orElseGet(() -> User.builder().build())));
        notificationServicePurchase.sendNetworkMessage(responseDTO, bhaavBook, true, new PurchaseSupplier(
                bhaavBookDTO.getBrokerIds(),
                bhaavBookDTO.getPartyIds(),
                bhaavBookDTO.getSegmentIds()
        ));

        firebaseService.sendNotification(
                "Base Price Sent To Network",
                userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName() + " has set a base price of " + bhaavBook.getPrice() + " for " + responseDTO.getStateName().getStateName(),
                "dashboard",
                Roles.PURCHASE_EXECUTIVE,
                Map.of(
                        "index", "1",
                        "subindex", "0"
                )
        );
        return responseDTO;
    }

    // Create a new Bhaav
    @Transactional
    public BhaavBookDTO createBhaav(BhaavBookDTO bhaavBookDTO) throws InvalidArgumentException {
        if (bhaavBookDTO.getTrucks() <= 0 || bhaavBookDTO.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.createBhaav.withZeroQuantityAndPrice.message", null));
        }
        if (!NotificationRequestType.isTypeExist(bhaavBookDTO.getRequestType())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.createBhaav.InvalidArgumentException.message", null));
        }


        Map<Long, BigDecimal> todayPriceBook = priceBookRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream()
                .collect(Collectors.toMap(
                        PriceBook::getStateId,
                        PriceBook::getPrice,
                        BigDecimal::max
                ));

        BhaavBook bhaavBook = BhaavBook.builder()
                .trucks(bhaavBookDTO.getTrucks())
                .price(bhaavBookDTO.getPrice())
                .expectedDeliveryDate(bhaavBookDTO.getExpectedDeliveryDate())
                .state(bhaavBookDTO.getState())
                .active(true)
                .millIds(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()))
                .priceBook(todayPriceBook)
                .build();

        bhaavBook = bhaavBookRepo.save(bhaavBook);

        BhaavBookDTO responseDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
        responseDTO.setStateName(stateService.mapFromStateEntity(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build())));
        responseDTO.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(millService::mapFromMillEntity).toList());
        responseDTO.setCreatedUser(userService.mapFromUserEntity(userRepo.findById(bhaavBook.getCreatedBy()).orElseGet(() -> User.builder().build())));
        notificationServicePurchase.sendNetworkMessage(responseDTO, bhaavBook, true, new PurchaseSupplier(
                bhaavBookDTO.getBrokerIds(),
                bhaavBookDTO.getPartyIds(),
                bhaavBookDTO.getSegmentIds()
        ));
        return responseDTO;
    }

    public List<BhaavBookDTO> getAllBhaavBaseOnDate(LocalDateTime dateTime) throws JsonProcessingException {
        LocalDate dateOnly = dateTime.toLocalDate();
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        List<BhaavBook> bhaavBook = bhaavBookRepo.findAllByMillIdAndCreatedAtBetween(millsJson, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay());

        return bhaavBook.stream().map(s -> {
            BhaavBookDTO dto = modelMapper.map(s, BhaavBookDTO.class);
            dto.setStateName(stateService.mapFromStateEntity(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build())));
            dto.setMills(millRepo.findAllById(s.getMillIds()).stream().map(millService::mapFromMillEntity).toList());
            if (s.isDirectSauda()) {
                if (!bhaavResponseRepo.isAnyApprovedAsCommit(s.getId()))
                    dto.setActive(false);
            }
            return dto;
        }).toList();
    }

    // Get all Bhaav with pagination
    public ContainWithPageInformation getAllBhaav(int page, int size) {
        // Create a Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<BhaavBook> bhaavBookPage = bhaavBookRepo.findAllByDeletedFalse(pageable);

        // Convert each BhaavBook entity to BhaavBookDTO
        List<BhaavBookDTO> bhaavBookDTOs = bhaavBookPage.getContent().stream().map(bhaavBook -> {
            BhaavBookDTO dto = modelMapper.map(bhaavBook, BhaavBookDTO.class);
            dto.setStateName(stateService.mapFromStateEntity(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build())));
            dto.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(millService::mapFromMillEntity).toList());
            return dto;
        }).toList();

        // Return response as a ContainWithPageInformation object
        return new ContainWithPageInformation(
                bhaavBookDTOs,
                new Pagination(bhaavBookPage.getNumber(), bhaavBookPage.getTotalElements(), bhaavBookPage.getTotalPages())
        );
    }

    // Deactivate a Bhaav
    @Transactional
    public BhaavBookDTO deActiveBhaav(BhaavBookDTO bhaavBookDTO) throws EntityNotFoundException {
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavBookDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null)));
        PartialUpdateUtil.updateBooleanIfNotNull(bhaavBookDTO.getActive(), bhaavBook::setActive);
        BhaavBookDTO response = modelMapper.map(bhaavBookRepo.save(bhaavBook), BhaavBookDTO.class);
        response.setStateName(stateService.mapFromStateEntity(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build())));
        response.setMills(millRepo.findAllById(bhaavBook.getMillIds()).stream().map(millService::mapFromMillEntity).toList());

        firebaseService.sendNotification(
                bhaavBook.isActive() ? "Bhaav Book Activated" : "Bhaav Book Deactivated",
                bhaavBook.isActive() ? "Bhaav Book with ID: " + bhaavBook.getId() + " has been activated." : "Bhaav Book with ID: " + bhaavBook.getId() + " has been deactivated.",
                "dashboard",
                Roles.PURCHASE_EXECUTIVE,
                Map.of(
                        "index", "1", "subindex", "0"
                )
        );
        return response;
    }

    // Callback URL (WEBHOOK)
    @Transactional
    public BhaavBookDTO makeRequest(PurchaseCallBackRequest bhaavResponseDTO) throws EntityNotFoundException, InvalidArgumentException {
        if (!StringUtils.hasLength(bhaavResponseDTO.bhaavBookId()) || !StringUtils.hasLength(bhaavResponseDTO.whatsappNumber()))
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.CallbackUrl.global.InvalidRequest.message", null));
        Long bhaavId = super.collectFromRequirementId(bhaavResponseDTO.bhaavBookId());
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavId).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null)));
        DeliveryDate deliveryDate = deliveryDateRepo.findByMillId(bhaavBook.getMillIds().get(0)).orElse(DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());

//        if (bhaavBook.getCreatedAt().withHour(18).withMinute(0).withSecond(0).withNano(0).isBefore(LocalDateTime.now())) {
//            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.CallbackUrl.global.InvalidRequest.message", null));
//        }

        if (!bhaavBook.isActive()) {
//            notificationServicePurchase.sendNonActiveMassage(bhaavResponseDTO.getBrokerId());
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.requestSauda.ActiveAnyMore.message", null));
        }
        BhaavResponse bhaavResponse;
//        BigDecimal priceBookBasePrice = bhaavBook.getPriceBook().getOrDefault(bhaavBook.getState(), bhaavBook.getPrice());

//        BigDecimal metricToneValue = Objects.requireNonNullElse(bhaavResponseDTO.quantity(), BigDecimal.ZERO).multiply(BigDecimal.valueOf(0.1));
        BigDecimal metricToneValue = Objects.requireNonNullElse(bhaavResponseDTO.quantity(), BigDecimal.ZERO);
        if (brokerRepo.existsByWhatsappNumberAndPurchaseSupplierTrue(bhaavResponseDTO.whatsappNumber())) {
            Broker broker = brokerRepo.findByWhatsappNumberAndPurchaseSupplierTrue(bhaavResponseDTO.whatsappNumber()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavBook.getId(), broker.getId()).orElse(
                    BhaavResponse.builder()
                            .bhaavBookId(bhaavBook.getId())
                            .brokerId(broker.getId())
                            .quantity(metricToneValue)
                            .inNegotiationProcess(false)
                            .negotiationCount(0)
                            .priceBookBasePrice(bhaavBook.getPriceBook().getOrDefault(Objects.requireNonNullElse(broker.getAssociatedState(), bhaavBook.getState()), bhaavBook.getPrice()))
                            .state(broker.getAssociatedState())
                            .saudaTermId(null)
                            .build());
        } else if (partyRepo.existsByWhatsappNumberAndPurchaseSupplierTrue(bhaavResponseDTO.whatsappNumber())) {
            Party party = partyRepo.findByWhatsappNumberAndPurchaseSupplierTrue(bhaavResponseDTO.whatsappNumber()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndPartyId(bhaavBook.getId(), party.getId()).orElse(
                    BhaavResponse.builder()
                            .bhaavBookId(bhaavBook.getId())
                            .partyId(party.getId())
                            .quantity(metricToneValue)
                            .inNegotiationProcess(false)
                            .priceBookBasePrice(bhaavBook.getPriceBook().getOrDefault(Objects.requireNonNullElse(party.getAssociatedState(), bhaavBook.getState()), bhaavBook.getPrice()))
                            .state(party.getAssociatedState())
                            .saudaTermId(null)
                            .build());
        } else {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }
//        bhaavResponse.setState(bhaavBook.getState());
        bhaavResponse.setBrokerRequestTruck(bhaavResponseDTO.trucks());
        bhaavResponse.setQuantity(metricToneValue);
        bhaavResponse.setBrokerStatus(bhaavResponseDTO.brokerStatus().equals(ResponseStatus.REJECT)
                ? ResponseStatus.REJECT
                : (
                bhaavResponseDTO.brokerRequestPrice().compareTo(bhaavBook.getPrice()) < 0 // if the broker price is lower than the book price
                        ? ResponseStatus.ACCEPT
                        : ResponseStatus.REQUEST
        ));
        bhaavResponse.setBrokerRequestPrice(bhaavResponseDTO.brokerRequestPrice());
        bhaavResponse.setLatestResponsePrice(bhaavResponseDTO.brokerRequestPrice());
        bhaavResponse.setApproveStatus(ResponseStatus.PENDING);
        if (!bhaavResponse.getSendMassageStatus().equals(MassageStatus.NONE))
            bhaavResponse.setSendMassageStatus(MassageStatus.REPLY);
        bhaavResponse.setExpectedDeliveryDate(LocalDateTime.now().plusDays(deliveryDate.getDeliveryDate()));

        if (bhaavResponse.getSaudaTermId() == null) {
            SaudaTerm saudaTerm;
            if (bhaavResponse.getId() == null)
                saudaTerm = saudaTermRepo.save(SaudaTerm.builder().build());
            else
                saudaTerm = saudaTermRepo.save(saudaTermRepo
                        .findFirstByBhaavResponseIdOrderByDeletedAscUpdatedAtDescIdDesc(bhaavResponse.getId())
                        .orElse(SaudaTerm.builder().build()));
            bhaavResponse.setSaudaTermId(saudaTerm.getId());
        }

        bhaavResponse.setNegotiationCount(bhaavResponse.getNegotiationCount() + 1);
        bhaavResponseRepo.save(bhaavResponse);
        BhaavBookDTO responseDTO = modelMapper.map(bhaavBook, BhaavBookDTO.class);
        responseDTO.setStateName(stateService.mapFromStateEntity(stateRepo.findById(bhaavBook.getState()).orElseGet(() -> State.builder().build())));

        String supplierName = Objects.nonNull(bhaavResponse.getBrokerId()) ? Objects.requireNonNullElse(
                brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build()).getName()
                , "") : Objects.requireNonNullElse(
                partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build()).getName()
                , "");

        try {
            if (bhaavResponse.isInNegotiationProcess()) {
                if (bhaavResponseDTO.brokerStatus().equals(ResponseStatus.ACCEPT)) {
                    firebaseService.sendNotification(
                            supplierName + " has responded.",
                            supplierName + " has responded sauda for " + bhaavResponse.getBrokerRequestTruck() + " trucks at " + BigDecimalFormat.format(bhaavResponse.getBrokerRequestPrice()) + "/quintal from " + responseDTO.getStateName().getStateName(),
                            "saudaRespond",
                            Roles.PURCHASE_EXECUTIVE,
                            Map.of(
                                    "arguments", objectMapper.writeValueAsString(Map.of(
                                            "data", bhaavResponse.getCreatedAt().toString(),
                                            "saudaBookDetails", mapToBhaavResponse(bhaavResponse)
                                    ))
                            )
                    );
                } else {
                    firebaseService.sendNotification(
                            supplierName + " has responded.",
                            supplierName + " has rejected sauda for " + bhaavResponse.getBrokerRequestTruck() + " trucks at " + BigDecimalFormat.format(bhaavResponse.getBrokerRequestPrice()) + "/quintal from " + responseDTO.getStateName().getStateName(),
                            "saudaRespond",
                            Roles.PURCHASE_EXECUTIVE,
                            Map.of(
                                    "arguments", objectMapper.writeValueAsString(Map.of(
                                            "data", bhaavResponse.getCreatedAt().toString(),
                                            "saudaBookDetails", mapToBhaavResponse(bhaavResponse)
                                    ))
                            )
                    );
                }
            } else {
                firebaseService.sendNotification(
                        supplierName + " has responded.",
                        "For " + BigDecimalFormat.format(responseDTO.getPrice()) + "/quintal from " + responseDTO.getStateName().getStateName(),
                        "saudaRespond",
                        Roles.PURCHASE_EXECUTIVE,
                        Map.of(
                                "arguments", objectMapper.writeValueAsString(Map.of(
                                        "date", bhaavResponse.getCreatedAt().toString(),
                                        "data", this.mapToBhaavEntity(bhaavBook)
                                ))
                        )
                );
            }
        } catch (Exception e) {
            log.error("Error while sending notification: ", e);
        }

        return responseDTO;
    }

    // Purchase executive collect all request information
    public List<BhaavResponseDTO> getAllRequest(Long bhaavBookId) {
        return bhaavResponseRepo.findAllByBhaavBookIdAndDeletedFalse(bhaavBookId).stream().map(s -> {
            BhaavResponseDTO dto = modelMapper.map(s, BhaavResponseDTO.class);

            dto.setBasePrice(bhaavBookRepo.collectBasePrice(s.getBhaavBookId()));
            dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(s.getBhaavBookId()));
            if (s.getBrokerId() != null) {
                dto.setBroker(brokerPartyAndSegmentationService.mapFromBrokerEntityForPurchase(brokerRepo.findById(s.getBrokerId()).orElse(Broker.builder().build())));
            } else if (s.getPartyId() != null) {
                dto.setParty(brokerPartyAndSegmentationService.mapFromPartyEntity(partyRepo.findById(s.getPartyId()).orElse(Party.builder().build())));
            }
            if (s.getState() != null) {
                dto.setStateName(stateService.mapFromStateEntity(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build())));
            }
            if (s.getSaudaTermId() != null) {
                dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(s.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
            }
            if (s.getApproveStatus().equals(ResponseStatus.COMMIT)) {
                dto.setSaudaId(saudaBookRepo.findByBhaavResponseId(s.getId()).orElse(SaudaBook.builder().build()).getSaudaId());
            }
            dto.setDeliveryDate(s.getExpectedDeliveryDate());
            return dto;
        }).toList();
    }

    // Get all sauda list by status
    public AllSaudaReport getAllSaudaReport(LocalDateTime dateTime) {
        dateTime = Objects.requireNonNullElse(dateTime, LocalDateTime.now());
        return new AllSaudaReport(
                getAllSaudaListByStatus(ResponseStatus.COMMIT, dateTime),
                getAllSaudaListByStatus(ResponseStatus.REQUEST, dateTime),
                getAllSaudaListByStatus(ResponseStatus.REJECT, dateTime),
                getAllSaudaListByStatus(ResponseStatus.PENDING, dateTime),
                getAllSaudaListByStatus(ResponseStatus.NEGOTIATE, dateTime)
        );
    }

    // Purchase executive actions
    @Transactional
    public BhaavResponseDTO purchaseExecutiveProcess(BhaavResponseDTO bhaavResponseDTO) throws AppException, InvalidArgumentException, EntityNotFoundException, JsonProcessingException {
        BhaavResponse bhaavResponse = bhaavResponseRepo.findById(bhaavResponseDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null)));
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavResponse.getBhaavBookId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavBook.EntityNotFoundException.message", null)));
        DeliveryDate deliveryDate = deliveryDateRepo.findByMillId(bhaavBook.getMillIds().get(0)).orElse(DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());
        List<Long> millIds = findCommonMills(bhaavBook.getMillIds(), userAuthProvider.getUserDetails().getMills());
        if (millIds.isEmpty()) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.purchaseExecutiveProcess.InvalidArgumentException.message", null));
        }
        bhaavResponse.setMillId(millIds.get(0)); // Set the first common mill ID
        bhaavResponse.setApproveStatus(
                bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REJECT.name()) ? ResponseStatus.REJECT :
                        bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name()) ? ResponseStatus.COMMIT :
                                bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REQUEST.name()) ? ResponseStatus.REQUEST :
                                        bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.NEGOTIATE.name()) ? ResponseStatus.NEGOTIATE : ResponseStatus.PENDING);

        bhaavResponse.setResponseTimeStamps(LocalDateTime.now());
//        bhaavResponse.setResponseBy(userAuthProvider.getUser().getId());
        // Use deliveryDate from the request when it is today or a future date; otherwise auto-calculate.
        LocalDateTime requestedDelivery = bhaavResponseDTO.getDeliveryDate();
        LocalDateTime autoCalculatedDelivery = LocalDate.now().plusDays(deliveryDate.getDeliveryDate()).atStartOfDay();
        bhaavResponse.setExpectedDeliveryDate(
                (requestedDelivery != null && !requestedDelivery.toLocalDate().isBefore(LocalDate.now()))
                        ? requestedDelivery
                        : autoCalculatedDelivery
        );

        if (bhaavResponseDTO.isNegotiationCommit()) {
            PartialUpdateUtil.updateIfNotNull(bhaavResponseDTO.getPartyId(), bhaavResponse::setPartyId);
            PartialUpdateUtil.updateIfNotNull(bhaavResponseDTO.getBrokerId(), bhaavResponse::setBrokerId);
            bhaavResponse.setBrokerRequestPrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
            bhaavResponse.setBrokerRequestTruck(bhaavResponseDTO.getOfficerNegotiatedTruck());
            bhaavResponse.setOfficerNegotiatedTruck(bhaavResponseDTO.getOfficerNegotiatedTruck());
            if (bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name())) {
                bhaavResponseDTO.getSaudaTerm().setId(bhaavResponse.getSaudaTermId());
                SaudaTerm saudaTerm = updateSaudaTerm(bhaavResponseDTO.getSaudaTerm(), bhaavResponse.getId());
                if (!Objects.equals(saudaTerm.getId(), bhaavResponse.getSaudaTermId()))
                    bhaavResponse.setSaudaTermId(saudaTerm.getId());
            }
        }

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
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
            bhaavResponse = bhaavResponseRepo.save(bhaavResponse);
        }

        BhaavResponseDTO dto = modelMapper.map(bhaavResponse, BhaavResponseDTO.class);
        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        String supplierName = "";
        if (bhaavResponse.getBrokerId() != null) {
            dto.setBroker(brokerPartyAndSegmentationService.mapFromBrokerEntityForPurchase(brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build())));
            supplierName = brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build()).getName();
        } else if (bhaavResponse.getPartyId() != null) {
            dto.setParty(brokerPartyAndSegmentationService.mapFromPartyEntity(partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build())));
            supplierName = partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build()).getName();
        }
        dto.setStateName(stateService.mapFromStateEntity(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> State.builder().build())));
        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(bhaavResponse.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
        dto.setDeliveryDate(bhaavResponse.getExpectedDeliveryDate());

        Map<String, Object> requestBody;
        if (bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REJECT.name())) {
            requestBody = Map.of(
                    "title", bhaavResponse.getCreatedAt().toString(),
                    "data", this.getAllSaudaListByStatus(ResponseStatus.REJECT, LocalDateTime.now()).toString(),
                    "from", ResponseStatus.REJECT.toString()
            );
            firebaseService.sendNotification(
                    "Sauda Rejected",
                    userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName() + " has rejected a sauda with " + supplierName + " for " + bhaavResponse.getBrokerRequestTruck() + " trucks at " + BigDecimalFormat.format(bhaavResponse.getLatestResponsePrice()) + "/quintal from " + Objects.requireNonNullElse(dto.getStateName().getStateName(), ""),
                    "committedSaudaList",
                    Roles.PURCHASE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(requestBody)
                    )
            );
        } else if (bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name())) {
            requestBody = Map.of(
                    "title", bhaavResponse.getCreatedAt().toString(),
                    "data", this.getAllSaudaListByStatus(ResponseStatus.COMMIT, LocalDateTime.now()).toString(),
                    "from", ResponseStatus.COMMIT.toString()
            );
            firebaseService.sendNotification(
                    "New Sauda Committed",
                    userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName() + " has committed a sauda with " + supplierName + " for " + bhaavResponse.getBrokerRequestTruck() + " trucks at " + BigDecimalFormat.format(bhaavResponse.getLatestResponsePrice()) + "/quintal from " + Objects.requireNonNullElse(dto.getStateName().getStateName(), ""),
                    "committedSaudaList",
                    Roles.PURCHASE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(requestBody)
                    )
            );
        } else if (bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.NEGOTIATE.name())) {
            requestBody = Map.of(
                    "title", bhaavResponse.getCreatedAt().toString(),
                    "data", this.getAllSaudaListByStatus(ResponseStatus.COMMIT, LocalDateTime.now()).toString(),
                    "from", ResponseStatus.COMMIT.toString()
            );
            firebaseService.sendNotification(
                    "Sauda Approval Required",
                    userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName() + " has requested approval of sauda with " + supplierName + " for " + bhaavResponse.getBrokerRequestTruck() + " trucks at " + BigDecimalFormat.format(bhaavResponse.getLatestResponsePrice()) + "/quintal from " + Objects.requireNonNullElse(dto.getStateName().getStateName(), ""),
                    "committedSaudaList",
                    Roles.PURCHASE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(requestBody)
                    )
            );
        } else if (
                bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REQUEST.name()) ||
                        bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.PENDING.name())
        ) {
            requestBody = Map.of(
                    "title", bhaavResponse.getCreatedAt().toString(),
                    "data", this.getAllSaudaListByStatus(ResponseStatus.REQUEST, LocalDateTime.now()).toString(),
                    "from", ResponseStatus.REQUEST.toString()
            );
            firebaseService.sendNotification(
                    "Sauda Request",
                    userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName() + " has requested a sauda with " + supplierName + " for " + bhaavResponse.getBrokerRequestTruck() + " trucks at " + BigDecimalFormat.format(bhaavResponse.getLatestResponsePrice()) + " from " + Objects.requireNonNullElse(dto.getStateName().getStateName(), ""),
                    "committedSaudaList",
                    Roles.PURCHASE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(requestBody)
                    )
            );
        }

        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationServicePurchase.sendApproveMassageSend(new PurchaseSuppliersId(
                    bhaavResponse.getBrokerId(),
                    bhaavResponse.getPartyId()
            ), bhaavResponse, bhaavResponse.getBrokerRequestTruck(), Objects.requireNonNullElse(bhaavResponse.getBrokerRequestPrice(), BigDecimal.ZERO), Objects.requireNonNullElse(bhaavResponse.getExpectedDeliveryDate(), LocalDateTime.now())); // Send success massage
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
            notificationServicePurchase.negotiationMassageSend(new PurchaseSuppliersId(
                    bhaavResponse.getBrokerId(),
                    bhaavResponse.getPartyId()
            ), bhaavResponse);
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.REJECT)) {
            notificationServicePurchase.sendRejectMassageSend(new PurchaseSuppliersId(
                    bhaavResponse.getBrokerId(),
                    bhaavResponse.getPartyId()
            ), bhaavResponse); // Send reject massage
        }

        return dto;
    }

    // Purchase Head sauda climes information
    public List<BhaavResponseDTO> getAllForwardRequest(LocalDateTime dateTime) throws AppException, InvalidArgumentException {
        Set<Long> allowBhaavIds = userAuthProvider.getUserDetails().getMills()
                .stream()
                .flatMap(userMill -> bhaavBookRepo.findAllByMillId(userMill).stream())
                .map(BhaavBook::getId)
                .collect(Collectors.toSet());

        LocalDate dateOnly = dateTime.toLocalDate();

        return Stream.concat(
                        bhaavResponseRepo.findAllByApproveStatusAndCreatedAtBetweenAndDeletedFalse(ResponseStatus.REQUEST, dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream(),
                        bhaavResponseRepo.findAllByInNegotiationProcessTrueAndCreatedAtBetween(dateOnly.atStartOfDay(), dateOnly.plusDays(1).atStartOfDay()).stream()
                ).distinct().filter(bhaavResponse -> allowBhaavIds.contains(bhaavResponse.getBhaavBookId()))
                .map(s -> {
                    BhaavResponseDTO dto = modelMapper.map(s, BhaavResponseDTO.class);
                    dto.setBasePrice(bhaavBookRepo.collectBasePrice(s.getBhaavBookId()));
                    dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(s.getBhaavBookId()));
                    if (s.getBrokerId() != null) {
                        dto.setBroker(brokerPartyAndSegmentationService.mapFromBrokerEntityForPurchase(brokerRepo.findById(s.getBrokerId()).orElse(Broker.builder().build())));
                    } else if (s.getPartyId() != null) {
                        dto.setParty(brokerPartyAndSegmentationService.mapFromPartyEntity(partyRepo.findById(s.getPartyId()).orElse(Party.builder().build())));
                    }
                    if (s.getState() != null) {
                        dto.setStateName(stateService.mapFromStateEntity(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build())));
                    }
                    dto.setMill(millRepo.findAllById(bhaavBookRepo.findById(s.getBhaavBookId()).orElse(BhaavBook.builder().build()).getMillIds()).stream().map(millService::mapFromMillEntity).toList());
                    if (s.getSaudaTermId() != null) {
                        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(s.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
                    }
                    dto.setDeliveryDate(s.getExpectedDeliveryDate());
                    return dto;
                })
                .toList();
    }

    // Purchase Head Actions
    @Transactional
    public BhaavResponseDTO processForwardRequest(BhaavResponseDTO bhaavResponseDTO) throws EntityNotFoundException, AppException, JsonProcessingException {
        BhaavResponse bhaavResponse = bhaavResponseRepo.findById(bhaavResponseDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null)));

        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavResponse.getBhaavBookId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null)));
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(bhaavBook.getMillIds(), List.of()));
        DeliveryDate deliveryDate = deliveryDateRepo.findAnyByMillIds(millsJson).orElse(DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());

        bhaavResponse.setApproveStatus(
                bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.REJECT.name()) ? ResponseStatus.REJECT :
                        bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.COMMIT.name()) ? ResponseStatus.COMMIT :
                                bhaavResponseDTO.getApproveStatus().equalsIgnoreCase(ResponseStatus.NEGOTIATE.name()) ? ResponseStatus.NEGOTIATE : ResponseStatus.REQUEST);

        bhaavResponse.setResponseTimeStamps(LocalDateTime.now());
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

        BhaavBookDTO bhaavBookDTO = this.mapToBhaavEntity(bhaavBook);

        BhaavResponseDTO dto = modelMapper.map(bhaavResponse, BhaavResponseDTO.class);
        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        if (bhaavResponse.getBrokerId() != null) {
            dto.setBroker(brokerPartyAndSegmentationService.mapFromBrokerEntityForPurchase(brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build())));
        } else if (bhaavResponse.getPartyId() != null) {
            dto.setParty(brokerPartyAndSegmentationService.mapFromPartyEntity(partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build())));
        }
        dto.setStateName(stateService.mapFromStateEntity(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> State.builder().build())));
        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(bhaavResponse.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));

        String supplierName = Objects.nonNull(dto.getBroker()) ? Objects.requireNonNullElse(dto.getBroker().getName(), "") : Objects.requireNonNullElse(dto.getParty().getName(), "");
        if (bhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationServicePurchase.sendApproveMassageSend(new PurchaseSuppliersId(
                    bhaavResponse.getBrokerId(),
                    bhaavResponse.getPartyId()
            ), bhaavResponse, bhaavResponse.getBrokerRequestTruck(), Objects.requireNonNullElse(bhaavResponse.getBrokerRequestPrice(), BigDecimal.ZERO), Objects.requireNonNullElse(bhaavResponse.getExpectedDeliveryDate(), LocalDateTime.now())); // Send success massage
            firebaseService.sendNotification(
                    "Sauda Approved",
                    supplierName + "'s sauda for " + bhaavResponse.getBrokerRequestTruck() + " trucks at " + BigDecimalFormat.format(bhaavResponse.getLatestResponsePrice()) + "/quintal from " + Objects.requireNonNullElse(dto.getStateName().getStateName(), "") + " has been committed.",
                    "saudaRespond",
                    Roles.PURCHASE_EXECUTIVE,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(Map.of(
                                    "date", bhaavBook.getCreatedAt().toString(),
                                    "data", bhaavBookDTO
                            ))
                    )
            );
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.NEGOTIATE)) {
            notificationServicePurchase.negotiationMassageSend(new PurchaseSuppliersId(
                    bhaavResponse.getBrokerId(),
                    bhaavResponse.getPartyId()
            ), bhaavResponse); // Send negotiation massage
            firebaseService.sendNotification(
                    "Sauda Negotiation Sent",
                    supplierName + "'s sauda for " + bhaavResponse.getBrokerRequestTruck() + " trucks at " + BigDecimalFormat.format(bhaavResponse.getLatestResponsePrice()) + "/quintal from " + Objects.requireNonNullElse(dto.getStateName().getStateName(), "") + " has been committed.",
                    "saudaRespond",
                    Roles.PURCHASE_EXECUTIVE,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(Map.of(
                                    "date", bhaavBook.getCreatedAt().toString(),
                                    "data", bhaavBookDTO
                            ))
                    )
            );
        } else if (bhaavResponse.getApproveStatus().equals(ResponseStatus.REJECT)) {
            notificationServicePurchase.sendRejectMassageSend(new PurchaseSuppliersId(
                    bhaavResponse.getBrokerId(),
                    bhaavResponse.getPartyId()
            ), bhaavResponse); // Send reject massage
            firebaseService.sendNotification(
                    "Sauda Rejected",
                    supplierName + "'s sauda for " + bhaavResponse.getBrokerRequestTruck() + " trucks at " + BigDecimalFormat.format(bhaavResponse.getLatestResponsePrice()) + "/quintal from " + Objects.requireNonNullElse(dto.getStateName().getStateName(), "") + " has been committed.",
                    "saudaRespond",
                    Roles.PURCHASE_EXECUTIVE,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(Map.of(
                                    "date", bhaavBook.getCreatedAt().toString(),
                                    "data", bhaavBookDTO
                            ))
                    )
            );
        }
        return dto;
    }

    // Get all commited sauda reports
    // Issue & Optimization :
    //  1. Need to add Pagination
    //  2. Also avoid n+1 query problem which is occurring due to fetching related entities in mapToSaudaBookEntity method
    public List<DeliveryTrackingDTO> getAllSauda(LocalDateTime fromDate, LocalDateTime toDate, List<Long> millIds) {
        Set<Long> allowBhaavIds;
        if (userAuthProvider.getUserDetails().getRoles().contains(Roles.ADMIN.name())) {
            allowBhaavIds = millRepo.findAllByDeletedFalse().stream().flatMap(millId -> bhaavBookRepo.findAllByMillId(millId.getId()).stream().map(BhaavBook::getId)).collect(Collectors.toSet());
        } else if (Objects.isNull(millIds)) {
            allowBhaavIds = userAuthProvider.getUserDetails().getMills()
                    .stream()
                    .flatMap(userMill -> bhaavBookRepo.findAllByMillId(userMill).stream())
                    .map(BhaavBook::getId)
                    .collect(Collectors.toSet());
        } else {
            allowBhaavIds = millIds.stream().flatMap(millId -> bhaavBookRepo.findAllByMillId(millId).stream().map(BhaavBook::getId)).collect(Collectors.toSet());
        }

        LocalDateTime effectiveFrom = Objects.requireNonNullElse(fromDate, Objects.requireNonNullElse(toDate, LocalDateTime.now()));
        LocalDateTime effectiveTo = Objects.requireNonNullElse(toDate, effectiveFrom);

        fromDate = effectiveFrom.toLocalDate().atStartOfDay();
        toDate = effectiveTo.toLocalDate().atTime(23, 59, 59);
        DeliveryDate deliveryDate = DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build();

        return saudaBookRepo.findAllByCreatedAtBetweenAndStatusNotAndDeletedFalseOrderByCreatedAtDescIdDesc(fromDate, toDate, SaudaStatus.CLOSED).stream().filter(
                saudaBook -> allowBhaavIds.contains(saudaBook.getBhaavId())
        ).map(s -> {
            try {
                return DeliveryTrackingDTO.builder()
                        .saudaBookDTO(this.mapToSaudaBookEntity(s))
                        .trafficColor(this.getTrafficColor(s, deliveryDate))
                        .build();
            } catch (JsonProcessingException e) {
                log.error("Error occur while processing sauda book", e);
                return DeliveryTrackingDTO.builder().saudaBookDTO(this.mapToSaudaBookEntity(s)).trafficColor(TrafficColor.GREEN).build();
            }
        }).toList();
    }

    public List<PurchaseExecutiveTransactionViewDTO> getPurchaseExecutiveTransactions(LocalDateTime fromDate, LocalDateTime toDate) {
        List<SaudaBookDTO> transactions = getAllSauda(fromDate, toDate, null).stream()
                .map(DeliveryTrackingDTO::getSaudaBookDTO)
                .filter(Objects::nonNull)
                .toList();

        List<Long> saudaBookIds = transactions.stream()
                .map(SaudaBookDTO::getId)
                .filter(Objects::nonNull)
                .toList();

        Map<Long, BigDecimal> deliveredTonnageBySauda = saudaBookIds.isEmpty()
                ? Map.of()
                : inboundDetailsRepo.sumDeliveredWeightBySaudaIds(saudaBookIds).stream()
                .collect(Collectors.toMap(
                        InboundDetailsRepo.SaudaDeliveredWeightInfo::getSaudaId,
                        item -> Objects.requireNonNullElse(item.getDeliveredWeight(), BigDecimal.ZERO)
                ));

        return transactions.stream().map(saudaBook -> {
            int deliveredTruck = Math.max(saudaBook.getTruckDelivered(), 0);
            int remainingTruck = Math.max(saudaBook.getTruck() - deliveredTruck, 0);

            BigDecimal totalTonnage = Objects.requireNonNullElse(saudaBook.getQuantity(), BigDecimal.ZERO);
            BigDecimal deliveredTonnage = deliveredTonnageBySauda.getOrDefault(saudaBook.getId(), BigDecimal.ZERO);
            BigDecimal remainingTonnage = totalTonnage.subtract(deliveredTonnage);
            if (remainingTonnage.compareTo(BigDecimal.ZERO) < 0) {
                remainingTonnage = BigDecimal.ZERO;
            }

            return PurchaseExecutiveTransactionViewDTO.builder()
                    .saudaBookId(saudaBook.getId())
                    .dealName(Objects.requireNonNullElse(saudaBook.getSaudaId(), "--"))
                    .saudaId(saudaBook.getSaudaId())
                    .totalTruck(saudaBook.getTruck())
                    .deliveredTruck(deliveredTruck)
                    .remainingTruckBalance(remainingTruck)
                    .totalQuantityTonnage(totalTonnage)
                    .deliveredQuantityTonnage(deliveredTonnage)
                    .remainingQuantityTonnage(remainingTonnage)
                    .transactionDetails(saudaBook)
                    .build();
        }).toList();
    }

    @Transactional
    public SaudaBookDTO editDeal(SaudaBookDTO requestDTO) throws EntityNotFoundException, InvalidArgumentException {
        // Accept both saudaBookId (dedicated field) and id (BaseDTO) from client
        Long resolvedId = Objects.nonNull(requestDTO.getSaudaBookId()) ? requestDTO.getSaudaBookId() : requestDTO.getId();
        if (Objects.isNull(resolvedId)) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }

        SaudaBook saudaBook = saudaBookRepo.findByBhaavResponseId(resolvedId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.invalid.sauda.InvalidArgumentException.message", null)));

        if (SaudaStatus.CLOSED.equals(saudaBook.getStatus())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.invalid.sauda.InvalidArgumentException.message", null));
        }

        if (Objects.nonNull(requestDTO.getDealPrice()) && requestDTO.getDealPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }
        if (Objects.nonNull(requestDTO.getTruckCount()) && requestDTO.getTruckCount() <= 0) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }
        if (Objects.nonNull(requestDTO.getQuantity()) && requestDTO.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }
        if (Objects.nonNull(requestDTO.getNegotiatedPrice()) && requestDTO.getNegotiatedPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }
        if (Objects.nonNull(requestDTO.getNegotiatedTruckCount()) && requestDTO.getNegotiatedTruckCount() <= 0) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }

        if (Objects.nonNull(requestDTO.getTruckCount()) && requestDTO.getTruckCount() < saudaBook.getTruckDelivered()) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }

        BigDecimal deliveredWeight = inboundDetailsRepo.sumDeliveredWeightBySaudaIds(List.of(saudaBook.getId())).stream()
                .findFirst()
                .map(InboundDetailsRepo.SaudaDeliveredWeightInfo::getDeliveredWeight)
                .orElse(BigDecimal.ZERO);
        if (Objects.nonNull(requestDTO.getQuantity()) && requestDTO.getQuantity().compareTo(deliveredWeight) < 0) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }

        // ── Record price change history BEFORE applying the update ──────────
        if (Objects.nonNull(requestDTO.getDealPrice())
                && requestDTO.getDealPrice().compareTo(BigDecimal.ZERO) > 0
                && !requestDTO.getDealPrice().equals(saudaBook.getPrice())) {
            try {
                Long changedById = null;
                try {
                    changedById = userAuthProvider.getUser().getId();
                } catch (Exception ignored) {
                    // user resolution is best-effort; history is still recorded with null changedBy
                }
                SaudaPriceHistory priceHistory = SaudaPriceHistory.builder()
                        .saudaBookId(saudaBook.getId())
                        .saudaId(saudaBook.getSaudaId())
                        .oldPrice(Objects.requireNonNullElse(saudaBook.getPrice(), BigDecimal.ZERO))
                        .newPrice(requestDTO.getDealPrice())
                        .changedBy(changedById)
                        .changedAt(LocalDateTime.now())
                        .remarks(requestDTO.getRemarks())
                        .build();
                saudaPriceHistoryRepo.save(priceHistory);
            } catch (Exception e) {
                log.error("Failed to record price change history for sauda {}: {}", saudaBook.getSaudaId(), e.getMessage());
            }
        }

        PartialUpdateUtil.updateIfNotNull(requestDTO.getDealPrice(), saudaBook::setPrice);
        PartialUpdateUtil.updateIfNotNull(requestDTO.getTruckCount(), saudaBook::setTruck);
        PartialUpdateUtil.updateIfNotNull(requestDTO.getQuantity(), saudaBook::setQuantity);
        PartialUpdateUtil.updateIfNotNull(requestDTO.getExpectedDeliveryDate(), saudaBook::setExpectedDeliveryDate);

        if (Objects.nonNull(saudaBook.getTruck()) && saudaBook.getTruckDelivered() >= saudaBook.getTruck()) {
            saudaBook.setStatus(SaudaStatus.CLOSED);
        }

        // Mark as edited so the bhaav-book UI can render the "Edited" badge
        saudaBook.setEdited(true);

        saudaBook = saudaBookRepo.save(saudaBook);

        if (Objects.nonNull(saudaBook.getBhaavResponseId())) {
            BhaavResponse bhaavResponse = bhaavResponseRepo.findById(saudaBook.getBhaavResponseId())
                    .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null)));

            PartialUpdateUtil.updateIfNotNull(requestDTO.getDealPrice(), bhaavResponse::setBrokerRequestPrice);
            PartialUpdateUtil.updateIfNotNull(requestDTO.getTruckCount(), bhaavResponse::setBrokerRequestTruck);
            PartialUpdateUtil.updateIfNotNull(requestDTO.getQuantity(), bhaavResponse::setQuantity);
            PartialUpdateUtil.updateIfNotNull(requestDTO.getExpectedDeliveryDate(), bhaavResponse::setExpectedDeliveryDate);

            PartialUpdateUtil.updateIfNotNull(requestDTO.getNegotiatedPrice(), bhaavResponse::setOfficerNegotiatedPrice);
            PartialUpdateUtil.updateIfNotNull(requestDTO.getNegotiatedTruckCount(), bhaavResponse::setOfficerNegotiatedTruck);

            if (Objects.nonNull(requestDTO.getNegotiatedPrice())) {
                bhaavResponse.setLatestResponsePrice(requestDTO.getNegotiatedPrice());
            } else {
                PartialUpdateUtil.updateIfNotNull(requestDTO.getDealPrice(), bhaavResponse::setLatestResponsePrice);
            }

            if (Objects.nonNull(requestDTO.getSaudaTerm())) {
                requestDTO.getSaudaTerm().setId(bhaavResponse.getSaudaTermId());
                SaudaTerm updatedTerm = updateSaudaTerm(requestDTO.getSaudaTerm(), bhaavResponse.getId());
                if (!Objects.equals(updatedTerm.getId(), bhaavResponse.getSaudaTermId())) {
                    bhaavResponse.setSaudaTermId(updatedTerm.getId());
                }
            }
            bhaavResponseRepo.save(bhaavResponse);
        }

        // Notify all Purchase Heads about the edit (fire-and-forget, never rolls back the tx)
        try {
            final SaudaBook savedSauda = saudaBook;
            String stateName = stateRepo.findById(Objects.requireNonNullElse(savedSauda.getState(), 0L))
                    .map(State::getStateName).orElse("--");
            String millName = "--";
            if (savedSauda.getBhaavId() != null) {
                millName = bhaavBookRepo.findById(savedSauda.getBhaavId())
                        .map(bhaav -> millRepo.findAllById(
                                        Objects.requireNonNullElse(bhaav.getMillIds(), List.of()))
                                .stream()
                                .map(m -> m.getMillName())
                                .filter(n -> n != null && !n.isEmpty())
                                .collect(Collectors.joining(", ")))
                        .filter(n -> !n.isEmpty())
                        .orElse("--");
            }
            User editor = userAuthProvider.getUser();
            String editorName = (editor != null && StringUtils.hasLength(editor.getFirstName()))
                    ? (editor.getFirstName() + " " + Objects.requireNonNullElse(editor.getLastName(), "")).trim()
                    : "System";
            final String finalStateName = stateName;
            final String finalMillName  = millName;
            final String finalEditorName = editorName;
            userRepo.findAllByActiveRoleAndDeletedFalse(Roles.PURCHASE_HEAD).forEach(head -> {
                if (StringUtils.hasLength(head.getEmail())) {
                    String headName = (Objects.requireNonNullElse(head.getFirstName(), "") + " "
                            + Objects.requireNonNullElse(head.getLastName(), "")).trim();
                    mailNotifier.sendPurchaseSaudaEditedEmail(
                            head.getEmail(),
                            headName,
                            savedSauda.getSaudaId(),
                            savedSauda.getTruck(),
                            Objects.requireNonNullElse(savedSauda.getPrice(), BigDecimal.ZERO),
                            finalStateName,
                            finalMillName,
                            savedSauda.getExpectedDeliveryDate(),
                            finalEditorName
                    );
                }
            });
        } catch (Exception e) {
            log.error("Failed to send purchase sauda edit notification emails for sauda {}: {}",
                    saudaBook.getSaudaId(), e.getMessage());
        }

        return mapToSaudaBookEntity(saudaBook);
    }

    public List<DeliveryTrackingDTO> getAllSaudaByPartyOrBroker(BhaavResponseDTO bhaavResponseDTO) throws AppException, InvalidArgumentException {
        Set<Long> allowBhaavIds = userAuthProvider.getUserDetails().getMills()
                .stream()
                .flatMap(userMill -> bhaavBookRepo.findAllByMillId(userMill).stream())
                .map(BhaavBook::getId)
                .collect(Collectors.toSet());

        DeliveryDate deliveryDate = DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build();

        if (bhaavResponseDTO.getBrokerId() != null) {
            return saudaBookRepo.findAllByBrokerIdAndStatusNotAndDeletedFalse(bhaavResponseDTO.getBrokerId(), SaudaStatus.CLOSED).stream().filter(
                    saudaBook -> allowBhaavIds.contains(saudaBook.getBhaavId()) && saudaBook.getTruck() != saudaBook.getTruckDelivered()
            ).map(s -> {
                try {
                    return DeliveryTrackingDTO.builder()
                            .saudaBookDTO(this.mapToSaudaBookEntity(s))
                            .trafficColor(this.getTrafficColor(s, deliveryDate))
                            .build();
                } catch (JsonProcessingException e) {
                    log.error("Error occur while processing sauda book", e);
                    return DeliveryTrackingDTO.builder().saudaBookDTO(this.mapToSaudaBookEntity(s)).trafficColor(TrafficColor.GREEN).build();
                }
            }).toList();
        } else if (bhaavResponseDTO.getPartyId() != null) {
            return saudaBookRepo.findAllByPartyIdAndStatusNotAndDeletedFalse(bhaavResponseDTO.getPartyId(), SaudaStatus.CLOSED).stream().filter(
                    saudaBook -> allowBhaavIds.contains(saudaBook.getBhaavId()) && saudaBook.getTruck() != saudaBook.getTruckDelivered()
            ).map(s -> {
                try {
                    return DeliveryTrackingDTO.builder()
                            .saudaBookDTO(this.mapToSaudaBookEntity(s))
                            .trafficColor(this.getTrafficColor(s, deliveryDate))
                            .build();
                } catch (JsonProcessingException e) {
                    log.error("Error occur while processing sauda book", e);
                    return DeliveryTrackingDTO.builder().saudaBookDTO(this.mapToSaudaBookEntity(s)).trafficColor(TrafficColor.GREEN).build();
                }
            }).toList();
        } else {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.not.valid.request.message", null));
        }

    }

    // Generate sauda request & commit via phone
    public BhaavResponseDTO requestWithCommit(BhaavResponseDTO bhaavResponseDTO) throws EntityNotFoundException, InvalidArgumentException, AppException {
        Long millId = userAuthProvider.getUserDetails().getMills().get(0);
        DeliveryDate deliveryDate = deliveryDateRepo.findByMillId(millId).orElse(DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavResponseDTO.getBhaavBookId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null)));
        if (!bhaavBook.isActive()) {
//            notificationServicePurchase.sendNonActiveMassage(bhaavResponseDTO.getBrokerId());
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.requestSauda.ActiveAnyMore.message", null));
        }
        BigDecimal priceBookBasePrice = bhaavBook.getPriceBook().getOrDefault(bhaavResponseDTO.getState(), bhaavBook.getPrice());
        BhaavResponse bhaavResponse;
        if (bhaavResponseDTO.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(bhaavResponseDTO.getBrokerId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavBook.getId(), broker.getId()).orElse(
                    BhaavResponse.builder()
                            .bhaavBookId(bhaavBook.getId())
                            .brokerId(broker.getId())
                            .priceBookBasePrice(priceBookBasePrice)
                            .build());
        } else if (bhaavResponseDTO.getPartyId() != null) {
            Party party = partyRepo.findById(bhaavResponseDTO.getPartyId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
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

        // First, Create a Default Sauda Term and add it in bhaavResponse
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
//        bhaavResponse.setResponseBy(userAuthProvider.getUser().getId());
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
            BrokerDTO brokerDTO = super.mapFromBrokerEntityForPurchase(broker);
            dto.setBroker(brokerDTO);
        } else if (finalBhaavResponse.getPartyId() != null) {
            Party party = partyRepo.findById(finalBhaavResponse.getPartyId()).orElse(Party.builder().build());
            PartyDto partyDto = super.mapFromPartyEntity(party);

            dto.setParty(partyDto);
        }
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(finalBhaavResponse.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        dto.setStateName(stateDTO);
        if (finalBhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            notificationServicePurchase.sendApproveMassageSend(new PurchaseSuppliersId(
                    finalBhaavResponse.getBrokerId(),
                    finalBhaavResponse.getPartyId()
            ), finalBhaavResponse, finalBhaavResponse.getBrokerRequestTruck(), Objects.requireNonNullElse(finalBhaavResponse.getBrokerRequestPrice(), BigDecimal.ZERO), Objects.requireNonNullElse(finalBhaavResponse.getExpectedDeliveryDate(), LocalDateTime.now())); // Send success massage
        }
        return dto;
    }

    // Collect Sauda Target Truck Status
    public Map<String, Object> collectTargetTruckStatus(Long bhaavBookId) throws EntityNotFoundException {
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavBookId).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null)));

        AtomicLong archivedTruck = new AtomicLong();

        saudaBookRepo.findAllByBhaavIdAndDeletedFalse(bhaavBookId).forEach(saudaBook -> archivedTruck.addAndGet(saudaBook.getTruck()));
        return Map.of(
                "targetTruck", bhaavBook.getTrucks(),
                "archivedTruck", archivedTruck.get()
        );
    }

    // Collect sending SMS to unreceived user
    public Map<String, Object> sendSMSToUnReceivedUser(BhaavBookDTO bhaavBookDTO) throws EntityNotFoundException {
        log.info("Broker ids : {}, Party ids : {}", bhaavBookDTO.getBrokerIds(), bhaavBookDTO.getPartyIds());
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavBookDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null)));
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavBook.getId()).orElse(SMSRecord.builder().brokerIds(new ArrayList<>()).partiesIds(new ArrayList<>()).build());
        if (smsRecord.getId() == null) {
            smsRecord.setBhaavId(bhaavBook.getId());
            smsRecordRepo.save(smsRecord);
        }
        List<Long> brokerIds;
        if (smsRecord.getBrokerIds() == null || smsRecord.getBrokerIds().isEmpty())
            brokerIds = bhaavBookDTO.getBrokerIds();
        else
            brokerIds = bhaavBookDTO.getBrokerIds().stream().filter(
                    e -> !smsRecord.getBrokerIds().contains(e)
            ).collect(Collectors.toList());


        List<Long> partyIds;
        if (smsRecord.getPartiesIds() == null || smsRecord.getPartiesIds().isEmpty())
            partyIds = bhaavBookDTO.getPartyIds();
        else
            partyIds = bhaavBookDTO.getPartyIds().stream()
                    .filter(e -> smsRecord.getPartiesIds().contains(e))
                    .toList();


        bhaavBookDTO.setBrokerIds(brokerIds);
        bhaavBookDTO.setPartyIds(partyIds);
        bhaavBookDTO.setRequestType(NotificationRequestType.INDIVIDUAL.name());
        bhaavBookDTO = mapToBhaavEntity(bhaavBook);
        notificationServicePurchase.sendNetworkMessage(bhaavBookDTO, bhaavBook, false, new PurchaseSupplier(
                brokerIds,
                partyIds,
                new ArrayList<>()
        ));

        return Map.of();
    }

    // Collect count of send SMS
    public Map<String, Object> collectGetSMSCount(Long bhaavBookId) {
        SMSRecord smsRecord = smsRecordRepo.findByBhaavId(bhaavBookId).orElse(SMSRecord.builder().brokerIds(new ArrayList<>()).partiesIds(new ArrayList<>()).build());
        return Map.of(
                "smsCount", (Objects.requireNonNullElse(smsRecord.getBrokerIds(), new ArrayList<>()).size() + Objects.requireNonNullElse(smsRecord.getPartiesIds(), new ArrayList<>()).size())
        );
    }

    // Cancel Sauda
    @Transactional
    public BhaavResponseDTO cancelSauda(Long bhaavResponseId) throws InvalidArgumentException, EntityNotFoundException {
        BhaavResponse bhaavResponse = bhaavResponseRepo.findById(bhaavResponseId).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null)));
        SaudaBook saudaBook = saudaBookRepo.findByBhaavResponseId(bhaavResponseId).orElseThrow(() -> new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.invalid.sauda.InvalidArgumentException.message", null)));
        saudaBook.setDeleted(true);
        saudaBookRepo.save(saudaBook);

//        bhaavResponse.setApproveStatus(ResponseStatus.PENDING);
        bhaavResponse.setApproveStatus(ResponseStatus.REJECT);
        bhaavResponse = bhaavResponseRepo.save(bhaavResponse);
        BhaavResponseDTO dto = modelMapper.map(bhaavResponse, BhaavResponseDTO.class);

        dto.setBasePrice(bhaavBookRepo.collectBasePrice(bhaavResponse.getBhaavBookId()));
        dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(bhaavResponse.getBhaavBookId()));
        if (bhaavResponse.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(bhaavResponse.getBrokerId()).orElse(Broker.builder().build());
            BrokerDTO brokerDTO = this.mapFromBrokerEntityForPurchase(broker);

            dto.setBroker(brokerDTO);
        } else if (bhaavResponse.getPartyId() != null) {
            Party party = partyRepo.findById(bhaavResponse.getPartyId()).orElse(Party.builder().build());
            PartyDto partyDto = this.mapFromPartyEntity(party);

            dto.setParty(partyDto);
        }
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(bhaavResponse.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        dto.setStateName(stateDTO);
        dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(bhaavResponse.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
        return dto;
    }

    // Get all commited sauda reports
    public List<DeliveryTrackingDTO> getAllSaudaWithoutDateAndTime() throws AppException, InvalidArgumentException {
        Set<Long> allowBhaavIds = userAuthProvider.getUserDetails().getMills()
                .stream()
                .flatMap(userMill -> bhaavBookRepo.findAllByMillId(userMill).stream())
                .map(BhaavBook::getId)
                .collect(Collectors.toSet());

        DeliveryDate deliveryDate = DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build();

        return saudaBookRepo.findAllByStatusNot(SaudaStatus.CLOSED).stream().filter(
                saudaBook -> allowBhaavIds.contains(saudaBook.getBhaavId())
        ).map(s -> {
            try {
                return DeliveryTrackingDTO.builder()
                        .saudaBookDTO(this.mapToSaudaBookEntity(s))
                        .trafficColor(this.getTrafficColor(s, deliveryDate))
                        .build();
            } catch (JsonProcessingException e) {
                log.error("Error occur while processing sauda book", e);
                return DeliveryTrackingDTO.builder().saudaBookDTO(this.mapToSaudaBookEntity(s)).trafficColor(TrafficColor.GREEN).build();
            }
        }).toList();
    }

    // Standalone Sauda
    @Transactional
    public BhaavResponseDTO createStandaloneSauda(BhaavResponseDTO bhaavResponseDTO) throws EntityNotFoundException, InvalidArgumentException, AppException, JsonProcessingException {
        // Create Bhaav
        Map<Long, BigDecimal> todayPriceBook = priceBookRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills()).stream()
                .collect(Collectors.toMap(
                        PriceBook::getStateId,
                        PriceBook::getPrice,
                        BigDecimal::max
                ));
        List<Long> millIds = millRepo.findAllValidMillIds(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        if (millIds.isEmpty()) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.purchaseExecutiveProcess.InvalidArgumentException.message", null));
        }
        BhaavBook bhaavBook = BhaavBook.builder()
                .trucks(bhaavResponseDTO.getOfficerNegotiatedTruck())
                .price(bhaavResponseDTO.getOfficerNegotiatedPrice())
                .expectedDeliveryDate(bhaavResponseDTO.getDeliveryDate())
                .state(bhaavResponseDTO.getState())
                .active(true)
                .millIds(millIds)
                .priceBook(todayPriceBook)
                .isDirectSauda(true)
                .build();

        bhaavBook = bhaavBookRepo.save(bhaavBook);

        //Create request
        BigDecimal priceBookBasePrice = bhaavBook.getPriceBook().getOrDefault(bhaavResponseDTO.getState(), bhaavBook.getPrice());
        BhaavResponse bhaavResponse;
        if (bhaavResponseDTO.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(bhaavResponseDTO.getBrokerId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavBook.getId(), broker.getId()).orElse(
                    BhaavResponse.builder()
                            .bhaavBookId(bhaavBook.getId())
                            .brokerId(broker.getId())
                            .priceBookBasePrice(Objects.requireNonNullElse(priceBookBasePrice, BigDecimal.ZERO))
                            .build());
        } else if (bhaavResponseDTO.getPartyId() != null) {
            Party party = partyRepo.findById(bhaavResponseDTO.getPartyId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndPartyId(bhaavBook.getId(), party.getId()).orElse(
                    BhaavResponse.builder()
                            .bhaavBookId(bhaavBook.getId())
                            .partyId(party.getId())
                            .priceBookBasePrice(Objects.requireNonNullElse(priceBookBasePrice, BigDecimal.ZERO))
                            .build());
        } else {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        bhaavResponse.setMillId(millIds.get(0));
        bhaavResponse.setApproveStatus(ResponseStatus.COMMIT);
        bhaavResponse.setInNegotiationProcess(false);

        // First, Create a Default Sauda Term and add it in bhaavResponse

        bhaavResponse.setBrokerRequestPrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
        bhaavResponse.setLatestResponsePrice(bhaavResponseDTO.getOfficerNegotiatedPrice());
        bhaavResponse.setBrokerRequestTruck(bhaavResponseDTO.getOfficerNegotiatedTruck());
        bhaavResponse.setQuantity(bhaavResponseDTO.getQuantity());
        bhaavResponse.setBrokerStatus(ResponseStatus.ACCEPT);
        bhaavResponse.setResponseTimeStamps(LocalDateTime.now());
        bhaavResponse.setState(bhaavResponseDTO.getState());
        bhaavResponse.setExpectedDeliveryDate(bhaavResponseDTO.getDeliveryDate());
        BhaavResponse finalBhaavResponse = bhaavResponseRepo.save(bhaavResponse);

        if (finalBhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            // Update Sauda Term

            bhaavResponseDTO.getSaudaTerm().setId(bhaavResponse.getSaudaTermId());
            SaudaTerm updateSaudaTerm = updateSaudaTerm(bhaavResponseDTO.getSaudaTerm(), bhaavResponse.getId());
            log.info("Sauda Term In update Process : {}", updateSaudaTerm);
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
        String supplierName = "";
        if (finalBhaavResponse.getBrokerId() != null) {
            Broker broker = brokerRepo.findById(finalBhaavResponse.getBrokerId()).orElse(Broker.builder().build());
            BrokerDTO brokerDTO = this.mapFromBrokerEntityForPurchase(broker);
            dto.setBroker(brokerDTO);
        } else if (finalBhaavResponse.getPartyId() != null) {
            Party party = partyRepo.findById(finalBhaavResponse.getPartyId()).orElse(Party.builder().build());
            PartyDto partyDto = this.mapFromPartyEntity(party);
            supplierName = partyDto.getName();
            dto.setParty(partyDto);
        }
        StateDTO stateDTO = modelMapper.map(stateRepo.findById(finalBhaavResponse.getState()).orElseGet(() -> State.builder().build()), StateDTO.class);
        stateDTO.setStateName(LanguageDetect.getFieldValue(stateDTO, "stateName"));
        dto.setStateName(stateDTO);
        if (finalBhaavResponse.getApproveStatus().equals(ResponseStatus.COMMIT)) {
            SaudaBook saudaBook = saudaBookRepo.findByBhaavResponseId(finalBhaavResponse.getId()).orElse(SaudaBook.builder().saudaId("--").build());
            notificationServicePurchase.sendDirectApproveMassageSend(
                    new PurchaseSuppliersId(
                            finalBhaavResponse.getBrokerId(),
                            finalBhaavResponse.getPartyId()
                    ),
                    finalBhaavResponse,
                    finalBhaavResponse.getBrokerRequestTruck(),
                    Objects.requireNonNullElse(finalBhaavResponse.getBrokerRequestPrice(), BigDecimal.ZERO),
                    Objects.requireNonNullElse(finalBhaavResponse.getExpectedDeliveryDate(), LocalDateTime.now()),
                    saudaBook.getSaudaId(),
                    bhaavBook.getMillIds().isEmpty() ? null : bhaavBook.getMillIds().get(0) // Get first mill id
            );
        }
        log.info("Sauda Term : {}", dto.getSaudaTerm());

        Map<String, Object> requestBody = Map.of(
                "title", bhaavResponse.getCreatedAt().toString(),
                "data", bhaavResponse.toString(),
                "from", ResponseStatus.COMMIT.toString()
        );
        firebaseService.sendNotification(
                "New Sauda Committed",
                userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName() + " has committed a sauda with " + supplierName + " for " + bhaavResponse.getBrokerRequestTruck() + " trucks at " + BigDecimalFormat.format(bhaavResponse.getLatestResponsePrice()) + "/quintal from " + Objects.requireNonNullElse(dto.getStateName().getStateName(), ""),
                "committedSaudaList",
                Roles.PURCHASE_HEAD,
                Map.of(
                        "arguments", objectMapper.writeValueAsString(requestBody)
                )
        );

        return dto;
    }

    /**
     * Create a method for WhatsApp negotiation process where WhatsApp bot fetch information
     * NegotiationID(RequestId), Bhaav(Initial Bhaav), Negotiated_Bhaav
     */
    public PurchaseNegotiateInformation getWhatsAppNegotiationInformation(String requirementId, String mobileNumber) throws EntityNotFoundException, InvalidArgumentException {
        if (!StringUtils.hasLength(requirementId) || !StringUtils.hasLength(mobileNumber))
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.CallbackUrl.global.InvalidRequest.message", null));
        Long bhaavId = super.collectFromRequirementId(requirementId);
        BhaavBook bhaavBook = bhaavBookRepo.findById(bhaavId).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null)));
        if (bhaavBook.getCreatedAt().withHour(17).withMinute(0).withSecond(0).withNano(0).isBefore(LocalDateTime.now())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.CallbackUrl.global.InvalidRequest.message", null));
        }

        if (!bhaavBook.isActive()) {
//            notificationServicePurchase.sendNonActiveMassage(bhaavResponseDTO.getBrokerId());
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.requestSauda.ActiveAnyMore.message", null));
        }
        BhaavResponse bhaavResponse;
        if (brokerRepo.existsByWhatsappNumberAndPurchaseSupplierTrue(mobileNumber)) {
            Broker broker = brokerRepo.findByWhatsappNumberAndPurchaseSupplierTrue(mobileNumber).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndBrokerId(bhaavBook.getId(), broker.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null)));
        } else if (partyRepo.existsByWhatsappNumberAndPurchaseSupplierTrue(mobileNumber)) {
            Party party = partyRepo.findByWhatsappNumberAndPurchaseSupplierTrue(mobileNumber).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
            bhaavResponse = bhaavResponseRepo.findByBhaavBookIdAndPartyId(bhaavBook.getId(), party.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null)));
        } else {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        return new PurchaseNegotiateInformation(
                requirementId,
                BigDecimalFormat.format(bhaavBook.getPrice()),
                BigDecimalFormat.format(Objects.requireNonNullElse(bhaavResponse.getOfficerNegotiatedPrice(), BigDecimal.ZERO)),
                bhaavResponse.getOfficerNegotiatedTruck()
        );
    }

    @Transactional
    protected boolean commitSaudaGenerate(BhaavResponse bhaavResponse) {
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
            // Re-use expectedDeliveryDate from BhaavResponse if it's today or later (already resolved
            // in purchaseExecutiveProcess); only auto-calculate when it is null or a past date.
            LocalDateTime existingDelivery = bhaavResponse.getExpectedDeliveryDate();
            saudaBook.setExpectedDeliveryDate(
                    (existingDelivery != null && !existingDelivery.toLocalDate().isBefore(LocalDate.now()))
                            ? existingDelivery
                            : LocalDate.now().plusDays(deliveryDate.getDeliveryDate()).atStartOfDay()
            );
            saudaBook.setStatus(SaudaStatus.OPEN);
            saudaBookRepo.save(saudaBook);
            return true;
        } catch (Exception e) {
            log.error("Error in creating Sauda", e);
            return false;
        }
    }

    private String generateSaudaId(List<String> saudaIds) {
        List<SaudaIdParameter> saudaIdParameterOptional = saudaIdParameterRepo.findAll();
        SaudaIdParameter saudaIdParameter;
        if (saudaIdParameterOptional.isEmpty()) {
            saudaIdParameter = SaudaIdParameter.builder()
                    .prefix("S")
                    .randomValue(SuffixFiledType.TEXT)
                    .valueLength(3L)
                    .fieldSeparator(Separator.DASH)
                    .suffix(SuffixFiledType.NUMBER)
                    .suffixLength(3L)
                    .build();
        }
        saudaIdParameter = saudaIdParameterOptional.get(0);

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
        if (saudaTermDTO.getId() == null) {
            saudaTerm = Objects.nonNull(bhaavResponseId)
                    ? saudaTermRepo.findAllByBhaavResponseIdAndDeletedFalseOrderByUpdatedAtDescIdDesc(bhaavResponseId)
                    .stream()
                    .findFirst()
                    .orElseGet(() -> saudaTermRepo
                            .findFirstByBhaavResponseIdOrderByDeletedAscUpdatedAtDescIdDesc(bhaavResponseId)
                            .orElse(SaudaTerm.builder().build()))
                    : SaudaTerm.builder().build();
        } else {
            saudaTerm = saudaTermRepo.findById(saudaTermDTO.getId()).orElse(SaudaTerm.builder().build());
        }
        PartialUpdateUtil.updateIfNotNull(bhaavResponseId, saudaTerm::setBhaavResponseId);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getWeightment(), saudaTerm::setWeightment);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getFinalWeightment(), saudaTerm::setFinalWeightment);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getPaymentTerm(), saudaTerm::setPaymentTerm);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getPacking(), saudaTerm::setPacking);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getFreight(), saudaTerm::setFreight);
        PartialUpdateUtil.updateIfNotNull(saudaTermDTO.getSaudaRetention(), saudaTerm::setSaudaRetention);
        return saudaTermRepo.save(saudaTerm);
    }

    public TrafficColor getTrafficColor(SaudaBook saudaBook, DeliveryDate deliveryDate) throws JsonProcessingException {
        List<Long> mills = bhaavBookRepo.findById(saudaBook.getBhaavId()).orElse(BhaavBook.builder().millIds(new ArrayList<>()).build()).getMillIds();
        if (!ListUtils.isContain(deliveryDate.getMillIds(), mills)) {
            String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(mills, List.of()));
            DeliveryDate fetchAnyDeliveryDate = deliveryDateRepo.findAnyByMillIds(millsJson).orElse(
                    DeliveryDate.builder().deliveryDate(7L).maximumDeliveryDate(11L).build());
            deliveryDate.setDeliveryDate(fetchAnyDeliveryDate.getDeliveryDate());
            deliveryDate.setMaximumDeliveryDate(fetchAnyDeliveryDate.getMaximumDeliveryDate());
            deliveryDate.setMillIds(fetchAnyDeliveryDate.getMillIds());
        }
        LocalDate today = LocalDate.now();
        LocalDate expectedDeliveryDate = LocalDate.from(saudaBook.getExpectedDeliveryDate());
        long daysDifference = ChronoUnit.DAYS.between(expectedDeliveryDate, today);
        long warningDays = deliveryDate.getMaximumDeliveryDate() - deliveryDate.getDeliveryDate();
        return daysDifference <= 0 ? TrafficColor.GREEN :
                daysDifference <= warningDays ? TrafficColor.YELLOW : TrafficColor.RED;
    }

    @SneakyThrows
    public List<BhaavResponseDTO> getAllSaudaListByStatus(ResponseStatus status, LocalDateTime dateTime) {
        String millJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        List<Long> allowBhaavIds = bhaavBookRepo.findAllByMillIdAndCreatedAtBetween(millJson, dateTime.toLocalDate().atStartOfDay(), dateTime.toLocalDate().plusDays(1).atStartOfDay().minusSeconds(1)).stream()
                .map(BhaavBook::getId)
                .toList();
        return bhaavResponseRepo.findAllByApproveStatusAndCreatedAtBetweenAndDeletedFalse(status, dateTime.toLocalDate().atStartOfDay(), dateTime.toLocalDate().plusDays(1).atStartOfDay()).stream().filter(f -> allowBhaavIds.contains(f.getBhaavBookId())).map(s -> {
            BhaavResponseDTO dto = modelMapper.map(s, BhaavResponseDTO.class);
            dto.setBasePrice(bhaavBookRepo.collectBasePrice(s.getBhaavBookId()));
            dto.setTargetTruck(bhaavBookRepo.collectTargetTruckById(s.getBhaavBookId()));
            dto.setDeliveryDate(Objects.requireNonNullElse(s.getExpectedDeliveryDate(), LocalDateTime.now()));
            if (s.getBrokerId() != null) {
                dto.setBroker(brokerPartyAndSegmentationService.mapFromBrokerEntityForPurchase(brokerRepo.findById(s.getBrokerId()).orElse(Broker.builder().build())));
            } else if (s.getPartyId() != null) {
                dto.setParty(brokerPartyAndSegmentationService.mapFromPartyEntity(partyRepo.findById(s.getPartyId()).orElse(Party.builder().build())));
            }
            if (s.getState() != null) {
                dto.setStateName(stateService.mapFromStateEntity(stateRepo.findById(s.getState()).orElseGet(() -> State.builder().build())));
            }
            if (s.getSaudaTermId() != null) {
                dto.setSaudaTerm(modelMapper.map(saudaTermRepo.findById(s.getSaudaTermId()).orElse(SaudaTerm.builder().build()), SaudaTermDTO.class));
            }
            return dto;
        }).toList();
    }

    private List<Long> findCommonMills(List<Long> requestMillIds, List<Long> userMillIds) {
        if (Objects.nonNull(requestMillIds) || Objects.nonNull(userMillIds)) {
            List<Long> commonMills = requestMillIds.stream()
                    .filter(userMillIds::contains)
                    .toList();

            return millRepo.findAllValidMillIds(commonMills);
        }
        return List.of();
    }

    // ── Sauda Visibility ──────────────────────────────────────────────────────

    /**
     * toggleSaudaVisibility - Hides or unhides a sauda across the entire application.
     * <p>
     * When {@code hidden = true} the sauda is filtered out by the {@code @SQLRestriction}
     * on {@link com.upheadmanagment.millmitra.entity.sauda.purchase.SaudaBook} and will not
     * appear in any listing, report, or detail endpoint for any role.
     *
     * @param saudaBookId the database PK of the SaudaBook to toggle
     * @param hidden      {@code true} to hide, {@code false} to make visible again
     * @throws EntityNotFoundException if no sauda exists for the given id
     */
    @Transactional
    public Map<String, Object> toggleSaudaVisibility(Long saudaBookId, boolean hidden) throws EntityNotFoundException {
        SaudaBook saudaBook = saudaBookRepo.findByIdIgnoreHidden(saudaBookId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null)));
        // 1. SaudaBook itself
        saudaBookRepo.setHidden(saudaBookId, hidden);
        // 2. BhaavResponse linked to this SaudaBook
        if (saudaBook.getBhaavResponseId() != null) {
            bhaavResponseRepo.setHidden(saudaBook.getBhaavResponseId(), hidden);
        }
        // 3. Shipment (gate pass) for this sauda
        shipmentRepo.setHiddenBySaudaId(saudaBookId, hidden);
        // 4. InboundDetails for this sauda
        inboundDetailsRepo.setHiddenBySaudaId(saudaBookId, hidden);
        // 5. QualityCheckReport for this sauda
        qualityCheckReportRepo.setHiddenBySaudaId(saudaBookId, hidden);
        return Map.of("id", saudaBookId, "hidden", hidden);
    }

    /**
     * getHiddenSaudas - Lists all currently hidden saudas. ADMIN only.
     *
     * @return list of SaudaBookDTOs for every sauda with {@code hidden = true}
     */
    public List<SaudaBookDTO> getHiddenSaudas() {
        return saudaBookRepo.findAllHidden()
                .stream()
                .map(this::mapToSaudaBookEntity)
                .toList();
    }

    // ── Sauda Price Change History ─────────────────────────────────────────

    /**
     * Returns the full price-change audit trail for the given SaudaBook (by its primary-key id),
     * ordered from most recent to oldest.
     *
     * @param saudaBookId the database PK of the SaudaBook
     * @return list of {@link SaudaPriceHistoryDTO} records
     * @throws EntityNotFoundException if no SaudaBook exists for the given id
     */
    public List<SaudaPriceHistoryDTO> getSaudaPriceHistory(Long saudaBookId) throws EntityNotFoundException {
        // Verify the sauda exists (respects @SQLRestriction / hidden filter)
        saudaBookRepo.findByIdAndDeletedFalse(saudaBookId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("SaudaService.global.EntityNotFoundException.message", null)));

        return saudaPriceHistoryRepo
                .findAllBySaudaBookIdAndDeletedFalseOrderByChangedAtDesc(saudaBookId)
                .stream()
                .map(history -> {
                    SaudaPriceHistoryDTO dto = modelMapper.map(history, SaudaPriceHistoryDTO.class);
                    if (history.getChangedBy() != null) {
                        dto.setChangedByUser(
                                userService.mapFromUserEntity(
                                        userRepo.findById(history.getChangedBy())
                                                .orElse(User.builder().build())));
                    }
                    return dto;
                })
                .toList();
    }
}
