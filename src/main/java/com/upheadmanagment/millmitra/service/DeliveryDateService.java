
/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.SaudaStatus;
import com.upheadmanagment.millmitra.enums.TrafficColor;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.ListUpdate;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.DeleteMapping;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class DeliveryDateService {

    @Autowired
    DeliveryDateRepo deliveryDateRepo;
    @Autowired
    ModelMapper modelMapper;
    @Autowired
    private SaudaBookRepo saudaBookRepo;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private UserRepo userRepo;
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private UserMillRepo userMillRepo;
    @Autowired
    MassagesUtil massagesUtil;

    //    create DeliveryDate
    public DeliveryDateDTO createDeliveryDate(DeliveryDateDTO deliveryDateDTO) throws InvalidArgumentException, AppException {
        List<Long> filteredMillIds = deliveryDateDTO.getMillIds().stream()
                .filter(millId -> deliveryDateRepo.findByMillId(millId).isEmpty())
                .toList();

        deliveryDateDTO.setMillIds(filteredMillIds);

        DeliveryDate deliveryDate = modelMapper.map(deliveryDateDTO, DeliveryDate.class);
        try {
            DeliveryDate savedDeliveryDate = deliveryDateRepo.save(deliveryDate);
            DeliveryDateDTO responseDTO = modelMapper.map(savedDeliveryDate, DeliveryDateDTO.class);
            responseDTO.setMills(millRepo.findAllById(savedDeliveryDate.getMillIds()).stream()
                    .map(mill -> {
                        MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                        millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                        millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                        millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                        StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                        millDTO.setState(millState);
                        return millDTO;
                    })
                    .toList());
            return responseDTO;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("DeliveryDateService.createDeliveryDate.AppException.message", null));
        }
    }

//    public Map<String, Object> getAllDeliveryDate(int page, int size) {
//        Pageable pageable = PageRequest.of(page, size);
//        List<DeliveryDate> deliveryDates = deliveryDateRepo.findAll();
//        // Convert data into DTOs
//        List<DeliveryDateDTO> deliveryDateDTOs = deliveryDates.stream()
//                .map(deliveryDate -> modelMapper.map(deliveryDate, DeliveryDateDTO.class))
//                .toList();
//
//        List<DeliveryTrackingDTO> saudaTracking = saudaBookRepo.findAllByStatusNot(SaudaStatus.CLOSED).stream().map(s -> {
//            SaudaBookDTO dto = modelMapper.map(s, SaudaBookDTO.class);
//            dto.setBroker(modelMapper.map(brokerRepo.findById(s.getBrokerId()).orElse(Broker.builder().build()), BrokerDTO.class));
//            UserDTO userDTO;
//            try {
//                userDTO = modelMapper.map(userRepo.findById(s.getValidateBy()), UserDTO.class);
//                userDTO.setMill(modelMapper.map(millRepo.findById(userMillRepo.findByUserId(userDTO.getId()).orElse(UserMill.builder().build()).getMillId()).orElse(Mill.builder().build()), MillDTO.class));
//            } catch (Exception e) {
//                log.error("Error in getting user", e);
//                userDTO = UserDTO.builder().build();
//            }
//            dto.setValidateByUser(userDTO);
//            dto.setStateDTO(modelMapper.map(stateRepo.findById(s.getState()).orElse(State.builder().build()), StateDTO.class));
//            LocalDate today = LocalDate.now();
//            LocalDate expectedDeliveryDate = LocalDate.from(s.getExpectedDeliveryDate());
//            long daysDifference = ChronoUnit.DAYS.between(expectedDeliveryDate, today);
//            long warningDays = deliveryDates.get(0).getMaximumDeliveryDate() - deliveryDates.get(0).getDeliveryDate();
//            return DeliveryTrackingDTO.builder()
//                    .saudaBookDTO(dto)
//                    .trafficColor(daysDifference <= 0 ? TrafficColor.GREEN :
//                            daysDifference <= warningDays ? TrafficColor.YELLOW : TrafficColor.RED)
//                    .build();
//        }).toList();
//        return Map.of(
//                "content", deliveryDateDTOs,
//                "saudaTracking", saudaTracking
//        );
//    }

    public List<DeliveryDateDTO> getAllDeliveryDate(int page, int size) {
        List<DeliveryDate> deliveryDates = deliveryDateRepo.findAll();
        // Convert data into DTOs

        return deliveryDates.stream()
                .map(deliveryDate -> {
                    DeliveryDateDTO response = modelMapper.map(deliveryDate, DeliveryDateDTO.class);
                    response.setMills(millRepo.findAllById(deliveryDate.getMillIds()).stream()
                            .map(mill -> {
                                MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                                millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                                millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                                millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                                StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                                millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                                millDTO.setState(millState);
                                return millDTO;
                            })
                            .toList());
                    return response;
                })
                .toList();
    }

    // Update DeliveryDate ---------------------------------------
    public DeliveryDateDTO updateDeliveryDate(DeliveryDateDTO deliveryDateDTO) throws InvalidArgumentException, AppException {

        DeliveryDate existingDeliveryDate = deliveryDateRepo.findById(deliveryDateDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new InvalidArgumentException(massagesUtil.languageProcess("DeliveryDateService.updateDeliveryDate.InvalidArgumentException.message", new Object[]{deliveryDateDTO.getId()}));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        // Update fields
        PartialUpdateUtil.updateIfNotNull(deliveryDateDTO.getDeliveryDate(), existingDeliveryDate::setDeliveryDate);
        PartialUpdateUtil.updateIfNotNull(deliveryDateDTO.getMaximumDeliveryDate(), existingDeliveryDate::setMaximumDeliveryDate);
        if (deliveryDateDTO.isDelete())
            PartialUpdateUtil.updateIfNotNull(ListUpdate.removeList(existingDeliveryDate.getMillIds(), deliveryDateDTO.getMillIds()), existingDeliveryDate::setMillIds);
        else {
            // Filter out mill IDs that don't exist
            List<Long> filteredMillIds = deliveryDateDTO.getMillIds().stream()
                    .filter(millId -> deliveryDateRepo.findByMillId(millId).isEmpty())
                    .toList();

            deliveryDateDTO.setMillIds(filteredMillIds);
            PartialUpdateUtil.updateIfNotNull(ListUpdate.updateList(existingDeliveryDate.getMillIds(), deliveryDateDTO.getMillIds()), existingDeliveryDate::setMillIds);
        }

        try {
            DeliveryDate updatedDeliveryDate = deliveryDateRepo.save(existingDeliveryDate);
            DeliveryDateDTO response = modelMapper.map(updatedDeliveryDate, DeliveryDateDTO.class);
            response.setMills(millRepo.findAllById(updatedDeliveryDate.getMillIds()).stream()
                    .map(mill -> {
                        MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                        millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                        millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                        millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                        StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                        millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                        millDTO.setState(millState);
                        return millDTO;
                    })
                    .toList());
            return response;
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("DeliveryDateService.updateDeliveryDate.AppException.message", null));
        }
    }

    //Delete DeliveryDate
    public DeliveryDateDTO deleteDeliveryDate(Long id) throws InvalidArgumentException {

        DeliveryDate deliveryDate = deliveryDateRepo.findById(id).orElseThrow(() -> {
            try {
                return new InvalidArgumentException(massagesUtil.languageProcess("DeliveryDateService.updateDeliveryDate.InvalidArgumentException.message", new Object[]{id}));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        deliveryDateRepo.delete(deliveryDate);
        DeliveryDateDTO response = modelMapper.map(deliveryDate, DeliveryDateDTO.class);
        response.setMills(millRepo.findAllById(deliveryDate.getMillIds()).stream()
                .map(mill -> {
                    MillDTO millDTO = modelMapper.map(mill, MillDTO.class);
                    millDTO.setMillName(LanguageDetect.getFieldValue(millDTO, "millName"));
                    millDTO.setMillAddress(LanguageDetect.getFieldValue(millDTO, "millAddress"));
                    millDTO.setMillCity(LanguageDetect.getFieldValue(millDTO, "millCity"));
                    StateDTO millState = modelMapper.map(stateRepo.findById(mill.getMillState()).orElseGet(() -> State.builder().build()), StateDTO.class);
                    millState.setStateName(LanguageDetect.getFieldValue(millState, "stateName"));
                    millDTO.setState(millState);
                    return millDTO;
                })
                .toList());
        return response;
    }

}
