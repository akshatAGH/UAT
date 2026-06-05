/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.contactmanagement;

import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.RetailerDto;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.contactmanagement.CustomerSalesManager;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.CustomerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.CustomerSalesManagerRepo;
import com.upheadmanagment.millmitra.repository.setting.RegionRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.RoutesRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetailerService extends BrokerAppBaseService {

    private final BrokerRepo brokerRepo;
    private final MassagesUtil massagesUtil;
    private final RegionRepo regionRepo;
    private final CustomerRepo customerRepo;
    private final CustomerSalesManagerRepo customerSalesManagerRepo;
    private final FeatureSource featureSource;
    private final RoutesRepo routesRepo;

    // ──────────────────────────────────────────────────────────────────────────
    // Mapping helpers
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Maps a RetailerDto to a Broker entity.
     * <p>
     * Note: {@code tallyPartyLedger} in the DTO is stored as {@code tallyBrokerCodeSales} in the entity.
     */
    private Broker mapFromRetailerDtoToBroker(RetailerDto dto) {
        Broker broker = modelMapper.map(dto, Broker.class);
        broker.setLanguagePreference(dto.getLanguagePreference() != null ? dto.getLanguagePreference() : "en");
        if (dto.getAssociatedTrader() != null) {
            broker.setAssociatedTrader(dto.getAssociatedTrader().getId());
        }
        return broker;
    }

    /**
     * Maps a Broker entity to a RetailerDto.
     * <p>
     * Note: {@code tallyBrokerCodeSales} in the entity is exposed as {@code tallyPartyLedger} in the DTO.
     * Pure structural mapping — feature flags are applied at the repo call sites (fetch paths only).
     */
    private RetailerDto mapFromBrokerToRetailerDto(Broker broker) {
        return modelMapper.map(broker, RetailerDto.class);
    }

    /**
     * Returns {@code true} when {@code feature.broker.retailer_filter.enabled} is ON.
     * Used at every repo-fetch call site to stamp {@link RetailerDto#setRetailer(boolean)}.
     */
    private boolean isRetailerFlagEnabled() {
        return featureSource.isEnabled("feature.broker.retailer_filter.enabled");
    }

    /**
     * Applies the retailer flag to a DTO when the feature is enabled.
     * Called immediately after every read-path repo call.
     */
    private RetailerDto withRetailerFlag(RetailerDto dto) {
        if (isRetailerFlagEnabled()) {
            dto.setRetailer(true);
        }
        return dto;
    }

    // ──────────────────────────────────────────────────────────────────────────
    // CRUD operations  (all backed by the `broker` table, salesSupplier = true)
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * createRetailer – Creates or updates a sales-broker record.
     * <p>
     * If a broker with the same WhatsApp number already exists it is reused;
     * otherwise a new Broker row is inserted with {@code salesSupplier = true}.
     *
     * @param retailerDTO the incoming DTO.
     * @return the saved broker as a RetailerDto.
     * @throws AppException            if a DB error occurs.
     * @throws EntityNotFoundException if the supplied region does not exist.
     */
    @Transactional
    public RetailerDto createRetailer(RetailerDto retailerDTO) throws AppException, EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        if (retailerDTO.getAssociatedRegion() != null && !regionRepo.existsById(retailerDTO.getAssociatedRegion())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        // Validate route if provided
        if (retailerDTO.getRouteId() != null && routesRepo.findByIdAndDeletedFalse(retailerDTO.getRouteId()).isEmpty()) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        // If whatsappNumber is absent, try to use contactNumber; if contactNumber is already
        // taken as a whatsappNumber on another broker, fall back to a unique dummy value.
        if (!StringUtils.hasLength(retailerDTO.getWhatsappNumber())) {
            if (StringUtils.hasLength(retailerDTO.getContactNumber())
                    && brokerRepo.findByWhatsappNumber(retailerDTO.getContactNumber()).isEmpty()) {
                retailerDTO.setWhatsappNumber(retailerDTO.getContactNumber());
            } else {
                retailerDTO.setWhatsappNumber("DUMMY_" + UUID.randomUUID());
            }
        }

        Broker broker = brokerRepo.findByWhatsappNumber(retailerDTO.getWhatsappNumber())
                .orElse(mapFromRetailerDtoToBroker(retailerDTO));
        broker.setSalesSupplier(true);
        try {
            if (!StringUtils.hasLength(broker.getProfileImage())) {
                broker.setProfileImage(baseUrl + "/media/retailer.jpeg");
            }
            broker = brokerRepo.save(broker);
        } catch (Exception e) {
            log.error("Error while saving broker (sales broker / retailer)", e);
            throw new AppException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }
        return mapFromBrokerToRetailerDto(broker);
    }

    /**
     * deleteRetailer – Soft-deletes a sales-broker record.
     *
     * @param id the broker ID.
     * @return the soft-deleted broker as a RetailerDto.
     * @throws EntityNotFoundException if no broker is found for the given ID.
     */
    public RetailerDto deleteRetailer(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));
        broker.setDeleted(true);
        brokerRepo.save(broker);
        return mapFromBrokerToRetailerDto(broker);
    }

    /**
     * updateRetailer – Partially updates a sales-broker record.
     * <p>
     * Only non-null fields from the DTO are applied.
     * {@code tallyPartyLedger} in the DTO maps to {@code tallyBrokerCodeSales} on the entity.
     *
     * @param retailerDTO the DTO containing updated values.
     * @return the updated broker as a RetailerDto.
     * @throws EntityNotFoundException if no broker is found for the given ID.
     */
    @Transactional
    public RetailerDto updateRetailer(RetailerDto retailerDTO) throws EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Broker broker = brokerRepo.findById(retailerDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getName(), broker::setName);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getNameHindi(), broker::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getAddress(), broker::setAddress);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getAddressHindi(), broker::setAddressHindi);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getContactNumber(), broker::setContactNumber);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getWhatsappNumber(), broker::setWhatsappNumber);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getEmail(), broker::setEmail);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getState(), broker::setState);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getStateHindi(), broker::setStateHindi);
        PartialUpdateUtil.updateBooleanIfNotNull(retailerDTO.isFavourite(), broker::setFavourite);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getProfileImage(), broker::setProfileImage);
        PartialUpdateUtil.updateBooleanIfNotNull(retailerDTO.isBlock(), broker::setBlock);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getLanguagePreference(), broker::setLanguagePreference);
        // tallyPartyLedger (DTO) → tallyBrokerCodeSales (entity)
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getTallyPartyLedger(), broker::setTallyBrokerCodeSales);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getPanNumber(), broker::setPanNumber);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getGstNumber(), broker::setGstNumber);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getAssociatedRegion(), broker::setAssociatedRegion);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getAssociatedPriceMillForSales(), broker::setAssociatedPriceMillForSales);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getLatitude(), broker::setLatitude);
        PartialUpdateUtil.updateIfNotNull(retailerDTO.getLongitude(), broker::setLongitude);

        // Update route if provided and valid
        if (retailerDTO.getRouteId() != null) {
            if (routesRepo.findByIdAndDeletedFalse(retailerDTO.getRouteId()).isEmpty()) {
                throw new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null));
            }
            broker.setRouteId(retailerDTO.getRouteId());
        }

        if (!StringUtils.hasLength(broker.getProfileImage())) {
            broker.setProfileImage(baseUrl + "/media/retailer.jpeg");
        }
        broker = brokerRepo.save(broker);
        return mapFromBrokerToRetailerDto(broker);
    }

    /**
     * getAllRetailers (paged) – Returns a paginated list of sales brokers.
     * <p>
     * ADMIN / SALE_HEAD see all; SALE_MANAGER only sees brokers belonging to
     * traders they are assigned to.
     * <p>
     * The date range filter is pushed directly into the SQL query so that
     * pagination totals remain accurate.
     *
     * @param page     zero-based page index.
     * @param size     page size.
     * @param search   optional free-text search (name / whatsapp / contact).
     * @param fromDate optional start date (inclusive) filter on {@code createdAt}.
     * @param toDate   optional end date (inclusive) filter on {@code createdAt}.
     * @return paged result wrapped in {@link ContainWithPageInformation}.
     */
    public ContainWithPageInformation getAllRetailers(int page, int size, String search, LocalDate fromDate, LocalDate toDate) throws AppException, InvalidArgumentException {
        Pageable pageable = PageRequest.of(page, size);
        User user = userAuthProvider.getUser();
        AuthUserDetails userDetails = userAuthProvider.getUserDetails();

        String finalSearch = (search != null) ? search.trim() : null;
        boolean hasSearch = finalSearch != null && !finalSearch.isEmpty();

        // Convert LocalDate boundaries to LocalDateTime (start-of-day / end-of-day)
        LocalDateTime from = (fromDate != null) ? fromDate.atStartOfDay() : null;
        LocalDateTime to = (toDate != null) ? toDate.atTime(LocalTime.MAX) : null;
        boolean hasDateRange = from != null || to != null;

        Page<Broker> brokerPage;

        // Evaluated once, right here at the repo call site, so every fetch branch below
        // explicitly carries the retailer-flag decision with it.
        final boolean applyRetailerFlag = isRetailerFlagEnabled();

        if (userDetails.getRoles().contains(Roles.ADMIN.name()) || userDetails.getRoles().contains(Roles.SALE_HEAD.name())) {
            if (hasDateRange) {
                brokerPage = hasSearch
                        ? brokerRepo.searchAllBySalesSupplierTrueWithDateRange(finalSearch, from, to, pageable)
                        : brokerRepo.findAllAndSalesSupplierTrueWithDateRange(from, to, pageable);
            } else {
                brokerPage = hasSearch
                        ? brokerRepo.searchAllBySalesSupplierTrueAndRetailerTrue(finalSearch, pageable)
                        : brokerRepo.findAllAndSalesSupplierTrueAndRetailerTrue(pageable);
            }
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
            if (hasDateRange) {
                brokerPage = hasSearch
                        ? brokerRepo.searchAllByAssociatedTraderInAndSalesSupplierTrueWithDateRange(assignedTraderIds, finalSearch, from, to, pageable)
                        : brokerRepo.findAllByAssociatedTraderInAndSalesSupplierTrueWithDateRange(assignedTraderIds, from, to, pageable);
            } else {
                brokerPage = hasSearch
                        ? brokerRepo.searchAllByAssociatedTraderInAndSalesSupplierTrueAndDeletedFalse(assignedTraderIds, finalSearch, pageable)
                        : brokerRepo.findAllByAssociatedTraderInAndSalesSupplierTrueAndDeletedFalseAndRetailerTrue(assignedTraderIds, pageable);
            }
        } else {
            // Fallback
            if (hasDateRange) {
                brokerPage = hasSearch
                        ? brokerRepo.searchAllBySalesSupplierTrueWithDateRange(finalSearch, from, to, pageable)
                        : brokerRepo.findAllAndSalesSupplierTrueWithDateRange(from, to, pageable);
            } else {
                brokerPage = hasSearch
                        ? brokerRepo.searchAllBySalesSupplierTrue(finalSearch, pageable)
                        : brokerRepo.findAllAndSalesSupplierTrue(pageable);
            }
        }

        Set<Long> associatedTraderIds = brokerPage.getContent().stream()
                .map(Broker::getAssociatedTrader)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, Customer> traderMap;
        if (!associatedTraderIds.isEmpty()) {
            traderMap = customerRepo.findAllByIdInAndSalesSupplierTrueAndDeletedFalse(associatedTraderIds).stream()
                    .collect(Collectors.toMap(Customer::getId, trader -> trader));
        } else {
            traderMap = Collections.emptyMap();
        }

        List<RetailerDto> retailerDTOS = brokerPage.getContent().stream()
                .map(broker -> {
                    RetailerDto dto = mapFromBrokerToRetailerDto(broker);
                    if (applyRetailerFlag) dto.setRetailer(true);   // flag bound at repo call above
                    if (broker.getAssociatedTrader() != null) {
                        Customer trader = traderMap.get(broker.getAssociatedTrader());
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
                new Pagination(brokerPage.getNumber(), brokerPage.getTotalElements(), brokerPage.getTotalPages())
        );
    }

    /**
     * getRetailerById – Retrieves a single sales-broker record by ID.
     *
     * @param id the broker ID.
     * @return the broker as a RetailerDto.
     * @throws EntityNotFoundException if no broker is found for the given ID.
     */
    public RetailerDto getRetailerById(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));
        return withRetailerFlag(mapFromBrokerToRetailerDto(broker));
    }

    /**
     * getAllRetailers (list) – Returns a flat list of sales brokers, optionally
     * filtered by region, associated trader (party), free-text search, and/or
     * a date range on {@code createdAt}.
     *
     * @param regionId optional region filter.
     * @param partyId  optional trader (party) filter.
     * @param search   optional free-text search.
     * @param fromDate optional start date (inclusive) for the {@code createdAt} filter.
     * @param toDate   optional end date (inclusive) for the {@code createdAt} filter.
     * @return list of matching brokers as RetailerDto objects.
     */
    public List<RetailerDto> getAllRetailers(Long regionId, Long partyId, String search, LocalDate fromDate, LocalDate toDate) throws AppException, InvalidArgumentException {
        User user = userAuthProvider.getUser();
        AuthUserDetails userDetails = userAuthProvider.getUserDetails();

        boolean hasSearch = search != null && !search.isBlank();
        List<Broker> brokers;

        // If partyId is provided, fetch brokers directly by associated trader id
        if (partyId != null) {
            brokers = brokerRepo.findAllByAssociatedTraderAndSalesSupplierTrueAndDeletedFalse(partyId);
            if (regionId != null) {
                brokers = brokers.stream()
                        .filter(b -> regionId.equals(b.getAssociatedRegion()))
                        .toList();
            }
            if (hasSearch) {
                brokers = brokers.stream()
                        .filter(b -> (b.getName() != null && b.getName().toLowerCase().contains(search.toLowerCase()))
                                || (b.getWhatsappNumber() != null && b.getWhatsappNumber().contains(search))
                                || (b.getContactNumber() != null && b.getContactNumber().contains(search)))
                        .toList();
            }
            brokers = applyDateRangeFilter(brokers, fromDate, toDate);
            return brokers.stream()
                    .map(b -> withRetailerFlag(mapFromBrokerToRetailerDto(b)))
                    .toList();
        }

        if (userDetails.getRoles().contains(Roles.ADMIN.name()) || userDetails.getRoles().contains(Roles.SALE_HEAD.name())) {
            if (hasSearch) {
                brokers = brokerRepo.searchAllBySalesSupplierTrueList(search);
                if (regionId != null) {
                    brokers = brokers.stream().filter(b -> regionId.equals(b.getAssociatedRegion())).toList();
                }
            } else if (regionId != null) {
                brokers = brokerRepo.findAllByAssociatedRegionAndSalesSupplierTrueAndDeletedFalse(regionId);
            } else {
                brokers = brokerRepo.findAllBySalesSupplierTrueAndDeletedFalse();
            }
        } else if (userDetails.getRoles().contains(Roles.SALE_MANAGER.name())) {
            List<Long> assignedTraderIds = customerSalesManagerRepo.findAllBySalesManagerIdAndDeletedFalse(user.getId())
                    .stream()
                    .map(CustomerSalesManager::getCustomerId)
                    .toList();
            if (assignedTraderIds.isEmpty()) {
                return Collections.emptyList();
            }
            brokers = brokerRepo.findAllByAssociatedTraderInAndSalesSupplierTrueAndDeletedFalse(assignedTraderIds);
            if (regionId != null) {
                brokers = brokers.stream()
                        .filter(b -> regionId.equals(b.getAssociatedRegion()))
                        .toList();
            }
            if (hasSearch) {
                brokers = brokers.stream()
                        .filter(b -> (b.getName() != null && b.getName().toLowerCase().contains(search.toLowerCase()))
                                || (b.getWhatsappNumber() != null && b.getWhatsappNumber().contains(search))
                                || (b.getContactNumber() != null && b.getContactNumber().contains(search)))
                        .toList();
            }
        } else {
            if (hasSearch) {
                brokers = brokerRepo.searchAllBySalesSupplierTrueList(search);
                if (regionId != null) {
                    brokers = brokers.stream().filter(b -> regionId.equals(b.getAssociatedRegion())).toList();
                }
            } else if (regionId != null) {
                brokers = brokerRepo.findAllByAssociatedRegionAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(regionId);
            } else {
                brokers = brokerRepo.findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalse();
            }
        }

        brokers = applyDateRangeFilter(brokers, fromDate, toDate);
        return brokers.stream()
                .map(b -> withRetailerFlag(mapFromBrokerToRetailerDto(b)))
                .toList();
    }

    /**
     * Filters a list of brokers by createdAt date range.
     * Both {@code fromDate} and {@code toDate} are optional and inclusive.
     */
    private List<Broker> applyDateRangeFilter(List<Broker> brokers, LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null && toDate == null) {
            return brokers;
        }
        return brokers.stream()
                .filter(b -> {
                    if (b.getCreatedAt() == null) return false;
                    LocalDate createdDate = b.getCreatedAt().toLocalDate();
                    return (fromDate == null || !createdDate.isBefore(fromDate))
                            && (toDate == null || !createdDate.isAfter(toDate));
                })
                .toList();
    }

    /**
     * associatedTrader – Links a sales-broker to a trader (customer).
     *
     * @param id       the broker ID.
     * @param traderId the trader (customer) ID.
     * @return the updated broker as a RetailerDto.
     */
    public RetailerDto associatedTrader(Long id, Long traderId) {
        AtomicReference<Broker> atomicReference = new AtomicReference<>();
        brokerRepo.findByIdAndDeletedFalse(id).ifPresent(
                broker -> customerRepo.findByIdAndDeletedFalse(traderId).ifPresent(
                        trader -> {
                            broker.setAssociatedTrader(trader.getId());
                            brokerRepo.save(broker);
                            atomicReference.set(broker);
                        }
                )
        );
        return mapFromBrokerToRetailerDto(atomicReference.get());
    }
}
