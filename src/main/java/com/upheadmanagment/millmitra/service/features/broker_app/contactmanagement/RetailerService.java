/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.contactmanagement;

import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.RetailerDto;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.contactmanagement.CustomerSalesManager;
import com.upheadmanagment.millmitra.entity.features.broker_app.contactmanagement.Retailer;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.contactmanagement.CustomerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.CustomerSalesManagerRepo;
import com.upheadmanagment.millmitra.repository.features.contactmanagement.RetailerRepo;
import com.upheadmanagment.millmitra.repository.setting.RegionRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetailerService extends BrokerAppBaseService {

    private final ModelMapper modelMapper;
    private final RetailerRepo retailerRepo;
    private final MassagesUtil massagesUtil;
    private final RegionRepo regionRepo;
    private final CustomerRepo customerRepo;
    private final CustomerSalesManagerRepo customerSalesManagerRepo;

    /**
     * createRetailer - Creates a new retailer or updates an existing one.
     * <p>
     * Logic: Checks if the region exists, maps the DTO to an entity, sets default profile image if not provided,
     * and saves the retailer.
     *
     * @param retailerDTO The retailer data to create or update.
     * @return The created or updated RetailerDTO.
     * @throws AppException            If an error occurs while saving the retailer.
     * @throws EntityNotFoundException If the region does not exist.
     */
    @Transactional
    public RetailerDto createRetailer(RetailerDto retailerDTO) throws AppException, EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        if (retailerDTO.getAssociatedRegion() != null && !regionRepo.existsById(retailerDTO.getAssociatedRegion())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }
        Retailer retailer = retailerRepo.findByWhatsappNumber(retailerDTO.getWhatsappNumber()).orElse(modelMapper.map(retailerDTO, Retailer.class));
        try {
            if (!StringUtils.hasLength(retailer.getProfileImage())) {
                retailer.setProfileImage(baseUrl + "/media/retailer.jpeg");
            }
            retailer = retailerRepo.save(retailer);
        } catch (Exception e) {
            log.error("Error while saving retailer", e);
            throw new AppException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }
        return mapFromRetailerEntity(retailer);
    }

    /**
     * deleteRetailer - Marks a retailer as deleted.
     * <p>
     * Logic: Fetches the retailer by ID, marks it as deleted, and saves the updated entity.
     *
     * @param id The ID of the retailer to delete.
     * @return The updated RetailerDTO.
     * @throws EntityNotFoundException If the retailer is not found.
     */
    public RetailerDto deleteRetailer(Long id) throws EntityNotFoundException {
        Retailer retailer = retailerRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));
        retailer.setDeleted(true);
        retailerRepo.save(retailer);
        return mapFromRetailerEntity(retailer);
    }

    /**
     * updateRetailer - Updates an existing retailer.
     * <p>
     * Logic: Fetches the retailer by ID, updates its fields if not null, sets default profile image if not provided,
     * and saves the updated entity.
     *
     * @param retailerDTO The retailer data to update.
     * @return The updated RetailerDTO.
     * @throws EntityNotFoundException If the retailer is not found.
     */
    @Transactional
    public RetailerDto updateRetailer(RetailerDto retailerDTO) throws EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Retailer retailer = retailerRepo.findById(retailerDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getName(), retailer::setName);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getNameHindi(), retailer::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getAddress(), retailer::setAddress);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getAddressHindi(), retailer::setAddressHindi);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getContactNumber(), retailer::setContactNumber);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getWhatsappNumber(), retailer::setWhatsappNumber);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getEmail(), retailer::setEmail);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getState(), retailer::setState);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getStateHindi(), retailer::setStateHindi);
        PartialUpdateUtil.updateBooleanIfNotNull(retailerDTO.isFavourite(), retailer::setFavourite);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getProfileImage(), retailer::setProfileImage);
        PartialUpdateUtil.updateBooleanIfNotNull(retailerDTO.isBlock(), retailer::setBlock);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getLanguagePreference(), retailer::setLanguagePreference);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getTallyPartyLedger(), retailer::setTallyPartyLedger);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getPanNumber(), retailer::setPanNumber);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getGstNumber(), retailer::setGstNumber);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getAssociatedRegion(), retailer::setAssociatedRegion);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getAssociatedPriceMillForSales(), retailer::setAssociatedPriceMillForSales);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getLatitude(), retailer::setLatitude);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getLongitude(), retailer::setLongitude);
        if (!StringUtils.hasLength(retailer.getProfileImage())) {
            retailer.setProfileImage(baseUrl + "/media/retailer.jpeg");
        }
        retailer = retailerRepo.save(retailer);
        return mapFromRetailerEntity(retailer);
    }

    /**
     * getAllRetailers - Retrieves all retailers with pagination and role restriction.
     * <p>
     * Logic: Fetches retailers that are not deleted, maps them to DTOs, and returns them with pagination information.
     *
     * @param page The page number to retrieve.
     * @param size The number of items per page.
     * @return A container with retailers and pagination information.
     */
    public ContainWithPageInformation getAllRetailers(int page, int size, String search) throws AppException, InvalidArgumentException {
        Pageable pageable = PageRequest.of(page, size);
        User user = userAuthProvider.getUser();
        AuthUserDetails userDetails = userAuthProvider.getUserDetails();

        String finalSearch = (search != null) ? search.trim() : null;
        boolean hasSearch = finalSearch != null && !finalSearch.isEmpty();
        Page<Retailer> retailerPage;

        if (userDetails.getRoles().contains(Roles.ADMIN.name()) || userDetails.getRoles().contains(Roles.SALE_HEAD.name())) {
            retailerPage = hasSearch
                    ? retailerRepo.searchAllByDeletedFalse(finalSearch, pageable)
                    : retailerRepo.findAllByDeletedFalse(pageable);
        } else if (userDetails.getRoles().contains(Roles.SALE_MANAGER.name())) {
            List<Long> assignedTraderIds = customerSalesManagerRepo.findAllBySalesManagerIdAndDeletedFalse(user.getId())
                    .stream()
                    .map(CustomerSalesManager::getCustomerId)
                    .toList();
            if (assignedTraderIds.isEmpty()) {
                return new ContainWithPageInformation(
                        Collections.emptyList(),
                        new Pagination(page, 0, 0)
                );
            }
            retailerPage = hasSearch
                    ? retailerRepo.searchAllByAssociatedTraderInAndDeletedFalse(assignedTraderIds, finalSearch, pageable)
                    : retailerRepo.findAllByAssociatedTraderInAndDeletedFalse(assignedTraderIds, pageable);
        } else {
            // Fallback
            retailerPage = hasSearch
                    ? retailerRepo.searchAllByDeletedFalse(finalSearch, pageable)
                    : retailerRepo.findAllByDeletedFalse(pageable);
        }

        Set<Long> associatedTraderIds = retailerPage.getContent().stream()
                .map(Retailer::getAssociatedTrader)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, Customer> traderMap;
        if (!associatedTraderIds.isEmpty()) {
            traderMap = customerRepo.findAllByIdInAndSalesSupplierTrueAndDeletedFalse(associatedTraderIds).stream()
                    .collect(Collectors.toMap(Customer::getId, trader -> trader));
        } else {
            traderMap = Collections.emptyMap();
        }

        List<RetailerDto> retailerDTOS = retailerPage.getContent().stream()
                .map(retailer -> {
                    RetailerDto dto = mapFromRetailerEntity(retailer);
                    if (retailer.getAssociatedTrader() != null) {
                        Customer trader = traderMap.get(retailer.getAssociatedTrader());
                        if (trader != null) {
                            dto.setAssociatedTrader(
                                    super.mapFromCustomerEntityForSales(trader)
                            );
                        }
                    }
                    return dto;
                })
                .toList();
        return new ContainWithPageInformation(
                retailerDTOS,
                new Pagination(retailerPage.getNumber(), retailerPage.getTotalElements(), retailerPage.getTotalPages())
        );
    }

    /**
     * getRetailerById - Retrieves a retailer by ID.
     * <p>
     * Logic: Fetches the retailer by ID, maps it to a DTO, and includes its segments if available.
     *
     * @param id The ID of the retailer to retrieve.
     * @return The RetailerDTO of the requested retailer.
     * @throws EntityNotFoundException If the retailer is not found.
     */
    public RetailerDto getRetailerById(Long id) throws EntityNotFoundException {
        Retailer retailer = retailerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));
        return mapFromRetailerEntity(retailer);
    }

    /**
     * getAllRetailers - Retrieves all retailers.
     * <p>
     * Logic: Fetches retailers based on the region ID or party ID if provided, or all retailers otherwise.
     *
     * @param regionId The region ID to filter retailers (optional).
     * @param partyId  The party (trader) ID to filter retailers (optional).
     * @return A list of RetailerDTOs.
     */
    public List<RetailerDto> getAllRetailers(Long regionId, Long partyId, String search) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();
        AuthUserDetails userDetails = userAuthProvider.getUserDetails();

        boolean hasSearch = search != null && !search.isBlank();
        List<Retailer> retailers;

        // If partyId is provided, fetch retailers directly by associated trader (party) id
        if (partyId != null) {
            retailers = retailerRepo.findAllByAssociatedTraderAndDeletedFalse(partyId);
            if (regionId != null) {
                retailers = retailers.stream()
                        .filter(r -> regionId.equals(r.getAssociatedRegion()))
                        .toList();
            }
            if (hasSearch) {
                retailers = retailers.stream()
                        .filter(r -> (r.getName() != null && r.getName().toLowerCase().contains(search.toLowerCase()))
                                || (r.getWhatsappNumber() != null && r.getWhatsappNumber().contains(search))
                                || (r.getContactNumber() != null && r.getContactNumber().contains(search)))
                        .toList();
            }
            return retailers.stream().map(this::mapFromRetailerEntity).toList();
        }

        if (userDetails.getRoles().contains(Roles.ADMIN.name()) || userDetails.getRoles().contains(Roles.SALE_HEAD.name())) {
            if (hasSearch) {
                retailers = retailerRepo.searchAllByDeletedFalseList(search);
                if (regionId != null) {
                    retailers = retailers.stream().filter(r -> regionId.equals(r.getAssociatedRegion())).toList();
                }
            } else if (regionId != null) {
                retailers = retailerRepo.findAllByAssociatedRegionAndDeletedFalse(regionId);
            } else {
                retailers = retailerRepo.findAllByDeletedFalse();
            }
        } else if (userDetails.getRoles().contains(Roles.SALE_MANAGER.name())) {
            List<Long> assignedTraderIds = customerSalesManagerRepo.findAllBySalesManagerIdAndDeletedFalse(user.getId())
                    .stream()
                    .map(CustomerSalesManager::getCustomerId)
                    .toList();
            if (assignedTraderIds.isEmpty()) {
                return Collections.emptyList();
            }
            retailers = retailerRepo.findAllByAssociatedTraderInAndDeletedFalse(assignedTraderIds);
            if (regionId != null) {
                retailers = retailers.stream()
                        .filter(r -> regionId.equals(r.getAssociatedRegion()))
                        .toList();
            }
            if (hasSearch) {
                retailers = retailers.stream()
                        .filter(r -> (r.getName() != null && r.getName().toLowerCase().contains(search.toLowerCase()))
                                || (r.getWhatsappNumber() != null && r.getWhatsappNumber().contains(search))
                                || (r.getContactNumber() != null && r.getContactNumber().contains(search)))
                        .toList();
            }
        } else {
            if (hasSearch) {
                retailers = retailerRepo.searchAllByDeletedFalseList(search);
                if (regionId != null) {
                    retailers = retailers.stream().filter(r -> regionId.equals(r.getAssociatedRegion())).toList();
                }
            } else if (regionId != null) {
                retailers = retailerRepo.findAllByAssociatedRegionAndBlockFalseAndDeletedFalse(regionId);
            } else {
                retailers = retailerRepo.findAllByBlockFalseAndDeletedFalse();
            }
        }

        return retailers.stream().map(this::mapFromRetailerEntity).toList();
    }

    public RetailerDto associatedTrader(Long id, Long traderId) {
        AtomicReference<Retailer> atomicReference = new AtomicReference<>();
        retailerRepo.findByIdAndDeletedFalse(id).ifPresent(
                retailer -> customerRepo.findByIdAndDeletedFalse(traderId).ifPresent(
                        trader -> {
                            retailer.setAssociatedTrader(trader.getId());
                            retailerRepo.save(retailer);
                            atomicReference.set(retailer);
                        }
                )
        );
        return mapFromRetailerEntity(atomicReference.get());
    }
}
