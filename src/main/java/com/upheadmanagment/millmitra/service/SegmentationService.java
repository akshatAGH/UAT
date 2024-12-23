/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.SegmentationDTO;
import com.upheadmanagment.millmitra.entity.Segmentation;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.SegmentationRepo;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import jakarta.persistence.EntityNotFoundException;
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
public class SegmentationService {

    @Autowired
    SegmentationRepo segmentationRepo;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private MassagesUtil massagesUtil;


    // Create Segmentation data ---------------------------------------
    public SegmentationDTO createSegmentation(SegmentationDTO segmentationDTO) throws InvalidArgumentException, AppException {
        Segmentation segmentation = modelMapper.map(segmentationDTO, Segmentation.class);
        if (segmentationRepo.segmentationDataExist(segmentation.getId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SegmentationService.createSegmentationDTO.InvalidArgumentException.message", null));
        }
        try {
            Segmentation savedSegmentation = segmentationRepo.save(segmentation);
            return modelMapper.map(savedSegmentation, SegmentationDTO.class);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("SegmentationService.createSegmentationDTO.AppException.message", null));
        }
    }

    // Update Segmentation -------------------------------
    public SegmentationDTO updateSegmentation(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        oldSegmentationData.setGroupName(segmentationDTO.getGroupName());
        oldSegmentationData.setBrokerIds(segmentationDTO.getBrokerIds());
        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);
        return modelMapper.map(updatedSegmentation, SegmentationDTO.class);
    }

    // Delete Segmentation data---------------------------------------
    public SegmentationDTO deleteSegmentation(SegmentationDTO segmentationDTO) throws EntityNotFoundException {

        Segmentation segmentation = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        segmentationRepo.delete(segmentation);

        return modelMapper.map(segmentation, SegmentationDTO.class);
    }


    public Map<String, Object> getSegmentation(int page, int size) {
        // Create Pageable object for pagination
        Pageable pageable = PageRequest.of(page, size);
        Page<Segmentation> segmentationPage = segmentationRepo.findAll(pageable);
        // Convert each Segmentation entity to SegmentationDTO
        List<SegmentationDTO> segmentationDTOS = segmentationPage.getContent().stream()
                .map(segmentation -> modelMapper.map(segmentation, SegmentationDTO.class))
                .collect(Collectors.toList());
        // Return response as a Map
        return Map.of(
                "Content", segmentationDTOS,
                "currentPage", segmentationPage.getNumber() + 1, // Increment to make it 1-based
                "totalItems", segmentationPage.getTotalElements(),
                "totalPages", segmentationPage.getTotalPages()
        );
    }

}
