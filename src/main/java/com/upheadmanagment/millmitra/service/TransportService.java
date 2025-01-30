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
import com.upheadmanagment.millmitra.entity.Transporter;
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
    public TransportDTO createTransport(TransportDTO transportDTO) throws EntityNotFoundException, InvalidArgumentException {
        if (transportDTO.getStateId() != null) {
            stateRepo.findById(transportDTO.getStateId())
                    .orElseThrow(() -> {
                        try {
                            return new EntityNotFoundException(massagesUtil.languageProcess("TransportService.createTransport.EntityNotFoundException.message", null));
                        } catch (InvalidArgumentException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
        if(transportRepo.existsByStateIdAndDeletedFalse(transportDTO.getStateId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("TransportService.createTransport.EntityNotFoundException.message", null));
        }
        Transporter savedTransporter = transportRepo.save(
                Transporter.builder()
                        .name(transportDTO.getName())
                        .nameHindi(transportDTO.getNameHindi())
                        .trackNumber(transportDTO.getTrackNumber())
                        .stateId(transportDTO.getStateId())
                        .build()
        );
        return mapFromEntity(savedTransporter);
    }


    @Transactional
    public TransportDTO updateTransport(TransportDTO transportDTO) throws EntityNotFoundException, InvalidArgumentException {
        Transporter transporter = transportRepo.findByIdAndDeletedFalse(transportDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("TransportService.updateTransport.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        PartialUpdateUtil.updateIfNotNull(transportDTO.getName(), transporter::setName);
        PartialUpdateUtil.updateIfNotNull(transportDTO.getNameHindi(), transporter::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(transportDTO.getTrackNumber(), transporter::setTrackNumber);
        PartialUpdateUtil.updateIfNotNull(transportDTO.getStateId(), transporter::setStateId);

        Transporter updatedTransporter = transportRepo.save(transporter);
        return mapFromEntity(updatedTransporter);
    }

    public ContainWithPageInformation getTransport(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Transporter> transportPage = transportRepo.findByDeletedFalse(pageable);

        List<TransportDTO> transportDTOS = transportPage.getContent().stream()
                .map(transporter -> {
                    TransportDTO dto = mapFromEntity(transporter);
                    return dto;
                })
                .collect(Collectors.toList());
        return new ContainWithPageInformation(
                transportDTOS,
                new Pagination(transportPage.getNumber(), transportPage.getTotalElements(), transportPage.getTotalPages())
        );
    }

    @Transactional
    public TransportDTO deleteTransport(Long id) throws EntityNotFoundException {
        Transporter transporter = transportRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("TransportService.deleteTransport.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        transporter.setDeleted(true);
        Transporter updatedTransporter = transportRepo.save(transporter);
        return mapFromEntity(updatedTransporter);
    }

    public TransportDTO getById(Long id) throws EntityNotFoundException {
        Transporter transporter = transportRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("TransportService.getById.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        return mapFromEntity(transporter);
    }

    public TransportDTO mapFromEntity(Transporter transporter) {
        TransportDTO response = modelMapper.map(transporter, TransportDTO.class);
        response.setName((LanguageDetect.getFieldValue(response, "name")));
        if (transporter.getStateId() != null) {
            response.setState(stateService.mapFromEntity(stateRepo.findById(transporter.getStateId()).orElse(State.builder().build())));
        }
        return response;
    }
}
