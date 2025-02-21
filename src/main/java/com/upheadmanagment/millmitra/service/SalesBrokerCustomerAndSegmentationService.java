/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.BrokerDTO;
import com.upheadmanagment.millmitra.dto.CustomerDto;
import com.upheadmanagment.millmitra.dto.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.dto.SegmentationDTO;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.dto.records.SaudaSummery;
import com.upheadmanagment.millmitra.entity.Broker;
import com.upheadmanagment.millmitra.entity.Customer;
import com.upheadmanagment.millmitra.entity.ProductSaudaResponse;
import com.upheadmanagment.millmitra.entity.Segmentation;
import com.upheadmanagment.millmitra.enums.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.LanguageDetect;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

@Slf4j
@Service
public class SalesBrokerCustomerAndSegmentationService {
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private BhaavResponseRepo bhaavResponseRepo;
    @Autowired
    private SMSRecordRepo smsRecordRepo;
    @Autowired
    private CustomerRepo customerRepo;
    @Autowired
    private SegmentationRepo segmentationRepo;
    @Autowired
    private StateService stateService;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;

    //    Broker Service
    @Transactional
    public BrokerDTO createBroker(BrokerDTO brokerDTO) throws AppException, EntityNotFoundException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        if (!stateRepo.existsById(brokerDTO.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
        }
        Broker broker = brokerRepo.findByWhatsappNumber(brokerDTO.getWhatsappNumber()).orElse(modelMapper.map(brokerDTO, Broker.class));
        broker.setSalesSupplier(true);
        try {
            if (!StringUtils.hasLength(broker.getProfileImage())) {
                broker.setProfileImage(baseUrl + "/media/broker.jpeg");
            }
            broker.setState(brokerDTO.getStateId());
            broker = brokerRepo.save(broker);
        } catch (Exception e) {
            log.error("Error while saving broker", e);
            throw new AppException(massagesUtil.languageProcess("BrokerService.createBroker.AppException.message", null));
        }
        return mapFromBrokerEntity(broker);
    }

    @Transactional
    public BrokerDTO updateBroker(BrokerDTO brokerDTO) throws EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Broker existingBroker = brokerRepo.findById(brokerDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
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

        if (!StringUtils.hasLength(existingBroker.getProfileImage())) {
            existingBroker.setProfileImage(baseUrl + "/media/broker.jpeg");
        }
        existingBroker = brokerRepo.save(existingBroker);
        return mapFromBrokerEntity(existingBroker);
    }

    @Transactional
    public BrokerDTO addBrokerInSegments(BrokerDTO brokerDTO) throws EntityNotFoundException {
        Broker broker = brokerRepo.findById(brokerDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        segmentationRepo.saveAll(segmentationRepo.findAllByIdAndSalesSupplierTrue(brokerDTO.getSegmentIds()).stream().peek(
                segmentation -> {
                    if (segmentation.isBrokerId())
                        segmentation.setIds(updateList(segmentation.getIds(), broker.getId()));
                    else
                        brokerDTO.getSegmentIds().remove(segmentation.getId());
                }
        ).toList());

        PartialUpdateUtil.updateIfNotNull(updateList(broker.getSegmentIds(), brokerDTO.getSegmentIds()), broker::setSegmentIds);
        Broker finalBroker = brokerRepo.save(broker);
        return mapFromBrokerEntity(finalBroker);
    }

    public ContainWithPageInformation getAllBroker(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Broker> brokerPage = brokerRepo.findAllAndSalesSupplierTrue(pageable);

        List<BrokerDTO> brokerDTOS = brokerPage.getContent().stream().map(m -> {
            BrokerDTO dto = mapFromBrokerEntity(m);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntity).toList());
            return dto;
        }).toList();
        return new ContainWithPageInformation(brokerDTOS, new Pagination(brokerPage.getNumber(), brokerPage.getTotalElements(), brokerPage.getTotalPages()));
    }

    public BrokerDTO getBrokerById(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        BrokerDTO dto = mapFromBrokerEntity(broker);
        if (broker.getSegmentIds() != null)
            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(broker.getSegmentIds()).stream().map(this::mapFromSegmentEntity).toList());
        return dto;
    }

    private List<BrokerDTO> getAllFavoriteBroker(Long stateId) {
        if (stateId != null) {
            return brokerRepo.findAllByIsFavouriteAndStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true, stateId).stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntity(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntity).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return brokerRepo.findAllByIsFavouriteAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true).stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntity(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntity).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    public List<BrokerDTO> getAllBroker(Long stateId) {
        if (stateId != null) {
            return brokerRepo.findAllByStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(stateId).stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntity(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntity
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return brokerRepo.findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalseAndDeletedFalse().stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntity(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntity
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    // Customer Service
    @Transactional
    public CustomerDto createCustomer(CustomerDto CustomerDto) throws AppException, EntityNotFoundException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        if (!stateRepo.existsById(CustomerDto.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null));
        }
        Customer Customer = customerRepo.findByWhatsappNumber(CustomerDto.getWhatsappNumber()).orElse(modelMapper.map(CustomerDto, Customer.class));
        Customer.setSalesSupplier(true);
        try {
            if (!StringUtils.hasLength(Customer.getProfileImage())) {
                Customer.setProfileImage(baseUrl + "/media/customer.png");
            }
            Customer = customerRepo.save(Customer);
        } catch (Exception e) {
            log.error("Error while saving broker", e);
            throw new AppException(massagesUtil.languageProcess("CustomerService.createBroker.AppException.message", null));
        }
        return mapFromCustomerEntity(Customer);
    }

    @Transactional
    public CustomerDto updateCustomer(CustomerDto CustomerDTO) throws EntityNotFoundException, AppException, InvalidArgumentException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Customer existingCustomer = customerRepo.findById(CustomerDTO.id)
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });

        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getName(), existingCustomer::setName);
        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getNameHindi(), existingCustomer::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getAddress(), existingCustomer::setAddress);
        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getAddressHindi(), existingCustomer::setAddressHindi);
        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getContactNumber(), existingCustomer::setContactNumber);
        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getWhatsappNumber(), existingCustomer::setWhatsappNumber);
        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getStateId(), existingCustomer::setState);
        PartialUpdateUtil.updateBooleanIfNotNull(CustomerDTO.isFavourite(), existingCustomer::setFavourite);
        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getProfileImage(), existingCustomer::setProfileImage);
        PartialUpdateUtil.updateIfNotNull(updateList(existingCustomer.getSegmentIds(), CustomerDTO.getSegmentIds()), existingCustomer::setSegmentIds);
        PartialUpdateUtil.updateBooleanIfNotNull(CustomerDTO.isBlock(), existingCustomer::setBlock);

        try {
            if (!StringUtils.hasLength(existingCustomer.getProfileImage())) {
                existingCustomer.setProfileImage(baseUrl + "/media/customer.png");
            }
            existingCustomer = customerRepo.save(existingCustomer);
        } catch (Exception e) {
            log.error("Error while updating broker", e);
            throw new AppException(massagesUtil.languageProcess("CustomerService.updateBroker.AppException.message", null));
        }
        return mapFromCustomerEntity(existingCustomer);
    }

    public CustomerDto deleteCustomer(Long id) throws EntityNotFoundException {
        Customer Customer = customerRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        Customer.setDeleted(true);
        customerRepo.save(Customer);
        return mapFromCustomerEntity(Customer);
    }

    @Transactional
    public CustomerDto addCustomerInSegments(CustomerDto CustomerDTO) throws EntityNotFoundException {
        Customer existingCustomer = customerRepo.findById(CustomerDTO.getId())
                .orElseThrow(() -> {
                    try {
                        return new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null));
                    } catch (InvalidArgumentException e) {
                        throw new RuntimeException(e);
                    }
                });
        segmentationRepo.saveAll(segmentationRepo.findAllByIdAndSalesSupplierTrue(CustomerDTO.getSegmentIds()).stream().peek(
                segmentation -> {
                    if (segmentation.isCustomerId())
                        segmentation.setIds(updateList(segmentation.getIds(), existingCustomer.getId()));
                    else
                        CustomerDTO.getSegmentIds().remove(segmentation.getId());
                }
        ).toList());

        PartialUpdateUtil.updateIfNotNull(updateList(existingCustomer.getSegmentIds(), CustomerDTO.getSegmentIds()), existingCustomer::setSegmentIds);

        Customer finalCustomer = customerRepo.save(existingCustomer);
        return mapFromCustomerEntity(finalCustomer);
    }

    public ContainWithPageInformation getAllCustomer(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Customer> CustomerPage = customerRepo.findAllAndSalesSupplierTrue(pageable);

        List<CustomerDto> CustomerList = CustomerPage.getContent().stream().map(m -> {
            CustomerDto dto = mapFromCustomerEntity(m);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                        this::mapFromSegmentEntity
                ).toList());
            return dto;
        }).toList();

        return new ContainWithPageInformation(CustomerList, new Pagination(CustomerPage.getNumber(), CustomerPage.getTotalElements(), CustomerPage.getTotalPages()));
    }

    public CustomerDto customerGetById(Long id) throws EntityNotFoundException {
        Customer Customer = customerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        CustomerDto dto = mapFromCustomerEntity(Customer);
        if (Customer.getSegmentIds() != null)
            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(Customer.getSegmentIds()).stream().map(
                    this::mapFromSegmentEntity
            ).toList());
        return dto;
    }

    private List<CustomerDto> getAllFavoriteCustomer(Long stateId) {
        if (stateId != null) {
            return customerRepo.findAllByIsFavouriteAndStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true, stateId).stream().map(
                    m -> {
                        CustomerDto dto = this.mapFromCustomerEntity(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntity
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return customerRepo.findAllByIsFavouriteAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true).stream().map(
                    m -> {
                        CustomerDto dto = this.mapFromCustomerEntity(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntity
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    public List<CustomerDto> getAllCustomer(Long stateId) {
        if (stateId != null) {
            return customerRepo.findAllByStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(stateId).stream().map(
                    m -> {
                        CustomerDto dto = mapFromCustomerEntity(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntity
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return customerRepo.findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalse().stream().map(
                    m -> {
                        CustomerDto dto = mapFromCustomerEntity(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntity
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    // Segmentation Service
    @Transactional
    public SegmentationDTO createSegmentation(SegmentationDTO segmentationDTO) throws InvalidArgumentException, AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Segmentation segmentation = modelMapper.map(segmentationDTO, Segmentation.class);
        segmentation.setSalesSupplier(true);
        try {
            if (!StringUtils.hasLength(segmentation.getProfilePic())) {
                segmentation.setProfilePic(baseUrl + "/media/segment.jpeg");
            }

            Segmentation savedSegmentation = segmentationRepo.save(segmentation);
            if (savedSegmentation.isCustomerId()) {
                customerRepo.saveAll(customerRepo.findAllByIdAndSalesSupplierTrue(savedSegmentation.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), savedSegmentation.getId()))).toList());
            } else if (savedSegmentation.isBrokerId()) {
                brokerRepo.saveAll(brokerRepo.findAllByIdAndSalesSupplierTrue(savedSegmentation.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), savedSegmentation.getId()))).toList());
            }
            return mapFromSegmentEntity(savedSegmentation);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("SegmentationService.createSegmentationDTO.AppException.message", null));
        }
    }

    @Transactional
    public SegmentationDTO updateSegmentation(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getGroupName(), oldSegmentationData::setGroupName);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getGroupNameHindi(), oldSegmentationData::setGroupNameHindi);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getDescription(), oldSegmentationData::setDescription);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getDescriptionHindi(), oldSegmentationData::setDescriptionHindi);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getProfilePic(), oldSegmentationData::setProfilePic);
        PartialUpdateUtil.updateIfNotNull(segmentationDTO.getIds(), oldSegmentationData::setIds);
        PartialUpdateUtil.updateBooleanIfNotNull(segmentationDTO.isCustomerId(), oldSegmentationData::setCustomerId);
        PartialUpdateUtil.updateBooleanIfNotNull(segmentationDTO.isBrokerId(), oldSegmentationData::setBrokerId);
        PartialUpdateUtil.updateBooleanIfNotNull(segmentationDTO.isFavorite(), oldSegmentationData::setFavorite);

        if (oldSegmentationData.isCustomerId()) {
            customerRepo.saveAll(customerRepo.findAllByIdAndSalesSupplierTrue(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        } else if (oldSegmentationData.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllByIdAndSalesSupplierTrue(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        }
        if (!StringUtils.hasLength(oldSegmentationData.getProfilePic())) {
            oldSegmentationData.setProfilePic(baseUrl + "/media/segment.jpeg");
        }
        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);
        return mapFromSegmentEntity(updatedSegmentation);
    }

    @Transactional
    public SegmentationDTO addIdsInSegment(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        List<Long> allIds = updateList(oldSegmentationData.getIds(), segmentationDTO.getIds());

        PartialUpdateUtil.updateIfNotNull(allIds, oldSegmentationData::setIds);

        if (oldSegmentationData.isCustomerId()) {
            customerRepo.saveAll(customerRepo.findAllByIdAndSalesSupplierTrue(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        } else if (oldSegmentationData.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllByIdAndSalesSupplierTrue(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        }
        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);
        return mapFromSegmentEntity(updatedSegmentation);
    }

    @Transactional
    public SegmentationDTO removeIdFromSegment(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });

        List<Long> allIds = removeList(oldSegmentationData.getIds(), segmentationDTO.getIds().get(0));

        PartialUpdateUtil.updateIfNotNull(allIds, oldSegmentationData::setIds);


        if (oldSegmentationData.isCustomerId()) {
            Optional<Customer> CustomerOptional = customerRepo.findById(segmentationDTO.getIds().get(0));
            CustomerOptional.ifPresent(Customer -> {
                Customer.setSegmentIds(removeList(Customer.getSegmentIds(), oldSegmentationData.getId()));
                customerRepo.save(Customer);
            });
        } else if (oldSegmentationData.isBrokerId()) {
            Optional<Broker> brokerOptional = brokerRepo.findById(segmentationDTO.getIds().get(0));
            brokerOptional.ifPresent(broker -> {
                broker.setSegmentIds(removeList(broker.getSegmentIds(), oldSegmentationData.getId()));
                brokerRepo.save(broker);
            });
        }

        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);
        return mapFromSegmentEntity(updatedSegmentation);
    }

    @Transactional
    public SegmentationDTO deleteSegmentation(Long id) throws EntityNotFoundException {

        Segmentation segmentation = segmentationRepo.findById(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        segmentation.setDeleted(true);
        segmentationRepo.save(segmentation);
        if (segmentation.isCustomerId()) {
            customerRepo.saveAll(customerRepo.findAllByIdAndSalesSupplierTrue(segmentation.getIds()).stream().peek(e -> e.setSegmentIds(removeList(e.getSegmentIds(), segmentation.getId()))).toList());
        } else if (segmentation.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllByIdAndSalesSupplierTrue(segmentation.getIds()).stream().peek(e -> e.setSegmentIds(removeList(e.getSegmentIds(), segmentation.getId()))).toList());
        }
        return mapFromSegmentEntity(segmentation);
    }

    public ContainWithPageInformation getSegmentation(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Segmentation> segmentationPage = segmentationRepo.findAllAndSalesSupplierTrue(pageable);
        List<SegmentationDTO> segmentationList = segmentationPage.getContent().stream()
                .map(this::mapFromSegmentEntity)
                .toList();

        return new ContainWithPageInformation(segmentationList, new Pagination(segmentationPage.getNumber(), segmentationPage.getTotalElements(), segmentationPage.getTotalPages()));
    }

    public SegmentationDTO segmentGetById(Long id) throws EntityNotFoundException {
        Segmentation segmentation = segmentationRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        return mapFromSegmentEntity(segmentation);
    }

    public Map<String, List<SegmentationDTO>> getAllSegmentation() {
        List<SegmentationDTO> customerSegmentationList = segmentationRepo.findAllByCustomerIdAndSalesSupplierTrueAndDeletedFalse(true).stream().map(
                this::mapFromSegmentEntity
        ).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByBrokerIdAndSalesSupplierTrueAndDeletedFalse(true).stream().map(
                this::mapFromSegmentEntity).toList();

        return Map.of(
                "customerSegmentationList", customerSegmentationList,
                "brokerSegmentationList", brokerSegmentationList
        );
    }

    private Map<String, List<SegmentationDTO>> getAllFavoriteSegmentation() {
        List<SegmentationDTO> customerSegmentationList = segmentationRepo.findAllByFavoriteAndCustomerIdAndSalesSupplierTrueAndDeletedFalse(true, true).stream().map(this::mapFromSegmentEntity).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByFavoriteAndBrokerIdAndSalesSupplierTrueAndDeletedFalse(true, true).stream().map(this::mapFromSegmentEntity).toList();

        return Map.of(
                "customerSegmentationList", customerSegmentationList,
                "brokerSegmentationList", brokerSegmentationList
        );
    }

    public List<SegmentationDTO> getAllSegmentsWithStatus(Long brokerId, Long customerId) throws InvalidArgumentException {
        // Step 1: Check if both brokerId and CustomerId are provided
        if (brokerId == null && customerId == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("BrokerCustomerAndSegmentationService.getAllSegmentsWithStatus.InvalidArgumentException", null));  // TODO: change massage
        }
        List<Segmentation> segments;
        // Fetch segments based on brokerId or CustomerId
        if (brokerId != null) {
            segments = segmentationRepo.findAllByBrokerIdAndSalesSupplierTrueAndDeletedFalse(true);
        } else {
            segments = segmentationRepo.findAllByCustomerIdAndSalesSupplierTrueAndDeletedFalse(true);
        }
        return segments.stream()
                .map(this::mapFromSegmentEntity)
                .toList();
    }

    // Global Function
    public Map<String, Object> getAllFavoriteBrokerCustomerAndSegmentation(Long stateId) {
        return Map.of(
                "broker", getAllFavoriteBroker(stateId),
                "customer", getAllFavoriteCustomer(stateId),
                "segmentation", getAllFavoriteSegmentation()
        );
    }

    public Map<String, Object> getAlleBrokerCustomerAndSegmentation(Long stateId) {
        return Map.of(
                "broker", getAllBroker(stateId),
                "customer", getAllCustomer(stateId),
                "segmentation", getAllSegmentation()
        );
    }

    public Map<String, Object> getAlleBrokerCustomerWithProductSaudaResponse() {
        List<Broker> brokerList = brokerRepo.findAllByDeletedFalse();
        List<Customer> customerList = customerRepo.findAllByDeletedFalse();

        List<BrokerDTO> brokerDTOList = brokerList.stream().map(broker -> {
            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);

            List<ProductSaudaResponseDTO> saudaResponses = productSaudaResponseRepo
                    .findAllByBrokerIdAndOfficerStatusAndDeletedFalse(broker.getId(), ProductResponse.SCHEDULED)
                    .stream()
                    .map(productSaudaResponse -> modelMapper.map(productSaudaResponse, ProductSaudaResponseDTO.class))
                    .toList();

            brokerDTO.setProductSaudaResponses(saudaResponses);
            return brokerDTO;
        }).toList();

        List<CustomerDto> customerDTOList = customerList.stream().map(customer -> {
            CustomerDto customerDTO = modelMapper.map(customer, CustomerDto.class);

            List<ProductSaudaResponseDTO> saudaResponses = productSaudaResponseRepo
                    .findAllByCustomerIdAndOfficerStatusAndDeletedFalse(customer.getId(), ProductResponse.SCHEDULED)
                    .stream()
                    .map(productSaudaResponse -> modelMapper.map(productSaudaResponse, ProductSaudaResponseDTO.class))
                    .toList();

            customerDTO.setProductSaudaResponses(saudaResponses);
            return customerDTO;
        }).toList();

        brokerDTOList = brokerDTOList.stream().filter(brokerDTO -> !brokerDTO.getProductSaudaResponses().isEmpty()).toList();
        customerDTOList = customerDTOList.stream().filter(customerDTO -> !customerDTO.getProductSaudaResponses().isEmpty()).toList();

        return Map.of(
                "broker", brokerDTOList,
                "customer", customerDTOList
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

    public BrokerDTO deleteBroker(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> {
            try {
                return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
            } catch (InvalidArgumentException e) {
                throw new RuntimeException(e);
            }
        });
        broker.setDeleted(true);
        brokerRepo.save(broker);
        return mapFromBrokerEntity(broker);
    }

    private List<Long> removeList(List<Long> Ids, Long removeId) {
        if (removeId == null && Ids == null) {
            return List.of();
        } else if (Ids == null) {
            return new ArrayList<>();
        } else if (removeId == null) {
            return new ArrayList<>();
        } else {
            HashSet<Long> brokerIdSet = new HashSet<>(Ids);
            brokerIdSet.remove(removeId);
            return new ArrayList<>(brokerIdSet);
        }
    }

    public CustomerDto mapFromCustomerEntity(Customer Customer) {
        CustomerDto response = modelMapper.map(Customer, CustomerDto.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setStateName(stateService.mapFromEntity(stateService.getStateFromCache(Customer.getState())));
        SaudaSummery saudaReport = getSaudaReport(Customer.getId(), false);
        response.setTotalSauda((long) saudaReport.saudaCount());
        response.setTotalPrice(saudaReport.totalSaudaAmount());
        return response;
    }

    public BrokerDTO mapFromBrokerEntity(Broker broker) {
        BrokerDTO response = modelMapper.map(broker, BrokerDTO.class);
        response.setName(LanguageDetect.getFieldValue(response, "name"));
        response.setAddress(LanguageDetect.getFieldValue(response, "address"));
        response.setStateName(stateService.mapFromEntity(stateService.getStateFromCache(broker.getState())));
        SaudaSummery saudaReport = getSaudaReport(broker.getId(), true);
        response.setTotalSauda((long) saudaReport.saudaCount());
        response.setTotalPrice(saudaReport.totalSaudaAmount());
        return response;
    }

    public SegmentationDTO mapFromSegmentEntity(Segmentation segmentation) {
        SegmentationDTO segmentationDTO = modelMapper.map(segmentation, SegmentationDTO.class);
        segmentationDTO.setGroupName(LanguageDetect.getFieldValue(segmentationDTO, "groupName"));
        segmentationDTO.setDescription(LanguageDetect.getFieldValue(segmentationDTO, "description"));
        if (segmentationDTO.isCustomerId()) {
            List<CustomerDto> CustomerList = customerRepo.findAllByIdAndSalesSupplierTrue(segmentationDTO.getIds()).stream()
                    .map(this::mapFromCustomerEntity).toList();
            segmentationDTO.setCustomer(CustomerList);
        } else if (segmentationDTO.isBrokerId()) {
            List<BrokerDTO> brokerList = brokerRepo.findAllByIdAndSalesSupplierTrue(segmentationDTO.getIds()).stream()
                    .map(this::mapFromBrokerEntity).toList();
            segmentationDTO.setBroker(brokerList);
        }
        return segmentationDTO;
    }

    private SaudaSummery getSaudaReport(Long merchantId, boolean isBroker) {
        List<ProductSaudaResponse> saudaBooks;
        if (isBroker) {
            saudaBooks = Stream.concat(
                    productSaudaResponseRepo.findAllByBrokerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.SCHEDULED).stream(),
                    productSaudaResponseRepo.findAllByBrokerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.DISPATCHED).stream()
            ).distinct().toList();
        } else {
            saudaBooks = Stream.concat(
                    productSaudaResponseRepo.findAllByCustomerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.SCHEDULED).stream(),
                    productSaudaResponseRepo.findAllByCustomerIdAndOfficerStatusAndDeletedFalse(merchantId, ProductResponse.DISPATCHED).stream()
            ).distinct().toList();
        }
        BigDecimal totalAmount = saudaBooks.stream()
                .map(e -> StringUtils.hasLength(e.getType()) && e.getType().equalsIgnoreCase("BAG") ?
                        Objects.requireNonNullElse(e.getSupplierRequestPrice(), BigDecimal.ZERO).multiply(Objects.requireNonNullElse(e.getQuantityPerBag(), BigDecimal.ZERO)) :
                        Objects.requireNonNullElse(e.getSupplierRequestPrice(), BigDecimal.ZERO).multiply(Objects.requireNonNullElse(e.getQuantityPerQuintal(), BigDecimal.ZERO)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SaudaSummery(saudaBooks.size(), totalAmount);
    }
}