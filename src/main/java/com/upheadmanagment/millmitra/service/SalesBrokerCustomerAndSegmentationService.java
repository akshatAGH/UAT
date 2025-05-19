/*
 *  Copyright (c) Uphead Management 2025.  All rights reserved.
 *  No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 *  including photocopying, recording, or other electronic or mechanical methods.
 *
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.*;
import com.upheadmanagment.millmitra.dto.records.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.records.Pagination;
import com.upheadmanagment.millmitra.entity.Broker;
import com.upheadmanagment.millmitra.entity.Customer;
import com.upheadmanagment.millmitra.entity.Party;
import com.upheadmanagment.millmitra.entity.Segmentation;
import com.upheadmanagment.millmitra.enums.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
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
public class SalesBrokerCustomerAndSegmentationService extends BaseService {
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private CustomerRepo customerRepo;
    @Autowired
    private SegmentationRepo segmentationRepo;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;

    /**
     * updatePartyLanguagePreferenceByWhatsappNumber - Updates the language preference of a party by WhatsApp number.
     * <p>
     * Logic:
     * This method retrieves a customer by WhatsApp number, updates their language preference, and saves the changes.
     *
     * @param whatsappNumber     The WhatsApp number of the customer.
     * @param languagePreference The new language preference to be set.
     * @return The updated customer as a CustomerDto.
     * @throws EntityNotFoundException If the customer is not found.
     */
    public CustomerDto updatePartyLanguagePreferenceByWhatsappNumber(String whatsappNumber, String languagePreference) throws EntityNotFoundException {
        Customer customer = customerRepo.findByWhatsappNumber(whatsappNumber).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null)));
        customer.setLanguagePreference(languagePreference);
        customerRepo.save(customer);
        return mapFromCustomerEntityForSales(customer);
    }

    /**
     * createBroker - Creates a new broker.
     * <p>
     * Logic:
     * This method validates the state ID, maps the DTO to an entity, sets default values, and saves the broker.
     *
     * @param brokerDTO The DTO containing broker details.
     * @return The created broker as a BrokerDTO.
     * @throws AppException            If an error occurs while saving the broker.
     * @throws EntityNotFoundException If the state ID is not found.
     */
    //    Broker Service
    @Transactional
    public BrokerDTO createBroker(BrokerDTO brokerDTO) throws AppException, EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        if (!stateRepo.existsById(brokerDTO.getStateId())) {
            throw new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
        }
        Broker broker = brokerRepo.findByWhatsappNumber(brokerDTO.getWhatsappNumber()).orElse(modelMapper.map(brokerDTO, Broker.class));
        broker.setSalesSupplier(true);
        broker.setLanguagePreference("en");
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
        return mapFromBrokerEntityForSales(broker);
    }

    /**
     * updateBroker - Updates an existing broker.
     * <p>
     * Logic:
     * This method retrieves a broker by ID, updates its fields, and saves the changes.
     *
     * @param brokerDTO The DTO containing updated broker details.
     * @return The updated broker as a BrokerDTO.
     * @throws EntityNotFoundException If the broker is not found.
     */
    @Transactional
    public BrokerDTO updateBroker(BrokerDTO brokerDTO) throws EntityNotFoundException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Broker existingBroker = brokerRepo.findById(brokerDTO.id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));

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
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getLanguagePreference(), existingBroker::setLanguagePreference);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedRegion(), existingBroker::setAssociatedRegion);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedRegion(), existingBroker::setAssociatedRegion);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedPriceMillForSales(), existingBroker::setAssociatedPriceMillForSales);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedPriceMillForPurchase(), existingBroker::setAssociatedPriceMillForPurchase);

        if (!StringUtils.hasLength(existingBroker.getProfileImage())) {
            existingBroker.setProfileImage(baseUrl + "/media/broker.jpeg");
        }
        existingBroker = brokerRepo.save(existingBroker);
        return mapFromBrokerEntityForSales(existingBroker);
    }

    /**
     * addBrokerInSegments - Adds a broker to segments.
     * <p>
     * Logic:
     * This method retrieves a broker by ID, updates its segment IDs, and saves the changes.
     *
     * @param brokerDTO The DTO containing broker and segment details.
     * @return The updated broker as a BrokerDTO.
     * @throws EntityNotFoundException If the broker is not found.
     */
    @Transactional
    public BrokerDTO addBrokerInSegments(BrokerDTO brokerDTO) throws EntityNotFoundException {
        Broker broker = brokerRepo.findById(brokerDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));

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
        return mapFromBrokerEntityForSales(finalBroker);
    }

    /**
     * getAllBroker - Retrieves all brokers with pagination.
     * <p>
     * Logic:
     * This method fetches all brokers, maps them to DTOs, and includes pagination details.
     *
     * @param page The page number to retrieve.
     * @param size The number of items per page.
     * @return A ContainWithPageInformation object containing the list of brokers and pagination details.
     */
    public ContainWithPageInformation getAllBroker(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Broker> brokerPage = brokerRepo.findAllAndSalesSupplierTrue(pageable);

        List<BrokerDTO> brokerDTOS = brokerPage.getContent().stream().map(m -> {
            BrokerDTO dto = mapFromBrokerEntityForSales(m);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
            return dto;
        }).toList();
        return new ContainWithPageInformation(brokerDTOS, new Pagination(brokerPage.getNumber(), brokerPage.getTotalElements(), brokerPage.getTotalPages()));
    }

    /**
     * getBrokerById - Retrieves a broker by ID.
     * <p>
     * Logic:
     * This method fetches a broker by ID and maps it to a DTO.
     *
     * @param id The ID of the broker to retrieve.
     * @return The broker as a BrokerDTO.
     * @throws EntityNotFoundException If the broker is not found.
     */
    public BrokerDTO getBrokerById(Long id) throws EntityNotFoundException {
        Broker broker = brokerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> {
            return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
        });

        BrokerDTO dto = mapFromBrokerEntityForSales(broker);
        if (broker.getSegmentIds() != null)
            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(broker.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
        return dto;
    }

    /**
     * getAllFavoriteBroker - Retrieves all favorite brokers.
     *
     * @param stateId
     * @return
     */
    private List<BrokerDTO> getAllFavoriteBroker(Long stateId) {
        if (stateId != null) {
            return brokerRepo.findAllByFavouriteAndStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true, stateId).stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntityForSales(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return brokerRepo.findAllByFavouriteAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true).stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntityForSales(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    /**
     * getAllBroker - Retrieves all brokers.
     *
     * @param stateId
     * @return
     */
    public List<BrokerDTO> getAllBroker(Long stateId) {
        if (stateId != null) {
            return brokerRepo.findAllByStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(stateId).stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntityForSales(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntityForSales
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return brokerRepo.findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalseAndDeletedFalse().stream().map(
                    m -> {
                        BrokerDTO dto = mapFromBrokerEntityForSales(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntityForSales
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    /**
     * createCustomer - Creates a new customer.
     * <p>
     * Logic:
     * This method validates the state ID, maps the DTO to an entity, sets default values, and saves the customer.
     *
     * @param customerDto The DTO containing customer details.
     * @return The created customer as a CustomerDto.
     * @throws AppException            If an error occurs while saving the customer.
     * @throws EntityNotFoundException If the state ID is not found.
     */
    // Customer Service
    @Transactional
    public CustomerDto createCustomer(CustomerDto CustomerDto) throws AppException, EntityNotFoundException {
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
            Customer.setLanguagePreference("en");
            Customer = customerRepo.save(Customer);
        } catch (Exception e) {
            log.error("Error while saving broker", e);
            throw new AppException(massagesUtil.languageProcess("CustomerService.createBroker.AppException.message", null));
        }
        return mapFromCustomerEntityForSales(Customer);
    }

    /**
     * updateCustomer - Updates an existing customer.
     * <p>
     * Logic:
     * This method retrieves a customer by ID, updates its fields, and saves the changes.
     *
     * @param customerDTO The DTO containing updated customer details.
     * @return The updated customer as a CustomerDto.
     * @throws EntityNotFoundException If the customer is not found.
     * @throws AppException            If an error occurs while updating the customer.
     */
    @Transactional
    public CustomerDto updateCustomer(CustomerDto CustomerDTO) throws EntityNotFoundException, AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Customer existingCustomer = customerRepo.findById(CustomerDTO.id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null)));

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
        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getLanguagePreference(), existingCustomer::setLanguagePreference);
        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getAssociatedRegion(), existingCustomer::setAssociatedRegion);
        PartialUpdateUtil.updateIfNotNull(CustomerDTO.getAssociatedPriceMillForSales(), existingCustomer::setAssociatedPriceMillForSales);

        try {
            if (!StringUtils.hasLength(existingCustomer.getProfileImage())) {
                existingCustomer.setProfileImage(baseUrl + "/media/customer.png");
            }
            existingCustomer = customerRepo.save(existingCustomer);
        } catch (Exception e) {
            log.error("Error while updating broker", e);
            throw new AppException(massagesUtil.languageProcess("CustomerService.updateBroker.AppException.message", null));
        }
        return mapFromCustomerEntityForSales(existingCustomer);
    }

    /**
     * deleteCustomer - Deletes a customer.
     * <p>
     * Logic:
     * This method retrieves a customer by ID, marks it as deleted, and saves the changes.
     *
     * @param id The ID of the customer to delete.
     * @return The deleted customer as a CustomerDto.
     * @throws EntityNotFoundException If the customer is not found.
     */
    public CustomerDto deleteCustomer(Long id) throws EntityNotFoundException {
        Customer Customer = customerRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null)));
        Customer.setDeleted(true);
        customerRepo.save(Customer);
        return mapFromCustomerEntityForSales(Customer);
    }

    /**
     * addCustomerInSegments - Adds a customer to segments.
     * <p>
     * Logic:
     * This method retrieves a customer by ID, updates its segment IDs, and saves the changes.
     *
     * @param customerDTO The DTO containing customer and segment details.
     * @return The updated customer as a CustomerDto.
     * @throws EntityNotFoundException If the customer is not found.
     */
    @Transactional
    public CustomerDto addCustomerInSegments(CustomerDto CustomerDTO) throws EntityNotFoundException {
        Customer existingCustomer = customerRepo.findById(CustomerDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null)));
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
        return mapFromCustomerEntityForSales(finalCustomer);
    }

    /**
     * getAllCustomer - Retrieves all customers with pagination.
     * <p>
     * Logic:
     * This method fetches all customers, maps them to DTOs, and includes pagination details.
     *
     * @param page The page number to retrieve.
     * @param size The number of items per page.
     * @return A ContainWithPageInformation object containing the list of customers and pagination details.
     */
    public ContainWithPageInformation getAllCustomer(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Customer> CustomerPage = customerRepo.findAllAndSalesSupplierTrue(pageable);

        List<CustomerDto> CustomerList = CustomerPage.getContent().stream().map(m -> {
            CustomerDto dto = mapFromCustomerEntityForSales(m);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                        this::mapFromSegmentEntityForSales
                ).toList());
            return dto;
        }).toList();

        return new ContainWithPageInformation(CustomerList, new Pagination(CustomerPage.getNumber(), CustomerPage.getTotalElements(), CustomerPage.getTotalPages()));
    }

    /**
     * customerGetById - Retrieves a customer by ID.
     * <p>
     * Logic:
     * This method fetches a customer by ID and maps it to a DTO.
     *
     * @param id The ID of the customer to retrieve.
     * @return The customer as a CustomerDto.
     * @throws EntityNotFoundException If the customer is not found.
     */
    public CustomerDto customerGetById(Long id) throws EntityNotFoundException {
        Customer Customer = customerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null)));

        CustomerDto dto = mapFromCustomerEntityForSales(Customer);
        if (Customer.getSegmentIds() != null)
            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(Customer.getSegmentIds()).stream().map(
                    this::mapFromSegmentEntityForSales
            ).toList());
        return dto;
    }

    /**
     * getAllFavoriteCustomer - Retrieves all favorite customers.
     *
     * @param stateId
     * @return
     */
    private List<CustomerDto> getAllFavoriteCustomer(Long stateId) {
        if (stateId != null) {
            return customerRepo.findAllByFavouriteAndStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true, stateId).stream().map(
                    m -> {
                        CustomerDto dto = this.mapFromCustomerEntityForSales(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntityForSales
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return customerRepo.findAllByFavouriteAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true).stream().map(
                    m -> {
                        CustomerDto dto = this.mapFromCustomerEntityForSales(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntityForSales
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    /**
     * getAllCustomer - Retrieves all customers.
     *
     * @param stateId
     * @return
     */
    public List<CustomerDto> getAllCustomer(Long stateId) {
        if (stateId != null) {
            return customerRepo.findAllByStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(stateId).stream().map(
                    m -> {
                        CustomerDto dto = mapFromCustomerEntityForSales(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntityForSales
                            ).toList());
                        return dto;
                    }
            ).toList();
        } else {
            return customerRepo.findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalse().stream().map(
                    m -> {
                        CustomerDto dto = mapFromCustomerEntityForSales(m);
                        if (m.getSegmentIds() != null)
                            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(
                                    this::mapFromSegmentEntityForSales
                            ).toList());
                        return dto;
                    }
            ).toList();
        }
    }

    /**
     * createSegmentation - Creates a new segmentation.
     * <p>
     * Logic:
     * This method maps the DTO to an entity, sets default values, and saves the segmentation.
     *
     * @param segmentationDTO The DTO containing segmentation details.
     * @return The created segmentation as a SegmentationDTO.
     * @throws InvalidArgumentException If the input is invalid.
     * @throws AppException             If an error occurs while saving the segmentation.
     */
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
            return mapFromSegmentEntityForSales(savedSegmentation);
        } catch (Exception e) {
            throw new AppException(massagesUtil.languageProcess("SegmentationService.createSegmentationDTO.AppException.message", null));
        }
    }

    /**
     * updateSegmentation - Updates an existing segmentation.
     * <p>
     * Logic:
     * This method retrieves a segmentation by ID, updates its fields, and saves the changes.
     *
     * @param segmentationDTO The DTO containing updated segmentation details.
     * @return The updated segmentation as a SegmentationDTO.
     * @throws EntityNotFoundException If the segmentation is not found.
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
        return mapFromSegmentEntityForSales(updatedSegmentation);
    }

    /**
     * addIdsInSegment - Adds IDs to a segmentation.
     * <p>
     * Logic:
     * This method retrieves a segmentation by ID, updates its IDs, and saves the changes.
     *
     * @param segmentationDTO The DTO containing segmentation and IDs details.
     * @return The updated segmentation as a SegmentationDTO.
     * @throws EntityNotFoundException If the segmentation is not found.
     */
    @Transactional
    public SegmentationDTO addIdsInSegment(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null)));

        List<Long> allIds = updateList(oldSegmentationData.getIds(), segmentationDTO.getIds());

        PartialUpdateUtil.updateIfNotNull(allIds, oldSegmentationData::setIds);

        if (oldSegmentationData.isCustomerId()) {
            customerRepo.saveAll(customerRepo.findAllByIdAndSalesSupplierTrue(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        } else if (oldSegmentationData.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllByIdAndSalesSupplierTrue(oldSegmentationData.getIds()).stream().peek(e -> e.setSegmentIds(updateList(e.getSegmentIds(), oldSegmentationData.getId()))).toList());
        }
        Segmentation updatedSegmentation = segmentationRepo.save(oldSegmentationData);
        return mapFromSegmentEntityForSales(updatedSegmentation);
    }

    /**
     * removeIdFromSegment - Removes an ID from a segmentation.
     * <p>
     * Logic:
     * This method retrieves a segmentation by ID, removes the specified ID, and saves the changes.
     *
     * @param segmentationDTO The DTO containing segmentation and ID details.
     * @return The updated segmentation as a SegmentationDTO.
     * @throws EntityNotFoundException If the segmentation is not found.
     */
    @Transactional
    public SegmentationDTO removeIdFromSegment(SegmentationDTO segmentationDTO) throws EntityNotFoundException {
        Segmentation oldSegmentationData = segmentationRepo.findById(segmentationDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null)));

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
        return mapFromSegmentEntityForSales(updatedSegmentation);
    }

    /**
     * deleteSegmentation - Deletes a segmentation.
     * <p>
     * Logic:
     * This method retrieves a segmentation by ID, marks it as deleted, and saves the changes.
     *
     * @param id The ID of the segmentation to delete.
     * @return The deleted segmentation as a SegmentationDTO.
     * @throws EntityNotFoundException If the segmentation is not found.
     */
    @Transactional
    public SegmentationDTO deleteSegmentation(Long id) throws EntityNotFoundException {

        Segmentation segmentation = segmentationRepo.findById(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null)));
        segmentation.setDeleted(true);
        segmentationRepo.save(segmentation);
        if (segmentation.isCustomerId()) {
            customerRepo.saveAll(customerRepo.findAllByIdAndSalesSupplierTrue(segmentation.getIds()).stream().peek(e -> e.setSegmentIds(removeList(e.getSegmentIds(), segmentation.getId()))).toList());
        } else if (segmentation.isBrokerId()) {
            brokerRepo.saveAll(brokerRepo.findAllByIdAndSalesSupplierTrue(segmentation.getIds()).stream().peek(e -> e.setSegmentIds(removeList(e.getSegmentIds(), segmentation.getId()))).toList());
        }
        return mapFromSegmentEntityForSales(segmentation);
    }

    /**
     * getSegmentation - Retrieves all segmentations with pagination.
     * <p>
     * Logic:
     * This method fetches all segmentations, maps them to DTOs, and includes pagination details.
     *
     * @param page The page number to retrieve.
     * @param size The number of items per page.
     * @return A ContainWithPageInformation object containing the list of segmentations and pagination details.
     */
    public ContainWithPageInformation getSegmentation(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Segmentation> segmentationPage = segmentationRepo.findAllAndSalesSupplierTrue(pageable);
        List<SegmentationDTO> segmentationList = segmentationPage.getContent().stream()
                .map(this::mapFromSegmentEntityForSales)
                .toList();

        return new ContainWithPageInformation(segmentationList, new Pagination(segmentationPage.getNumber(), segmentationPage.getTotalElements(), segmentationPage.getTotalPages()));
    }

    /**
     * segmentGetById - Retrieves a segmentation by ID.
     * <p>
     * Logic:
     * This method fetches a segmentation by ID and maps it to a DTO.
     *
     * @param id The ID of the segmentation to retrieve.
     * @return The segmentation as a SegmentationDTO.
     * @throws EntityNotFoundException If the segmentation is not found.
     */
    public SegmentationDTO segmentGetById(Long id) throws EntityNotFoundException {
        Segmentation segmentation = segmentationRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SegmentationService.global.EntityNotFoundException.message", null)));
        return mapFromSegmentEntityForSales(segmentation);
    }

    public Map<String, List<SegmentationDTO>> getAllSegmentation() {
        List<SegmentationDTO> customerSegmentationList = segmentationRepo.findAllByCustomerIdAndSalesSupplierTrueAndDeletedFalse(true).stream().map(
                this::mapFromSegmentEntityForSales
        ).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByBrokerIdAndSalesSupplierTrueAndDeletedFalse(true).stream().map(
                this::mapFromSegmentEntityForSales).toList();

        return Map.of(
                "customerSegmentationList", customerSegmentationList,
                "brokerSegmentationList", brokerSegmentationList
        );
    }

    private Map<String, List<SegmentationDTO>> getAllFavoriteSegmentation() {
        List<SegmentationDTO> customerSegmentationList = segmentationRepo.findAllByFavoriteAndCustomerIdAndSalesSupplierTrueAndDeletedFalse(true, true).stream().map(this::mapFromSegmentEntityForSales).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByFavoriteAndBrokerIdAndSalesSupplierTrueAndDeletedFalse(true, true).stream().map(this::mapFromSegmentEntityForSales).toList();

        return Map.of(
                "customerSegmentationList", customerSegmentationList,
                "brokerSegmentationList", brokerSegmentationList
        );
    }

    /**
     * getAllSegmentsWithStatus - Retrieves all segments with status based on broker or customer ID.
     * <p>
     * Logic:
     * This method fetches segments based on the provided broker or customer ID and maps them to DTOs.
     *
     * @param brokerId   The ID of the broker.
     * @param customerId The ID of the customer.
     * @return A list of segments as SegmentationDTOs.
     * @throws InvalidArgumentException If both brokerId and customerId are null.
     */
    public List<SegmentationDTO> getAllSegmentsWithStatus(Long brokerId, Long customerId) throws InvalidArgumentException {
        // Step 1: Check if both brokerId and CustomerId are provided
        if (brokerId == null && customerId == null) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("BrokerCustomerAndSegmentationService.getAllSegmentsWithStatus.InvalidArgumentException", null));
        }
        List<Segmentation> segments;
        // Fetch segments based on brokerId or CustomerId
        if (brokerId != null) {
            segments = segmentationRepo.findAllByBrokerIdAndSalesSupplierTrueAndDeletedFalse(true);
        } else {
            segments = segmentationRepo.findAllByCustomerIdAndSalesSupplierTrueAndDeletedFalse(true);
        }
        return segments.stream()
                .map(this::mapFromSegmentEntityForSales)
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
        Broker broker = brokerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));
        broker.setDeleted(true);
        brokerRepo.save(broker);
        return mapFromBrokerEntityForSales(broker);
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
}