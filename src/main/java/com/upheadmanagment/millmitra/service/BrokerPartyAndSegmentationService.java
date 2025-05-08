/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.BrokerDTO;
import com.upheadmanagment.millmitra.dto.CustomerDto;
import com.upheadmanagment.millmitra.dto.PartyDto;
import com.upheadmanagment.millmitra.dto.SegmentationDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.Broker;
import com.upheadmanagment.millmitra.entity.Party;
import com.upheadmanagment.millmitra.entity.Segmentation;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.BrokerRepo;
import com.upheadmanagment.millmitra.repository.PartyRepo;
import com.upheadmanagment.millmitra.repository.SegmentationRepo;
import com.upheadmanagment.millmitra.repository.StateRepo;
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

    public BrokerDTO updateBrokerLanguagePreferenceByWhatsappNumber(String whatsappNumber, String languagePreference) throws EntityNotFoundException {
        Broker broker = brokerRepo.findByWhatsappNumberAndDeletedFalse(whatsappNumber).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));
        broker.setLanguagePreference(languagePreference);
        return mapFromBrokerEntityForPurchase(brokerRepo.save(broker));
    }

    public PartyDto updatePartyLanguagePreferenceByWhatsappNumber(String whatsappNumber, String languagePreference) throws EntityNotFoundException {
        Party party = partyRepo.findByWhatsappNumberAndDeletedFalse(whatsappNumber).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
        party.setLanguagePreference(languagePreference);
        return mapFromPartyEntityForPurchase(partyRepo.save(party));
    }

    //    Broker Service
    @Transactional
    public BrokerDTO createBroker(BrokerDTO brokerDTO) throws AppException, EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        if (!stateRepo.existsById(brokerDTO.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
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
        broker.setState(brokerDTO.getStateId());
        if (broker.isDeleted())
            broker.setDeleted(false);
        broker.setLanguagePreference("en");
        broker = brokerRepo.save(broker);

        return mapFromBrokerEntityForPurchase(broker);
    }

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
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getStateId(), existingBroker::setState);
        PartialUpdateUtil.updateBooleanIfNotNull(brokerDTO.isFavourite(), existingBroker::setFavourite);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getProfileImage(), existingBroker::setProfileImage);
        PartialUpdateUtil.updateBooleanIfNotNull(brokerDTO.isBlock(), existingBroker::setBlock);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getTallyBrokerCode(), existingBroker::setTallyBrokerCodePurchase);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getLanguagePreference(), existingBroker::setLanguagePreference);

        if (!StringUtils.hasLength(existingBroker.getProfileImage())) {
            existingBroker.setProfileImage(baseUrl + "/media/broker.jpeg");
        }
        existingBroker = brokerRepo.save(existingBroker);
        return mapFromBrokerEntityForPurchase(existingBroker);
    }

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

    public ContainWithPageInformation getAllBroker(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Broker> brokerPage = brokerRepo.findAllAndPurchaseSupplierTrueAndDeletedFalse(pageable);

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

    public BrokerDTO getBrokerById(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));

        BrokerDTO dto = mapFromBrokerEntityForPurchase(broker);
        if (broker.getSegmentIds() != null)
            dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(broker.getSegmentIds()).stream().map(this::mapFromSegmentEntityForPurchase).toList());
        dto.setAssociatedParties(partyRepo.findAllByBrokerIdAndPurchaseSupplierTrue(id).stream().map(this::mapFromPartyEntityForPurchase).toList());
        return dto;
    }

    private List<BrokerDTO> getAllFavoriteBroker(Long stateId) {
        if (stateId != null) {
            return brokerRepo.findAllByFavouriteAndStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(true, stateId).stream().map(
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

    public List<BrokerDTO> getAllBroker(Long stateId) {
        if (stateId != null) {
            return brokerRepo.findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(stateId).stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntityForPurchase(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntityForPurchase
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return brokerRepo.findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse().stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntityForPurchase(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndPurchaseSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntityForPurchase
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    public BrokerDTO deleteBroker(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));
        broker.setDeleted(true);
        brokerRepo.save(broker);
        return mapFromBrokerEntityForPurchase(broker);
    }

    // Party Service
    @Transactional
    public PartyDto createParty(PartyDto partyDto) throws AppException, EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        if (!stateRepo.existsById(partyDto.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null));
        }
        if (StringUtils.hasLength(partyDto.getTallyPartyLedger()) && partyRepo.existsByTallyPartyLedgerAndDeletedFalse(partyDto.getTallyPartyLedger())) {
            throw new AppException(massagesUtil.languageProcess("PartyService.createParty.partyCodeExists.message"));
        }
        Party party = partyRepo.findByWhatsappNumber(partyDto.getWhatsappNumber()).orElse(modelMapper.map(partyDto, Party.class));
        party.setPurchaseSupplier(true);

        if (!StringUtils.hasLength(party.getProfileImage())) {
            party.setProfileImage(baseUrl + "/media/party.jpeg");
        }
        party.setState(partyDto.getStateId());
        if (party.isDeleted())
            party.setDeleted(false);
        party = partyRepo.save(party);

        return mapFromPartyEntityForPurchase(party);
    }

    @Transactional
    public PartyDto updateParty(PartyDto partyDTO) throws EntityNotFoundException, AppException {
        if (StringUtils.hasLength(partyDTO.getTallyPartyLedger()) && partyRepo.existsByTallyPartyLedgerAndDeletedFalse(partyDTO.getTallyPartyLedger())) {
            throw new AppException(massagesUtil.languageProcess("PartyService.createParty.partyCodeExists.message"));
        }

        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Party existingParty = partyRepo.findByIdAndDeletedFalse(partyDTO.id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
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
        PartialUpdateUtil.updateIfNotNull(partyDTO.getStateId(), existingParty::setState);
        PartialUpdateUtil.updateBooleanIfNotNull(partyDTO.isFavourite(), existingParty::setFavourite);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getProfileImage(), existingParty::setProfileImage);
        PartialUpdateUtil.updateIfNotNull(updateList(existingParty.getSegmentIds(), partyDTO.getSegmentIds()), existingParty::setSegmentIds);
        PartialUpdateUtil.updateBooleanIfNotNull(partyDTO.isBlock(), existingParty::setBlock);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getTallyPartyLedger(), existingParty::setTallyPartyLedger);
        PartialUpdateUtil.updateIfNotNull(partyDTO.getTallyPartyState(), existingParty::setTallyPartyState);

        try {
            if (!StringUtils.hasLength(existingParty.getProfileImage())) {
                existingParty.setProfileImage(baseUrl + "/media/party.jpeg");
            }
            existingParty = partyRepo.save(existingParty);
        } catch (Exception e) {
            log.error("Error while updating broker", e);
            throw new AppException(massagesUtil.languageProcess("PartyService.updateBroker.AppException.message", null));
        }
        return mapFromPartyEntityForPurchase(existingParty);
    }

    public PartyDto deleteParty(Long id) throws EntityNotFoundException {
        Party party = partyRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
        party.setDeleted(true);
        partyRepo.save(party);
        return mapFromPartyEntityForPurchase(party);
    }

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
        return mapFromPartyEntityForPurchase(finalParty);
    }

    public ContainWithPageInformation getAllParty(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Party> partyPage = partyRepo.findAllAndPurchaseSupplierTrue(pageable);

        List<PartyDto> partyList = partyPage.getContent().stream()
                .map(party -> {
                    PartyDto dto = mapFromPartyEntityForPurchase(party);

                    // Map brokers
                    dto.setBrokers(
                            brokerRepo.findAllByIdAndPurchaseSupplierTrue(party.getBrokerIds()).stream()
                                    .map(this::mapFromBrokerEntityForPurchase)
                                    .toList()
                    );

                    // Map segments if present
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


    public PartyDto partGetById(Long id) throws EntityNotFoundException {
        Party party = partyRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));

        PartyDto dto = mapFromPartyEntityForPurchase(party);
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

    private List<PartyDto> getAllFavoriteParty(Long stateId) {
        if (stateId != null) {
            return partyRepo.findAllByFavouriteAndStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(true, stateId).stream().map(
                    m -> {
                        PartyDto dto = mapFromPartyEntityForPurchase(m);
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
                        PartyDto dto = mapFromPartyEntityForPurchase(m);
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

    public List<PartyDto> getAllParty(Long stateId) {
        if (stateId != null) {
            return partyRepo.findAllByStateAndBlockFalseAndPurchaseSupplierTrueAndDeletedFalse(stateId).stream().map(
                    m -> {
                        PartyDto dto = mapFromPartyEntityForPurchase(m);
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
            return partyRepo.findAllByBlockFalseAndPurchaseSupplierTrueAndDeletedFalse().stream().map(
                    m -> {
                        PartyDto dto = mapFromPartyEntityForPurchase(m);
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

    // Segmentation Service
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


    public ContainWithPageInformation getSegmentation(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Segmentation> segmentationPage = segmentationRepo.findAllByPurchaseSupplierTrueAndDeletedFalse(pageable);

        List<SegmentationDTO> segmentationList = segmentationPage.getContent().stream()
                .map(this::mapFromSegmentEntityForPurchase)
                .toList();

        return new ContainWithPageInformation(
                segmentationList,
                new Pagination(segmentationPage.getNumber(), segmentationPage.getTotalElements(), segmentationPage.getTotalPages())
        );
    }

    public SegmentationDTO segmentGetById(Long id) throws EntityNotFoundException {
        Segmentation segmentation = segmentationRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null)));
        return mapFromSegmentEntityForPurchase(segmentation);
    }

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

    // Global Function
    public Map<String, Object> getAllFavoriteBrokerPartyAndSegmentation(Long stateId) {
        return Map.of(
                "broker", getAllFavoriteBroker(stateId),
                "party", getAllFavoriteParty(stateId),
                "segmentation", getAllFavoriteSegmentation()
        );
    }

    public Map<String, Object> getAllBrokerPartyAndSegmentation(Long stateId) {
        return Map.of(
                "broker", getAllBroker(stateId),
                "party", getAllParty(stateId),
                "segmentation", getAllSegmentation()
        );
    }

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