/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.contactmanagement;

import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.PartyDto;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.SegmentationDTO;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Party;
import com.upheadmanagment.millmitra.entity.contactmanagement.Segmentation;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.PartyRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.SegmentationRepo;
import com.upheadmanagment.millmitra.repository.setting.StateRepo;
import com.upheadmanagment.millmitra.service.BaseService;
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
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.*;

@Slf4j
@Service
public class BrokerPartyAndSegmentationService extends BaseService {
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private PartyRepo partyRepo;
    @Autowired
    private SegmentationRepo segmentationRepo;

    /**
     * Updates the language preference of a broker based on their WhatsApp number.
     *
     * @param whatsappNumber     The WhatsApp number of the broker.
     * @param languagePreference The new language preference to set.
     * @return The updated BrokerDTO object.
     * @throws EntityNotFoundException If no broker is found with the given WhatsApp number.
     */
    public BrokerDTO updateBrokerLanguagePreferenceByWhatsappNumber(String whatsappNumber, String languagePreference) throws EntityNotFoundException {
        Broker broker = brokerRepo.findByWhatsappNumberAndDeletedFalse(whatsappNumber).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));
        broker.setLanguagePreference(languagePreference);
        return mapFromBrokerEntityForPurchase(brokerRepo.save(broker));
    }

    /**
     * Updates the language preference of a party based on their WhatsApp number.
     *
     * @param whatsappNumber     The WhatsApp number of the party.
     * @param languagePreference The new language preference to set.
     * @return The updated PartyDto object.
     * @throws EntityNotFoundException If no party is found with the given WhatsApp number.
     */
    public PartyDto updatePartyLanguagePreferenceByWhatsappNumber(String whatsappNumber, String languagePreference) throws EntityNotFoundException {
        Party party = partyRepo.findByWhatsappNumberAndDeletedFalse(whatsappNumber).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
        party.setLanguagePreference(languagePreference);
        return mapFromPartyEntity(partyRepo.save(party));
    }

    /**
     * Updates the language preference of a customer based on their WhatsApp number.
     *
     * @param brokerDTO The BrokerDTO object containing the WhatsApp number and new language preference.
     * @return The updated CustomerDto object.
     * @throws EntityNotFoundException If no customer is found with the given WhatsApp number.
     */
    /**
     * Generates a 14-digit demo WhatsApp number based on the current timestamp.
     * Used when no real WhatsApp number is provided during entity creation.
     *
     * @return A 14-digit demo number string prefixed with "9".
     */
    private String generateDemoWhatsappNumber() {
        return "9" + System.currentTimeMillis();
    }

    @Transactional
    public BrokerDTO createBroker(BrokerDTO brokerDTO) throws AppException, EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        // Generate a 14-digit demo number if whatsapp number is not provided
        if (!StringUtils.hasLength(brokerDTO.getWhatsappNumber())) {
            brokerDTO.setWhatsappNumber(generateDemoWhatsappNumber());
            log.info("No WhatsApp number provided for broker '{}', assigned demo number: {}", brokerDTO.getName(), brokerDTO.getWhatsappNumber());
        }
        if (StringUtils.hasLength(brokerDTO.getTallyBrokerCode()) && brokerRepo.existsByTallyBrokerCodePurchaseAndDeletedFalse(brokerDTO.getTallyBrokerCode())) {
            throw new AppException(massagesUtil.languageProcess("BrokerService.createBroker.brokerCodeExists.message", null));
        }
        Broker broker = brokerRepo.findByWhatsappNumber(brokerDTO.getWhatsappNumber()).orElse(modelMapper.map(brokerDTO, Broker.class));
        broker.setTallyBrokerCodePurchase(brokerDTO.getTallyBrokerCode());
        broker.setPurchaseSupplier(true);
        if (!StringUtils.hasLength(broker.getProfileImage())) {
            broker.setProfileImage(baseUrl + "/media/broker.jpeg");

        }
        if (broker.isDeleted())
            broker.setDeleted(false);
        broker.setLanguagePreference("en");
        broker = brokerRepo.save(broker);

        return mapFromBrokerEntityForPurchase(broker);
    }

    /**
     * Updates the details of an existing broker.
     *
     * @param brokerDTO The BrokerDTO object containing the updated details.
     * @return The updated BrokerDTO object.
     * @throws EntityNotFoundException If no broker is found with the given ID.
     */
    @Transactional
    public BrokerDTO updateBroker(BrokerDTO brokerDTO) throws EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Broker existingBroker = brokerRepo.findById(brokerDTO.id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));

        brokerRepo.findByWhatsappNumberAndIdNotAndDeletedFalse(
                brokerDTO.getWhatsappNumber(),
                existingBroker.getId()
        ).ifPresent(b -> {
            try {
                throw new InvalidArgumentException(
                        massagesUtil.languageProcess("BrokerService.createBroker.brokerNumberExists.message")
                );
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        PartialUpdateUtil.updateIfNotNull(brokerDTO.getName(), existingBroker::setName);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getNameHindi(), existingBroker::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAddress(), existingBroker::setAddress);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAddressHindi(), existingBroker::setAddressHindi);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getContactNumber(), existingBroker::setContactNumber);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getWhatsappNumber(), existingBroker::setWhatsappNumber);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getEmail(), existingBroker::setEmail);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getState(), existingBroker::setState);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getStateHindi(), existingBroker::setStateHindi);
        PartialUpdateUtil.updateBooleanIfNotNull(brokerDTO.isFavourite(), existingBroker::setFavourite);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getProfileImage(), existingBroker::setProfileImage);
        PartialUpdateUtil.updateBooleanIfNotNull(brokerDTO.isBlock(), existingBroker::setBlock);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getTallyBrokerCode(), existingBroker::setTallyBrokerCodePurchase);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getLanguagePreference(), existingBroker::setLanguagePreference);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedPriceMillForPurchase(), existingBroker::setAssociatedPriceMillForPurchase);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedState(), existingBroker::setAssociatedState);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedRegion(), existingBroker::setAssociatedRegion);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedPriceMillForSales(), existingBroker::setAssociatedPriceMillForSales);

        if (!StringUtils.hasLength(existingBroker.getProfileImage())) {
            existingBroker.setProfileImage(baseUrl + "/media/broker.jpeg");
        }
        existingBroker = brokerRepo.save(existingBroker);
        return mapFromBrokerEntityForPurchase(existingBroker);
    }

    /**
     * Adds a broker to the specified segments.
     *
     * @param brokerDTO The BrokerDTO object containing the broker ID and segment IDs.
     * @return The updated BrokerDTO object.
     * @throws EntityNotFoundException If no broker is found with the given ID.
     */
    @Transactional
    public BrokerDTO addBrokerInSegments(BrokerDTO brokerDTO) throws EntityNotFoundException {
        Broker broker = brokerRepo.findById(brokerDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));

        segmentationRepo.saveAll(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(brokerDTO.getSegmentIds()).stream().peek(
                segmentation -> {
                    if (segmentation.isBrokerId())
                        segmentation.setIds(updateList(segmentation.getIds(), broker.getId()));
                    else
                        brokerDTO.getSegmentIds().remove(segmentation.getId());
                }
        ).toList());

        PartialUpdateUtil.updateIfNotNull(updateList(broker.getSegmentIds(), brokerDTO.getSegmentIds()), broker::setSegmentIds);
        Broker finalBroker = brokerRepo.save(broker);
        return mapFromBrokerEntityForPurchase(finalBroker);
    }

    /**
     * Retrieves all brokers with pagination.
     *
     * @param page The page number to retrieve.
     * @param size The number of brokers per page.
     * @return A ContainWithPageInformation object containing the list of brokers and pagination details.
     */

    public ContainWithPageInformation getAllBroker(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size);
        String finalSearch = (search != null) ? search.trim() : null;
        Page<Broker> brokerPage = (finalSearch != null && !finalSearch.isEmpty())
                ? brokerRepo.searchAllByPurchaseSupplierTrue(finalSearch, pageable)
                : brokerRepo.findAllAndPurchaseSupplierTrueAndDeletedFalse(pageable);

        List<BrokerDTO> brokerDTOS = brokerPage.getContent().stream()
                .map(broker -> {
                    BrokerDTO dto = mapFromBrokerEntityForPurchase(broker);
                    if (broker.getSegmentIds() != null) {
                        dto.setSegments(
                                segmentationRepo.findAllByIdAndPurchaseSupplierTrue(broker.getSegmentIds())
                                        .stream()
                                        .map(this::mapFromSegmentEntityForPurchase)
                                        .toList()
                        );
                    }
                    return dto;
                })
                .toList();

        return new ContainWithPageInformation(
                brokerDTOS,
                new Pagination(brokerPage.getNumber(), brokerPage.getTotalElements(), brokerPage.getTotalPages())
        );
    }

    /**
     * Retrieves a broker by their ID.
     *
     * @param id The ID of the broker to retrieve.
     * @return The BrokerDTO object representing the broker.
     * @throws EntityNotFoundException If no broker is found with the given ID.
     */
    public BrokerDTO getBrokerById(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));

        BrokerDTO dto = mapFromBrokerEntityForPurchase(broker);
        if (broker.getSegmentIds() != null)
            dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(broker.getSegmentIds()).stream().map(this::mapFromSegmentEntityForPurchase).toList());
        dto.setAssociatedParties(partyRepo.findAllByBrokerIdAndPurchaseSupplierTrue(id).stream().map(this::mapFromPartyEntity).toList());
        return dto;
    }

    /**
     * Retrieves all favorite brokers.
     *
     * @param state The ID of the state to filter brokers by.
     * @return A list of BrokerDTO objects representing the favorite brokers.
     */
    private List<BrokerDTO> getAllFavoriteBroker(String state) {
        if (StringUtils.hasLength(state)) {
            return brokerRepo.findAllByFavouriteAndStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(true, state).stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntityForPurchase(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForPurchase).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return brokerRepo.findAllByFavouriteAndBlockFalseAndPurchaseSupplierTrue(true).stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntityForPurchase(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForPurchase).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    /**
     * Retrieves all brokers.
     *
     * @param state The ID of the state to filter brokers by.
     * @return A list of BrokerDTO objects representing the brokers.
     */

    public List<BrokerDTO> getAllBroker(String state, String search) {
        List<Broker> brokers;
        if (search != null && !search.isBlank()) {
            brokers = brokerRepo.searchAllByPurchaseSupplierTrueList(search);
            if (StringUtils.hasLength(state)) {
                brokers = brokers.stream().filter(b -> state.equalsIgnoreCase(b.getState())).toList();
            }
        } else if (StringUtils.hasLength(state)) {
            brokers = brokerRepo.findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(state);
        } else {
            brokers = brokerRepo.findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse();
        }
        return brokers.stream().map(m -> {
            BrokerDTO dto = mapFromBrokerEntityForPurchase(m);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForPurchase).toList());
            return dto;
        }).toList();
    }

    /**
     * Deletes a broker by marking it as deleted.
     *
     * @param id The ID of the broker to delete.
     * @return The deleted BrokerDTO object.
     * @throws EntityNotFoundException If no broker is found with the given ID.
     */
    public BrokerDTO deleteBroker(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));
        broker.setDeleted(true);
        brokerRepo.save(broker);
        return mapFromBrokerEntityForPurchase(broker);
    }

    /**
     * Creates a new party or updates an existing one.
     *
     * @param partyDto The PartyDto object containing the party details.
     * @return The created or updated PartyDto object.
     * @throws AppException            If there is an error during the creation process.
     * @throws EntityNotFoundException If the state ID does not exist.
     */
    @Transactional
    public PartyDto createParty(PartyDto partyDto) throws AppException, EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        // Generate a 14-digit demo number if whatsapp number is not provided
        if (!StringUtils.hasLength(partyDto.getWhatsappNumber())) {
            partyDto.setWhatsappNumber(generateDemoWhatsappNumber());
            log.info("No WhatsApp number provided for party '{}', assigned demo number: {}", partyDto.getName(), partyDto.getWhatsappNumber());
        }
        if (StringUtils.hasLength(partyDto.getTallyPartyLedger()) && partyRepo.existsByTallyPartyLedgerAndDeletedFalse(partyDto.getTallyPartyLedger())) {
            throw new AppException(massagesUtil.languageProcess("PartyService.createParty.partyCodeExists.message"));
        }
        Party party = partyRepo.findByWhatsappNumber(partyDto.getWhatsappNumber()).orElse(modelMapper.map(partyDto, Party.class));
        party.setPurchaseSupplier(true);
        // ensure tdsPercentage from DTO is persisted when creating a new party
        party.setTdsPercentage(partyDto.getTdsPercentage());

        if (!StringUtils.hasLength(party.getProfileImage())) {
            party.setProfileImage(baseUrl + "/media/party.jpeg");
        }
        if (party.isDeleted())
            party.setDeleted(false);
        party = partyRepo.save(party);

        return mapFromPartyEntity(party);
    }

    /**
     * Updates the details of an existing party.
     *
     * @param partyDTO The PartyDto object containing the updated details.
     * @return The updated PartyDto object.
     * @throws EntityNotFoundException If no party is found with the given ID.
     * @throws AppException            If there is an error during the update process.
     */
    @Transactional
    public PartyDto updateParty(PartyDto partyDTO) throws EntityNotFoundException, AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Party existingParty = partyRepo.findByIdAndDeletedFalse(partyDTO.id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));

        if (StringUtils.hasLength(partyDTO.getTallyPartyLedger()) && partyRepo.existsByTallyPartyLedgerAndIdNotAndDeletedFalse(partyDTO.getTallyPartyLedger(), existingParty.getId())) {
            throw new AppException(massagesUtil.languageProcess("PartyService.createParty.partyCodeExists.message"));
        }

        partyRepo.findByWhatsappNumberAndIdNotAndDeletedFalse(
                partyDTO.getWhatsappNumber(),
                existingParty.getId()
        ).ifPresent(b -> {
            try {
                throw new InvalidArgumentException(
                        massagesUtil.languageProcess("PartyService.createBroker.Invalid.message")
                );
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        PartialUpdateUtil.updateIfNotNull(partyDTO.getName(), existingParty::setName);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getNameHindi(), existingParty::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getAddress(), existingParty::setAddress);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getAddressHindi(), existingParty::setAddressHindi);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getContactNumber(), existingParty::setContactNumber);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getWhatsappNumber(), existingParty::setWhatsappNumber);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getEmail(), existingParty::setEmail);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getState(), existingParty::setState);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getStateHindi(), existingParty::setStateHindi);
        PartialUpdateUtil.updateBooleanIfNotNull(partyDTO.isFavourite(), existingParty::setFavourite);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getProfileImage(), existingParty::setProfileImage);
        PartialUpdateUtil.updateIfNotNull(updateList(existingParty.getSegmentIds(), partyDTO.getSegmentIds()), existingParty::setSegmentIds);
        PartialUpdateUtil.updateBooleanIfNotNull(partyDTO.isBlock(), existingParty::setBlock);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getTallyPartyLedger(), existingParty::setTallyPartyLedger);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getTallyPartyState(), existingParty::setTallyPartyState);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getAssociatedState(), existingParty::setAssociatedState);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getAssociatedPriceMillForPurchase(), existingParty::setAssociatedPriceMillForPurchase);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getPanNumber(), existingParty::setPanNumber);
        // allow updating tdsPercentage via partial update
        PartialUpdateUtil.updateIfNotNull(partyDTO.getTdsPercentage(), existingParty::setTdsPercentage);
        // Bank / payment account information
        PartialUpdateUtil.updateIfNotNull(partyDTO.getAccountName(), existingParty::setAccountName);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getAccountNumber(), existingParty::setAccountNumber);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getIfscCode(), existingParty::setIfscCode);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getBankName(), existingParty::setBankName);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getBankBranch(), existingParty::setBankBranch);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getBankAddress(), existingParty::setBankAddress);

        try {
            if (!StringUtils.hasLength(existingParty.getProfileImage())) {
                existingParty.setProfileImage(baseUrl + "/media/party.jpeg");
            }
            existingParty = partyRepo.save(existingParty);
        } catch (Exception e) {
            log.error("Error while updating broker", e);
            throw new AppException(massagesUtil.languageProcess("PartyService.updateBroker.AppException.message", null));
        }
        return mapFromPartyEntity(existingParty);
    }

    /**
     * Deletes a party by marking it as deleted.
     *
     * @param id The ID of the party to delete.
     * @return The deleted PartyDto object.
     * @throws EntityNotFoundException If no party is found with the given ID.
     */
    public PartyDto deleteParty(Long id) throws EntityNotFoundException {
        Party party = partyRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
        party.setDeleted(true);
        partyRepo.save(party);
        return mapFromPartyEntity(party);
    }

    /**
     * Adds a party to the specified segments.
     *
     * @param partyDTO The PartyDto object containing the party ID and segment IDs.
     * @return The updated PartyDto object.
     * @throws EntityNotFoundException If no party is found with the given ID.
     */
    @Transactional
    public PartyDto addPartyInSegments(PartyDto partyDTO) throws EntityNotFoundException {
        Party existingParty = partyRepo.findByIdAndDeletedFalse(partyDTO.id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
        segmentationRepo.saveAll(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(partyDTO.getSegmentIds()).stream().peek(
                segmentation -> {
                    if (segmentation.isPartyId())
                        segmentation.setIds(updateList(segmentation.getIds(), existingParty.getId()));
                    else
                        partyDTO.getSegmentIds().remove(segmentation.getId());
                }
        ).toList());

        PartialUpdateUtil.updateIfNotNull(updateList(existingParty.getSegmentIds(), partyDTO.getSegmentIds()), existingParty::setSegmentIds);

        Party finalParty = partyRepo.save(existingParty);
        return mapFromPartyEntity(finalParty);
    }

    /**
     * Retrieves all parties with pagination.
     *
     * @param page The page number to retrieve.
     * @param size The number of parties per page.
     * @return A ContainWithPageInformation object containing the list of parties and pagination details.
     */

    public ContainWithPageInformation getAllParty(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size);
        String finalSearch = (search != null) ? search.trim() : null;
        Page<Party> partyPage = (finalSearch != null && !finalSearch.isEmpty())
                ? partyRepo.searchAllByPurchaseSupplierTrue(finalSearch, pageable)
                : partyRepo.findAllAndPurchaseSupplierTrue(pageable);

        List<PartyDto> partyList = partyPage.getContent().stream()
                .map(party -> {
                    PartyDto dto = mapFromPartyEntity(party);
                    dto.setBrokers(
                            brokerRepo.findAllByIdAndPurchaseSupplierTrue(party.getBrokerIds()).stream()
                                    .map(this::mapFromBrokerEntityForPurchase)
                                    .toList()
                    );
                    if (party.getSegmentIds() != null) {
                        dto.setSegments(
                                segmentationRepo.findAllByIdAndPurchaseSupplierTrue(party.getSegmentIds()).stream()
                                        .map(this::mapFromSegmentEntityForPurchase)
                                        .toList()
                        );
                    }
                    return dto;
                })
                .toList();

        return new ContainWithPageInformation(
                partyList,
                new Pagination(partyPage.getNumber(), partyPage.getTotalElements(), partyPage.getTotalPages())
        );
    }

    /**
     * Retrieves a party by its ID.
     *
     * @param id The ID of the party to retrieve.
     * @return The PartyDto object representing the party.
     * @throws EntityNotFoundException If no party is found with the given ID.
     */
    public PartyDto partGetById(Long id) throws EntityNotFoundException {
        Party party = partyRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));

        PartyDto dto = mapFromPartyEntity(party);
        dto.setBrokers(
                brokerRepo.findAllByIdAndPurchaseSupplierTrue(party.getBrokerIds()).stream().map(
                        this::mapFromBrokerEntityForPurchase
                ).toList()
        );
        if (party.getSegmentIds() != null)
            dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(party.getSegmentIds()).stream().map(
                    this::mapFromSegmentEntityForPurchase
            ).toList());
        return dto;
    }

    /**
     * Retrieves all favorite parties.
     *
     * @param state The ID of the state to filter parties by.
     * @return A list of PartyDto objects representing the favorite parties.
     */
    private List<PartyDto> getAllFavoriteParty(String state) {
        if (StringUtils.hasLength(state)) {
            return partyRepo.findAllByFavouriteAndStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(true, state).stream().map(
                    m -> {
                        PartyDto dto = mapFromPartyEntity(m);
                        dto.setBrokers(
                                brokerRepo.findAllByIdAndPurchaseSupplierTrue(m.getBrokerIds()).stream().map(
                                        this::mapFromBrokerEntityForPurchase
                                ).toList()
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntityForPurchase
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return partyRepo.findAllByFavouriteAndBlockFalseAndPurchaseSupplierTrue(true).stream().map(
                    m -> {
                        PartyDto dto = mapFromPartyEntity(m);
                        dto.setBrokers(
                                brokerRepo.findAllByIdAndPurchaseSupplierTrue(m.getBrokerIds()).stream().map(
                                        this::mapFromBrokerEntityForPurchase
                                ).toList()
                        );
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntityForPurchase
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    /**
     * Retrieves all parties.
     *
     * @param state The ID of the state to filter parties by.
     * @return A list of PartyDto objects representing the parties.
     */

    public List<PartyDto> getAllParty(String state, String search) {
        List<Party> parties;
        if (search != null && !search.isBlank()) {
            parties = partyRepo.searchAllByPurchaseSupplierTrueList(search);
            if (StringUtils.hasLength(state)) {
                parties = parties.stream().filter(p -> state.equalsIgnoreCase(p.getState())).toList();
            }
        } else if (StringUtils.hasLength(state)) {
            parties = partyRepo.findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(state);
        } else {
            parties = partyRepo.findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse();
        }
        return parties.stream().map(m -> {
            PartyDto dto = mapFromPartyEntity(m);
            dto.setBrokers(brokerRepo.findAllByIdAndPurchaseSupplierTrue(m.getBrokerIds()).stream().map(this::mapFromBrokerEntityForPurchase).toList());
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForPurchase).toList());
            return dto;
        }).toList();
    }

    /**
     * Retrieves all parties associated with a broker.
     *
     * @param segmentationDTO
     * @return A list of PartyDto objects representing the parties associated with the broker.
     */
    @Transactional
    public SegmentationDTO createSegmentation(SegmentationDTO segmentationDTO) throws AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Segmentation segmentation = modelMapper.map(segmentationDTO, Segmentation.class);
        segmentation.setPurchaseSupplier(true);
        try {
            if (!StringUtils.hasLength(segmentation.getProfilePic())) {
                segmentation.setProfilePic(baseUrl + "/media/segment.jpeg");
            }

            Segmentation savedSegmentation = segmentationRepo.save(segmentation);
            if (savedSegmentation.isPartyId()) {
                partyRepo.saveAll(partyRepo.findAllByIdAndPurchaseSupplierTrue(savedSegmentation.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), savedSegmentation.getId()))).toList());
            } else if (savedSegmentation.isBrokerId()) {
                brokerRepo.saveAll(brokerRepo.findAllByIdAndPurchaseSupplierTrue(savedSegmentation.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), savedSegmentation.getId()))).toList());
            }
            return mapFromSegmentEntityForPurchase(savedSegmentation);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("SegmentationService.createSegmentationDTO.AppException.message", null));
        }
    }

    /**
     * Updates the details of an existing segmentation.
     *
     * @param segmentationDTO The SegmentationDTO object containing the updated details.
     * @return The updated SegmentationDTO object.
     * @throws EntityNotFoundException If no segmentation is found with the given ID.
     */
    @Transactional
    public SegmentationDTO updateSegmentation(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null)));
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getGroupName(), oldSegmentationData::setGroupName);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getGroupNameHindi(), oldSegmentationData::setGroupNameHindi);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getDescription(), oldSegmentationData::setDescription);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getDescriptionHindi(), oldSegmentationData::setDescriptionHindi);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getProfilePic(), oldSegmentationData::setProfilePic);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getIds(), oldSegmentationData::setIds);
        PartialUpdateUtil.updateBooleanIfNotNull(segmentationDTO.isPartyId(), oldSegmentationData::setPartyId);
        PartialUpdateUtil.updateBooleanIfNotNull(segmentationDTO.isBrokerId(), oldSegmentationData::setBrokerId);
        PartialUpdateUtil.updateBooleanIfNotNull(segmentationDTO.isFavorite(), oldSegmentationData::setFavorite);

        if (oldSegmentationData.isPartyId()) {
            partyRepo.saveAll(partyRepo.findAllByIdAndPurchaseSupplierTrue(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        } else if (oldSegmentationData.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllByIdAndPurchaseSupplierTrue(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        }
        if (!StringUtils.hasLength(oldSegmentationData.getProfilePic())) {
            oldSegmentationData.setProfilePic(baseUrl + "/media/segment.jpeg");
        }
        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);
        return mapFromSegmentEntityForPurchase(updatedSegmentation);
    }

    /**
     * Adds IDs to an existing segmentation.
     *
     * @param segmentationDTO The SegmentationDTO object containing the IDs to add.
     * @return The updated SegmentationDTO object.
     * @throws EntityNotFoundException If no segmentation is found with the given ID.
     */
    @Transactional
    public SegmentationDTO addIdsInSegment(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null)));

        List<Long> allIds = updateList(oldSegmentationData.getIds(), segmentationDTO.getIds());

        PartialUpdateUtil.updateIfNotNull(allIds, oldSegmentationData::setIds);

        if (oldSegmentationData.isPartyId()) {
            partyRepo.saveAll(partyRepo.findAllByIdAndPurchaseSupplierTrue(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        } else if (oldSegmentationData.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllByIdAndPurchaseSupplierTrue(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        }
        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);
        return mapFromSegmentEntityForPurchase(updatedSegmentation);
    }

    /**
     * Removes an ID from an existing segmentation.
     *
     * @param segmentationDTO The SegmentationDTO object containing the ID to remove.
     * @return The updated SegmentationDTO object.
     * @throws EntityNotFoundException If no segmentation is found with the given ID.
     */
    @Transactional
    public SegmentationDTO removeIdFromSegment(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null)));

        List<Long> allIds = removeList(oldSegmentationData.getIds(), segmentationDTO.getIds().get(0));

        PartialUpdateUtil.updateIfNotNull(allIds, oldSegmentationData::setIds);


        if (oldSegmentationData.isPartyId()) {
            Optional<Party> partyOptional = partyRepo.findById(segmentationDTO.getIds().get(0));
            partyOptional.ifPresent(party -> {
                party.setSegmentIds(removeList(party.getSegmentIds(), oldSegmentationData.getId()));
                partyRepo.save(party);
            });
        } else if (oldSegmentationData.isBrokerId()) {
            Optional<Broker> brokerOptional = brokerRepo.findById(segmentationDTO.getIds().get(0));
            brokerOptional.ifPresent(broker -> {
                broker.setSegmentIds(removeList(broker.getSegmentIds(), oldSegmentationData.getId()));
                brokerRepo.save(broker);
            });
        }

        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);
        return mapFromSegmentEntityForPurchase(updatedSegmentation);
    }

    /**
     * Deletes a segmentation by marking it as deleted and updates associated parties or brokers.
     *
     * @param id The ID of the segmentation to delete.
     * @return The updated SegmentationDTO object.
     * @throws EntityNotFoundException If no segmentation is found with the given ID.
     */
    @Transactional
    public SegmentationDTO deleteSegmentation(Long id) throws EntityNotFoundException {
        Segmentation segmentation = segmentationRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null)));

        segmentation.setDeleted(true);
        segmentationRepo.save(segmentation);

        if (segmentation.isPartyId() && segmentation.getIds() != null && !segmentation.getIds().isEmpty()) {
            List<Party> parties = partyRepo.findAllByIdAndPurchaseSupplierTrue(segmentation.getIds());
            for (Party party : parties) {
                party.setSegmentIds(removeList(party.getSegmentIds(), segmentation.getId()));
            }
            partyRepo.saveAll(parties);
        } else if (segmentation.isBrokerId() && segmentation.getIds() != null && !segmentation.getIds().isEmpty()) {
            List<Broker> brokers = brokerRepo.findAllByIdAndPurchaseSupplierTrue(segmentation.getIds());
            for (Broker broker : brokers) {
                broker.setSegmentIds(removeList(broker.getSegmentIds(), segmentation.getId()));
            }
            brokerRepo.saveAll(brokers);
        }

        return mapFromSegmentEntityForPurchase(segmentation);
    }


    /**
     * Retrieves a paginated list of segmentations.
     *
     * @param page The page number to retrieve.
     * @param size The number of segmentations per page.
     * @return A ContainWithPageInformation object containing the list of segmentations and pagination details.
     */

    public ContainWithPageInformation getSegmentation(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Segmentation> segmentationPage = (search != null && !search.isBlank())
                ? segmentationRepo.searchAllByPurchaseSupplierTrue(search, pageable)
                : segmentationRepo.findAllByPurchaseSupplierTrueAndDeletedFalse(pageable);

        List<SegmentationDTO> segmentationList = segmentationPage.getContent().stream()
                .map(this::mapFromSegmentEntityForPurchase)
                .toList();

        return new ContainWithPageInformation(
                segmentationList,
                new Pagination(segmentationPage.getNumber(), segmentationPage.getTotalElements(), segmentationPage.getTotalPages())
        );
    }

    public Map<String, List<SegmentationDTO>> getAllSegmentation(String search) {
        if (search != null && !search.isBlank()) {
            List<SegmentationDTO> all = segmentationRepo.searchAllByPurchaseSupplierTrueList(search).stream()
                    .map(this::mapFromSegmentEntityForPurchase).toList();
            List<SegmentationDTO> partyList = all.stream().filter(SegmentationDTO::isPartyId).toList();
            List<SegmentationDTO> brokerList = all.stream().filter(SegmentationDTO::isBrokerId).toList();
            return Map.of("partySegmentationList", partyList, "brokerSegmentationList", brokerList);
        }
        return getAllSegmentation();
    }

    /**
     * Retrieves a segmentation by its ID.
     *
     * @param id The ID of the segmentation to retrieve.
     * @return The SegmentationDTO object representing the segmentation.
     * @throws EntityNotFoundException If no segmentation is found with the given ID.
     */
    public SegmentationDTO segmentGetById(Long id) throws EntityNotFoundException {
        Segmentation segmentation = segmentationRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null)));
        return mapFromSegmentEntityForPurchase(segmentation);
    }

    /**
     * Retrieves all segmentations grouped by party and broker.
     *
     * @return A map containing lists of party and broker segmentations.
     */
    public Map<String, List<SegmentationDTO>> getAllSegmentation() {
        List<SegmentationDTO> partySegmentationList = segmentationRepo.findAllByPartyIdAndPurchaseSupplierTrueAndDeletedFalse(true).stream().map(
                this::mapFromSegmentEntityForPurchase
        ).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByBrokerIdAndPurchaseSupplierTrueAndDeletedFalse(true).stream().map(this::mapFromSegmentEntityForPurchase).toList();

        return Map.of(
                "partySegmentationList", partySegmentationList,
                "brokerSegmentationList", brokerSegmentationList
        );
    }

    /**
     * Retrieves all favorite segmentations grouped by party and broker.
     *
     * @return A map containing lists of favorite party and broker segmentations.
     */
    private Map<String, List<SegmentationDTO>> getAllFavoriteSegmentation() {
        List<SegmentationDTO> partySegmentationList = segmentationRepo.findAllByFavoriteAndPartyIdAndPurchaseSupplierTrueAndDeletedFalse(true, true).stream().map(
                this::mapFromSegmentEntityForPurchase
        ).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByFavoriteAndBrokerIdAndPurchaseSupplierTrueAndDeletedFalse(true, true).stream().map(
                this::mapFromSegmentEntityForPurchase
        ).toList();

        return Map.of(
                "partySegmentationList", partySegmentationList,
                "brokerSegmentationList", brokerSegmentationList
        );
    }

    /**
     * Retrieves all segments with status based on broker or party ID.
     *
     * @param brokerId The ID of the broker.
     * @param partyId  The ID of the party.
     * @return A list of SegmentationDTO objects.
     * @throws InvalidArgumentException If both brokerId and partyId are null.
     */
    public List<SegmentationDTO> getAllSegmentsWithStatus(Long brokerId, Long partyId) throws InvalidArgumentException {
        if (brokerId == null && partyId == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("BrokerPartyAndSegmentationService.getAllSegmentsWithStatus.InvalidArgumentException", null));
        }
        List<Segmentation> segments;
        if (brokerId != null) {
            segments = segmentationRepo.findAllByBrokerIdAndPurchaseSupplierTrueAndDeletedFalse(true);
        } else {
            segments = segmentationRepo.findAllByPartyIdAndPurchaseSupplierTrueAndDeletedFalse(true);
        }

        return segments.stream()
                .map(this::mapFromSegmentEntityForPurchase)
                .toList();
    }

    /**
     * Retrieves all brokers, parties, and segmentations for a given state.
     *
     * @param state The ID of the state.
     * @return A map containing brokers, parties, and segmentations.
     */
    // Global Function
    public Map<String, Object> getAllFavoriteBrokerPartyAndSegmentation(String state) {
        return Map.of(
                "broker", getAllFavoriteBroker(state),
                "party", getAllFavoriteParty(state),
                "segmentation", getAllFavoriteSegmentation()
        );
    }

    /**
     * Retrieves all brokers, parties, and segmentations for a given state.
     *
     * @param state The ID of the state.
     * @return A map containing brokers, parties, and segmentations.
     */
    public Map<String, Object> getAllBrokerPartyAndSegmentation(String state) {
        return Map.of(
                "broker", getAllBroker(state, null),
                "party", getAllParty(state, null),
                "segmentation", getAllSegmentation(null)
        );
    }

    /**
     * Updates a list by adding a new ID.
     *
     * @param Ids   The existing list of IDs.
     * @param newId The new ID to add.
     * @return The updated list of IDs.
     */
    private List<Long> updateList(List<Long> Ids, Long newId) {
        if (newId == null && Ids == null) {
            return List.of();
        } else if (Ids == null) {
            return List.of(newId);
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(Ids);
            brokerIdSet.add(newId);
            return new ArrayList<>(brokerIdSet);
        }
    }

    /**
     * Updates a list by adding new IDs.
     *
     * @param Ids   The existing list of IDs.
     * @param newId The new IDs to add.
     * @return The updated list of IDs.
     */
    private List<Long> updateList(List<Long> Ids, List<Long> newId) {
        if (newId == null && Ids == null) {
            return List.of();
        } else if (newId == null) {
            return Ids;
        } else if (Ids == null) {
            return newId;
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(Ids);
            brokerIdSet.addAll(newId);
            return new ArrayList<>(brokerIdSet);
        }
    }

    /**
     * Removes an ID from a list.
     *
     * @param Ids      The existing list of IDs.
     * @param removeId The ID to remove.
     * @return The updated list of IDs.
     */
    private List<Long> removeList(List<Long> Ids, Long removeId) {
        if (removeId == null && Ids == null) {
            return List.of();
        } else if (Ids == null) {
            return new ArrayList<>();
        } else if (removeId == null) {
            return Ids;
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(Ids);
            brokerIdSet.remove(removeId);
            return new ArrayList<>(brokerIdSet);
        }
    }

}

