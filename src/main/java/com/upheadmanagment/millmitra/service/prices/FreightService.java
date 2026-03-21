/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.prices;

import com.upheadmanagment.millmitra.dto.request_response.ResponseWithLastUpdate;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.prices.FreightDTO;
import com.upheadmanagment.millmitra.dto.request_response.prices.record.FreightResponse;
import com.upheadmanagment.millmitra.dto.request_response.prices.record.FreightResponseFormat;
import com.upheadmanagment.millmitra.entity.prices.Freight;
import com.upheadmanagment.millmitra.entity.settings.Mill;
import com.upheadmanagment.millmitra.entity.settings.sales.Region;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.prices.FreightRepo;
import com.upheadmanagment.millmitra.repository.setting.MillRepo;
import com.upheadmanagment.millmitra.repository.setting.RegionRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.service.setting.MillService;
import com.upheadmanagment.millmitra.service.setting.sales.RegionService;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FreightService {

    @Autowired
    private FreightRepo freightRepo;
    @Autowired
    private RegionRepo regionRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private RegionService regionService;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private MillService millService;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private FirebaseService firebaseService;

    /**
     * createFreight
     * <p>
     * Creates a new Freight entity or restores a deleted one if it exists.
     * <p>
     * Logic:
     * - Validates the existence of the region and mill.
     * - Checks if a Freight entity already exists for the given region and mill.
     * - If a deleted Freight entity exists, it restores it; otherwise, creates a new one.
     * - Calculates the amount per bag based on the amount per quintal.
     * - Saves the Freight entity and maps it to a DTO.
     *
     * @param freightDTO the FreightDTO containing the details of the Freight to create
     * @return the created FreightDTO
     * @throws EntityNotFoundException  if the region or mill does not exist
     * @throws InvalidArgumentException if a Freight entity already exists for the given region and mill
     */
    @Transactional
    public FreightDTO createFreight(FreightDTO freightDTO) throws EntityNotFoundException, InvalidArgumentException {
        if (!regionRepo.existsByIdAndDeletedFalse(Objects.requireNonNull(freightDTO.getRegionId())))
            throw new EntityNotFoundException(massagesUtil.languageProcess("FreightService.createFreight.EntityNotFoundException.message", null));

        if (!millRepo.existsByIdAndDeletedFalse((Objects.requireNonNull(freightDTO.getMillId()))))
            throw new EntityNotFoundException(massagesUtil.languageProcess("MillService.global.EntityNotFoundException.message", null));

        if (freightRepo.existsByRegionIdAndMillIdAndDeletedFalse(freightDTO.getRegionId(), freightDTO.getMillId())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("FreightService.createFreight.InvalidArgumentException.message", null));
        }
        Freight freight = freightRepo.findByRegionIdAndMillIdAndDeletedTrue(freightDTO.getRegionId(), freightDTO.getMillId())
                .orElse(Freight.builder()
                        .regionId(freightDTO.getRegionId())
                        .millId(freightDTO.getMillId())
                        .build());

        PartialUpdateUtil.updateIfNotNull(Objects.requireNonNullElse(freightDTO.getAmountPerQuintal(), BigDecimal.ZERO), freight::setAmountPerQuintal);
        freight.setAmountPerBag(Objects.requireNonNullElse(freight.getAmountPerQuintal(), BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
        freight.setDeleted(false);
        freight = freightRepo.save(freight);
        return mapFromFreightEntity(freight);
    }

    /**
     * updateFreight
     * <p>
     * Updates an existing Freight entity or creates a new one if the ID is not provided.
     * <p>
     * Logic:
     * - If the ID is null or invalid, calls the createFreight method.
     * - Otherwise, retrieves the existing Freight entity.
     * - Updates the fields of the Freight entity with the provided values.
     * - Calculates the amount per bag based on the amount per quintal.
     * - Saves the updated Freight entity and maps it to a DTO.
     *
     * @param freightDTO the FreightDTO containing the details of the Freight to update
     * @return the updated FreightDTO
     * @throws EntityNotFoundException if the Freight entity does not exist
     */
    @Transactional
    public FreightDTO updateFreight(FreightDTO freightDTO) throws EntityNotFoundException, InvalidArgumentException {
        if (freightDTO.getId() == null || freightDTO.getId() <= 0) {
            return createFreight(freightDTO);
        } else {
            Freight freight = freightRepo.findByIdAndDeletedFalse(freightDTO.getId())
                    .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("FreightService.updateFreight.EntityNotFoundException.message", null)));

            PartialUpdateUtil.updateIfNotNull(freightDTO.getAmountPerQuintal(), freight::setAmountPerQuintal);
            PartialUpdateUtil.updateIfNotNull(freightDTO.getRegionId(), freight::setRegionId);
            PartialUpdateUtil.updateIfNotNull(freightDTO.getMillId(), freight::setMillId);

            freight.setAmountPerBag(Objects.requireNonNullElse(freight.getAmountPerQuintal(), BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));

            Freight updatedFreight = freightRepo.save(freight);
            return mapFromFreightEntity(updatedFreight);
        }
    }

    /**
     * bulkUpdateFreight
     * <p>
     * Updates or creates multiple Freight entities in bulk.
     * <p>
     * Logic:
     * - Iterates through the list of FreightDTOs.
     * - Calls createFreight for new Freight entities.
     * - Updates existing Freight entities if they exist.
     * - Sends a notification after updating the Freight entities.
     *
     * @param freightList the list of FreightDTOs to update or create
     * @return the list of updated FreightDTOs
     */
    @Transactional
    public List<FreightDTO> bulkUpdateFreight(List<FreightDTO> freightList) {
        List<FreightDTO> updatedFreightList = new ArrayList<>();
        for (FreightDTO freightDTO : freightList) {
            if (freightDTO.getId() == null || freightDTO.getId() <= 0) {
                try {
                    FreightDTO freightDTO1 = createFreight(freightDTO);
                    updatedFreightList.add(freightDTO1);
                } catch (EntityNotFoundException | InvalidArgumentException ignored) {
                }
            } else {
                Optional<Freight> freightOptional = freightRepo.findByIdAndDeletedFalse(freightDTO.getId());
                Freight freight;
                if (freightOptional.isPresent()) {
                    freight = freightOptional.get();
                } else {
                    continue;
                }
                PartialUpdateUtil.updateIfNotNull(freightDTO.getAmountPerQuintal(), freight::setAmountPerQuintal);
                PartialUpdateUtil.updateIfNotNull(freightDTO.getRegionId(), freight::setRegionId);
                PartialUpdateUtil.updateIfNotNull(freightDTO.getMillId(), freight::setMillId);
                freight.setAmountPerBag(Objects.requireNonNullElse(freight.getAmountPerQuintal(), BigDecimal.ZERO).divide(BigDecimal.valueOf(100), 3, RoundingMode.DOWN));
                Freight updatedFreight = freightRepo.save(freight);
                updatedFreightList.add(mapFromFreightEntity(updatedFreight));
            }
        }
        sendFreightUpdateNotification(updatedFreightList);
        return updatedFreightList;
    }

    /**
     * getFreightWithFormat
     * <p>
     * Retrieves Freight data formatted with regions and mills.
     * <p>
     * Logic:
     * - Fetches all regions and mills based on the user's role.
     * - Maps Freight data to a formatted response structure.
     * - Includes the last update time of the Freight data.
     *
     * @return a ResponseWithLastUpdate containing formatted Freight data
     */
    public ResponseWithLastUpdate<FreightResponseFormat> getFreightWithFormat(String name) {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        List<FreightResponseFormat> freightResponseFormats = new ArrayList<>();
        List<Region> regions = regionRepo.findAllByDeletedFalse();
        List<Mill> mills;
        if (authUserDetails.getRoles().contains(Roles.ADMIN.name())) {
            mills = millRepo.findAllByDeletedFalse();
        } else {
            mills = millRepo.findAllByIdInAndDeletedFalse(authUserDetails.getMills());
        }

        if (StringUtils.hasText(name)) {
            String search = name.toLowerCase();
            regions = regions.stream()
                    .filter(r -> (r.getRegionName() != null && r.getRegionName().toLowerCase().contains(search)) ||
                            (r.getRegionNameHindi() != null && r.getRegionNameHindi().toLowerCase().contains(search)))
                    .toList();
        }
        AtomicInteger index = new AtomicInteger(1);
        List<Region> finalRegions = regions;
        mills.forEach(
                mill -> {
                    List<FreightResponse> freightResponses = new ArrayList<>();
                    finalRegions.forEach(region -> {
                        Freight freight = freightRepo.findByRegionIdAndMillIdAndDeletedFalse(region.getId(), mill.getId()).orElse(Freight.builder().build());
                        freightResponses.add(new FreightResponse(
                                index.getAndIncrement(),
                                freight.getId(),
                                region.getId(),
                                LanguageDetect.getFieldValue(region, "regionName"),
                                mill.getId(),
                                Objects.requireNonNullElse(freight.getAmountPerQuintal(), BigDecimal.ZERO),
                                Objects.requireNonNullElse(freight.getAmountPerBag(), BigDecimal.ZERO)
                        ));
                    });
                    freightResponseFormats.add(new FreightResponseFormat(
                            mill.getId(),
                            LanguageDetect.getFieldValue(mill, "millName"),
                            freightResponses
                    ));
                });
        return new ResponseWithLastUpdate<>(
                freightResponseFormats,
                freightRepo.findLastUpdateTime()
        );
    }

    /**
     * getFreight
     * <p>
     * Retrieves Freight data for the authenticated user's mills.
     * <p>
     * Logic:
     * - Fetches Freight entities for the user's mills.
     * - Maps the Freight entities to DTOs.
     * - Includes the last update time of the Freight data.
     *
     * @return a ResponseWithLastUpdate containing FreightDTOs
     */
    public ResponseWithLastUpdate<FreightDTO> getFreight() {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        List<FreightDTO> freightDTOS = freightRepo.findAllByMillIdInAndDeletedFalse(authUserDetails.getMills()).stream()
                .map(freight -> {
                    FreightDTO dto = mapFromFreightEntity(freight);
                    if (freight.getRegionId() != null) {
                        Region region = regionRepo.findById(freight.getRegionId()).orElse(null);
                        dto.setRegion(regionService.mapFromRegionEntity(region));
                    }
                    return dto;
                })
                .collect(Collectors.toList());
        LocalDateTime lastUpdateTime = freightRepo.findLastUpdateTime();
        return new ResponseWithLastUpdate<>(
                freightDTOS,
                lastUpdateTime
        );
    }

    /**
     * deleteFreight
     * <p>
     * Marks a Freight entity as deleted.
     * <p>
     * Logic:
     * - Retrieves the Freight entity by ID.
     * - Marks the entity as deleted and saves it.
     * - Maps the updated entity to a DTO.
     *
     * @param id the ID of the Freight to delete
     * @return the updated FreightDTO
     * @throws EntityNotFoundException if the Freight entity does not exist
     */
    @Transactional
    public FreightDTO deleteFreight(Long id) throws EntityNotFoundException {
        Freight freight = freightRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("FreightService.deleteFreight.EntityNotFoundException.message", null)));

        freight.setDeleted(true);
        Freight updatedFreight = freightRepo.save(freight);
        return mapFromFreightEntity(updatedFreight);
    }

    /**
     * mapFromFreightEntity
     * <p>
     * Maps a Freight entity to a FreightDTO.
     * <p>
     * Logic:
     * - Maps the basic fields of the Freight entity.
     * - Maps the associated region and mill entities to their DTOs.
     *
     * @param freight the Freight entity to map
     * @return the mapped FreightDTO
     */
    public FreightDTO mapFromFreightEntity(Freight freight) {
        if (freight == null) {
            return null;
        }
        FreightDTO response = modelMapper.map(freight, FreightDTO.class);
        if (freight.getRegionId() != null) {
            response.setRegion(regionService.mapFromRegionEntity(regionRepo.findById(freight.getRegionId()).orElse(null)));
        }
        if (freight.getMillId() != null) {
            response.setMill(millService.mapFromMillEntity(millRepo.findById(freight.getMillId()).orElse(null)));
        }
        return response;
    }

    /**
     * sendFreightUpdateNotification
     * <p>
     * Sends a notification about updated Freight prices.
     * <p>
     * Logic:
     * - Collects the mill IDs and names from the updated FreightDTOs.
     * - Sends a notification with the updated mill names.
     *
     * @param freightDTOList the list of updated FreightDTOs
     */
    @Async
    protected void sendFreightUpdateNotification(List<FreightDTO> freightDTOList) {
        Set<Long> millIds = freightDTOList.stream()
                .map(FreightDTO::getMillId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<String> millNames = millRepo.findAllById(millIds).stream()
                .map(Mill::getMillName)
                .toList();
        firebaseService.sendNotification(
                "Freight prices updated",
                String.format("Freight prices have been updated for %s", StringUtils.hasLength(String.join(", ", millNames)) ? String.join(", ", millNames) : "--"),
                "dashboard",
                Roles.SALE_MANAGER,
                Map.of(
                        "index", "0"
                )

        );
    }
}
