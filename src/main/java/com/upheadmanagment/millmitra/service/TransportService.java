/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.TransportDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.State;
import com.upheadmanagment.millmitra.entity.Transport;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.StateRepo;
import com.upheadmanagment.millmitra.repository.TransportRepo;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TransportService {

    @Autowired
    private TransportRepo transportRepo;

    @Autowired
    private StateRepo stateRepo;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private StateService stateService;

    @Autowired
    private MassagesUtil massagesUtil;

    @Transactional
    public TransportDTO createTransport(TransportDTO transportDTO) throws EntityNotFoundException {
        if (transportDTO.getStateId() != null) {
            stateRepo.findByIdAndDeletedFalse(transportDTO.getStateId())
                    .orElseThrow(() -> {
                        try {
                            return new EntityNotFoundException(massagesUtil.languageProcess("TransportService.createTransport.EntityNotFoundException.message", null));
                        } catch (InvalidArgumentException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
        Transport savedTransport = transportRepo.save(
                Transport.builder()
                        .name(transportDTO.getName())
                        .nameHindi(transportDTO.getNameHindi())
                        .trackNumber(transportDTO.getTrackNumber())
                        .stateId(transportDTO.getStateId())
                        .build()
        );
        return mapFromEntity(savedTransport);
    }


    @Transactional
    public TransportDTO updateTransport(TransportDTO transportDTO) throws EntityNotFoundException {
        Transport transport = transportRepo.findByIdAndDeletedFalse(transportDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("TransportService.updateTransport.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        if (transportDTO.getStateId() != null) {
            stateRepo.findByIdAndDeletedFalse(transportDTO.getStateId())
                    .orElseThrow(() -> {
                        try {
                            return new EntityNotFoundException(
                                    massagesUtil.languageProcess("TransportService.updateTransport.StateNotFoundException.message", null)
                            );
                        } catch (InvalidArgumentException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }

        PartialUpdateUtil.updateIfNotNull(transportDTO.getName(), transport::setName);
        PartialUpdateUtil.updateIfNotNull(transportDTO.getNameHindi(), transport::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(transportDTO.getTrackNumber(), transport::setTrackNumber);
        PartialUpdateUtil.updateIfNotNull(transportDTO.getStateId(), transport::setStateId);

        Transport updatedTransport = transportRepo.save(transport);
        return mapFromEntity(updatedTransport);
    }

    public ContainWithPageInformation getTransport(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Transport> transportPage = transportRepo.findByDeletedFalse(pageable);

        List<TransportDTO> transportDTOS = transportPage.getContent().stream()
                .map(this::mapFromEntity)
                .collect(Collectors.toList());
        return new ContainWithPageInformation(
                transportDTOS,
                new Pagination(transportPage.getNumber(), transportPage.getTotalElements(), transportPage.getTotalPages())
        );
    }

    @Transactional
    public TransportDTO deleteTransport(Long id) throws EntityNotFoundException {
        Transport transport = transportRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("TransportService.deleteTransport.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        transport.setDeleted(true);
        Transport updatedTransport = transportRepo.save(transport);
        return mapFromEntity(updatedTransport);
    }

    public TransportDTO getById(Long id) throws EntityNotFoundException {
        Transport transport = transportRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("TransportService.getById.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        return mapFromEntity(transport);
    }

    public TransportDTO mapFromEntity(Transport transport) {
        TransportDTO response = modelMapper.map(transport, TransportDTO.class);
        response.setName((LanguageDetect.getFieldValue(response, "name")));
        if (transport.getStateId() != null) {
            response.setState(stateService.mapFromEntity(stateRepo.findByIdAndDeletedFalse(transport.getStateId()).orElse(State.builder().build())));
        }
        return response;
    }
}
