/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.contactmanagement;

import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.helper.BrokerCustomerPagedResponse;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.BrokerDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.SegmentationDTO;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.contactmanagement.Segmentation;
import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaResponse;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.CustomerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.SegmentationRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.OpenSalesSaudaRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.ProductSaudaResponseRepo;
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
import java.util.stream.Collectors;

@Slf4j
@Service
public class SalesBrokerCustomerAndSegmentationService extends BaseService {
    @Autowired
    private OpenSalesSaudaRepo openSalesSaudaRepo;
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
    @Autowired
    private FeatureSource featureSource;

    /**
     * Generates a 14-digit demo WhatsApp number based on the current timestamp.
     * Used when no real WhatsApp number is provided during entity creation.
     *
     * @return A 14-digit demo number string prefixed with "9".
     */
    private String generateDemoWhatsappNumber() {
        return "9" + System.currentTimeMillis();
    }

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
     */
    //    Broker Service
    @Transactional
    public BrokerDTO createBroker(BrokerDTO brokerDTO) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        // Generate a 14-digit demo number if whatsapp number is not provided
        if (!StringUtils.hasLength(brokerDTO.getWhatsappNumber())) {
            brokerDTO.setWhatsappNumber(generateDemoWhatsappNumber());
            log.info("No WhatsApp number provided for broker '{}', assigned demo number: {}", brokerDTO.getName(), brokerDTO.getWhatsappNumber());
        }
        Broker broker = brokerRepo.findByWhatsappNumber(brokerDTO.getWhatsappNumber()).orElse(modelMapper.map(brokerDTO, Broker.class));
        broker.setSalesSupplier(true);
        broker.setLanguagePreference("en");
        broker.setTallyBrokerCodeSales(brokerDTO.getTallyBrokerCode());
        if (!StringUtils.hasLength(broker.getProfileImage())) {
            broker.setProfileImage(baseUrl + "/media/broker.jpeg");
        }
        broker = brokerRepo.save(broker);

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
        Broker existingBroker = brokerRepo.findById(brokerDTO.id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));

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
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getLanguagePreference(), existingBroker::setLanguagePreference);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedRegion(), existingBroker::setAssociatedRegion);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedRegion(), existingBroker::setAssociatedRegion);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedPriceMillForSales(), existingBroker::setAssociatedPriceMillForSales);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getAssociatedPriceMillForPurchase(), existingBroker::setAssociatedPriceMillForPurchase);
        PartialUpdateUtil.updateIfNotNull(brokerDTO.getTallyBrokerCode(), existingBroker::setTallyBrokerCodeSales);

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

        segmentationRepo.saveAll(segmentationRepo.findAllByIdAndSalesSupplierTrue(brokerDTO.getSegmentIds()).stream().peek(segmentation -> {
            if (segmentation.isBrokerId()) segmentation.setIds(updateList(segmentation.getIds(), broker.getId()));
            else brokerDTO.getSegmentIds().remove(segmentation.getId());
        }).toList());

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

    public ContainWithPageInformation getAllBroker(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size);
        String finalSearch = (search != null) ? search.trim() : null;
        boolean retailerFilterEnabled = featureSource.isEnabled("feature.broker.retailer_filter.enabled");
        Page<Broker> brokerPage;
        if (retailerFilterEnabled) {
            brokerPage = (finalSearch != null && !finalSearch.isEmpty())
                    ? brokerRepo.searchAllBySalesSupplierTrueAndRetailerFalse(finalSearch, pageable)
                    : brokerRepo.findAllAndSalesSupplierTrueAndRetailerFalse(pageable);
        } else {
            brokerPage = (finalSearch != null && !finalSearch.isEmpty())
                    ? brokerRepo.searchAllBySalesSupplierTrue(finalSearch, pageable)
                    : brokerRepo.findAllAndSalesSupplierTrue(pageable);
        }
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
        Broker broker = brokerRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));

        BrokerDTO dto = mapFromBrokerEntityForSales(broker);
        if (broker.getSegmentIds() != null)
            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(broker.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
        return dto;
    }

    /**
     * getAllFavoriteBroker - Retrieves all favorite brokers filtered by state.
     * <p>
     * Logic:
     * If a state is provided, fetches brokers that are marked as favourite, not blocked,
     * sales-supplier enabled, and not deleted for the given state.
     * Otherwise, fetches all favourite, non-blocked, sales-supplier-enabled, non-deleted brokers.
     * Each broker's segments are resolved from {@code segmentationRepo} and mapped to DTOs.
     *
     * @param state The state name to filter brokers by. If {@code null}, no state filter is applied.
     * @return A list of {@link BrokerDTO} representing all matching favourite brokers.
     */
    private List<BrokerDTO> getAllFavoriteBroker(String state) {
        if (state != null) {
            return brokerRepo.findAllByFavouriteAndStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true, state).stream().map(m -> {
                BrokerDTO dto = mapFromBrokerEntityForSales(m);
                if (m.getSegmentIds() != null)
                    dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
                return dto;
            }).toList();
        } else {
            return brokerRepo.findAllByFavouriteAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true).stream().map(m -> {
                BrokerDTO dto = mapFromBrokerEntityForSales(m);
                if (m.getSegmentIds() != null)
                    dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
                return dto;
            }).toList();
        }
    }

    /**
     * getAllBroker - Retrieves all brokers filtered by state name and optional search keyword.
     * <p>
     * Logic:
     * If a search keyword is provided, performs a search query and optionally filters results by state.
     * If only a state is provided, fetches brokers filtered by state.
     * Otherwise, fetches all non-deleted, non-blocked, sales-supplier-enabled brokers.
     *
     * @param stateName The state name to filter brokers by. If {@code null} or blank, no state filter is applied.
     * @param search    Optional search keyword matched against broker name, contact number, and WhatsApp number.
     * @return A list of {@link BrokerDTO} representing all matching brokers with their resolved segments.
     */
    public List<BrokerDTO> getAllBroker(String stateName, String search) {
        boolean retailerFilterEnabled = featureSource.isEnabled("feature.broker.retailer_filter.enabled");
        List<Broker> brokers;
        if (retailerFilterEnabled) {
            if (search != null && !search.isBlank()) {
                brokers = brokerRepo.searchAllBySalesSupplierTrueAndRetailerFalseList(search);
                if (stateName != null && !stateName.isBlank()) {
                    brokers = brokers.stream().filter(b -> stateName.equalsIgnoreCase(b.getState())).toList();
                }
            } else if (stateName != null && !stateName.isBlank()) {
                brokers = brokerRepo.findAllByStateAndBlockFalseAndSalesSupplierTrueAndRetailerFalseAndDeletedFalse(stateName);
            } else {
                brokers = brokerRepo.findAllByBlockFalseAndSalesSupplierTrueAndRetailerFalseAndDeletedFalse();
            }
        } else {
            if (search != null && !search.isBlank()) {
                brokers = brokerRepo.searchAllBySalesSupplierTrueList(search);
                if (stateName != null && !stateName.isBlank()) {
                    brokers = brokers.stream().filter(b -> stateName.equalsIgnoreCase(b.getState())).toList();
                }
            } else if (stateName != null && !stateName.isBlank()) {
                brokers = brokerRepo.findAllByStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(stateName);
            } else {
                brokers = brokerRepo.findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalseAndDeletedFalse();
            }
        }
        return brokers.stream().map(m -> {
            BrokerDTO dto = mapFromBrokerEntityForSales(m);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
            return dto;
        }).toList();
    }

    /**
     * createCustomer - Creates a new customer.
     * <p>
     * Logic:
     * This method validates the state ID, maps the DTO to an entity, sets default values, and saves the customer.
     *
     * @param customerDto The DTO containing customer details.
     * @return The created customer as a customerDto.
     */
    // Customer Service
    @Transactional
    public CustomerDto createCustomer(CustomerDto customerDto) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        // Generate a 14-digit demo number if whatsapp number is not provided
        if (!StringUtils.hasLength(customerDto.getWhatsappNumber())) {
            customerDto.setWhatsappNumber(generateDemoWhatsappNumber());
            log.info("No WhatsApp number provided for customer '{}', assigned demo number: {}", customerDto.getName(), customerDto.getWhatsappNumber());
        }
        Customer customer = customerRepo.findByWhatsappNumber(customerDto.getWhatsappNumber()).orElse(modelMapper.map(customerDto, Customer.class));
        customer.setSalesSupplier(true);
        customer.setTallyPartyLedger(customerDto.getTallyPartyLedger());
        if (!StringUtils.hasLength(customer.getProfileImage())) {
            customer.setProfileImage(baseUrl + "/media/customer.png");
        }
        customer.setLanguagePreference("en");
        customer = customerRepo.save(customer);

        return mapFromCustomerEntityForSales(customer);
    }

    /**
     * updateCustomer - Updates an existing customer.
     * <p>
     * Logic:
     * This method retrieves a customer by ID, updates its fields, and saves the changes.
     *
     * @param customerDto The DTO containing updated customer details.
     * @return The updated customer as a CustomerDto.
     * @throws EntityNotFoundException If the customer is not found.
     * @throws AppException            If an error occurs while updating the customer.
     */
    @Transactional
    public CustomerDto updateCustomer(CustomerDto customerDto) throws EntityNotFoundException, AppException {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        Customer existingCustomer = customerRepo.findById(customerDto.id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null)));

        PartialUpdateUtil.updateIfNotNull(customerDto.getName(), existingCustomer::setName);
        PartialUpdateUtil.updateIfNotNull(customerDto.getNameHindi(), existingCustomer::setNameHindi);
        PartialUpdateUtil.updateIfNotNull(customerDto.getAddress(), existingCustomer::setAddress);
        PartialUpdateUtil.updateIfNotNull(customerDto.getAddressHindi(), existingCustomer::setAddressHindi);
        PartialUpdateUtil.updateIfNotNull(customerDto.getContactNumber(), existingCustomer::setContactNumber);
        PartialUpdateUtil.updateIfNotNull(customerDto.getWhatsappNumber(), existingCustomer::setWhatsappNumber);
        PartialUpdateUtil.updateIfNotNull(customerDto.getEmail(), existingCustomer::setEmail);
        PartialUpdateUtil.updateIfNotNull(customerDto.getState(), existingCustomer::setState);
        PartialUpdateUtil.updateIfNotNull(customerDto.getStateHindi(), existingCustomer::setStateHindi);
        PartialUpdateUtil.updateBooleanIfNotNull(customerDto.isFavourite(), existingCustomer::setFavourite);
        PartialUpdateUtil.updateIfNotNull(customerDto.getProfileImage(), existingCustomer::setProfileImage);
        PartialUpdateUtil.updateIfNotNull(updateList(existingCustomer.getSegmentIds(), customerDto.getSegmentIds()), existingCustomer::setSegmentIds);
        PartialUpdateUtil.updateBooleanIfNotNull(customerDto.isBlock(), existingCustomer::setBlock);
        PartialUpdateUtil.updateIfNotNull(customerDto.getLanguagePreference(), existingCustomer::setLanguagePreference);
        PartialUpdateUtil.updateIfNotNull(customerDto.getAssociatedRegion(), existingCustomer::setAssociatedRegion);
        PartialUpdateUtil.updateIfNotNull(customerDto.getAssociatedPriceMillForSales(), existingCustomer::setAssociatedPriceMillForSales);
        PartialUpdateUtil.updateIfNotNull(customerDto.getTallyPartyLedger(), existingCustomer::setTallyPartyLedger);
        PartialUpdateUtil.updateIfNotNull(customerDto.getPanNumber(), existingCustomer::setPanNumber);
        // allow updating gst number via partial update
        PartialUpdateUtil.updateIfNotNull(customerDto.getGstNumber(), existingCustomer::setGstNumber);
        PartialUpdateUtil.updateIfNotNull(customerDto.getLatitude(), existingCustomer::setLatitude);
        PartialUpdateUtil.updateIfNotNull(customerDto.getLongitude(), existingCustomer::setLongitude);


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
     * @param customerDto The DTO containing customer and segment details.
     * @return The updated customer as a CustomerDto.
     * @throws EntityNotFoundException If the customer is not found.
     */
    @Transactional
    public CustomerDto addCustomerInSegments(CustomerDto customerDto) throws EntityNotFoundException {
        Customer existingCustomer = customerRepo.findById(customerDto.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("CustomerService.global.EntityNotFoundException.message", null)));
        segmentationRepo.saveAll(segmentationRepo.findAllByIdAndSalesSupplierTrue(customerDto.getSegmentIds()).stream().peek(segmentation -> {
            if (segmentation.isCustomerId())
                segmentation.setIds(updateList(segmentation.getIds(), existingCustomer.getId()));
            else customerDto.getSegmentIds().remove(segmentation.getId());
        }).toList());

        PartialUpdateUtil.updateIfNotNull(updateList(existingCustomer.getSegmentIds(), customerDto.getSegmentIds()), existingCustomer::setSegmentIds);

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

    public ContainWithPageInformation getAllCustomer(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size);
        String finalSearch = (search != null) ? search.trim() : null;
        Page<Customer> customerPage = (finalSearch != null && !finalSearch.isEmpty())
                ? customerRepo.searchAllBySalesSupplierTrue(finalSearch, pageable)
                : customerRepo.findAllAndSalesSupplierTrue(pageable);
        List<CustomerDto> customerList = customerPage.getContent().stream().map(m -> {
            CustomerDto dto = mapFromCustomerEntityForSales(m);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
            return dto;
        }).toList();
        return new ContainWithPageInformation(customerList, new Pagination(customerPage.getNumber(), customerPage.getTotalElements(), customerPage.getTotalPages()));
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
            dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(Customer.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
        return dto;
    }

    /**
     * getAllFavoriteCustomer - Retrieves all favorite customers filtered by state.
     * <p>
     * Logic:
     * If a state is provided, fetches customers that are marked as favourite, not blocked,
     * sales-supplier enabled, and not deleted for the given state.
     * Otherwise, fetches all favourite, non-blocked, sales-supplier-enabled, non-deleted customers.
     * Each customer's segments are resolved from {@code segmentationRepo} and mapped to DTOs.
     *
     * @param state The state name to filter customers by. If {@code null} or blank, no state filter is applied.
     * @return A list of {@link CustomerDto} representing all matching favourite customers.
     */
    private List<CustomerDto> getAllFavoriteCustomer(String state) {
        if (StringUtils.hasLength(state)) {
            return customerRepo.findAllByFavouriteAndStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true, state).stream().map(m -> {
                CustomerDto dto = this.mapFromCustomerEntityForSales(m);
                if (m.getSegmentIds() != null)
                    dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
                return dto;
            }).toList();
        } else {
            return customerRepo.findAllByFavouriteAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(true).stream().map(m -> {
                CustomerDto dto = this.mapFromCustomerEntityForSales(m);
                if (m.getSegmentIds() != null)
                    dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
                return dto;
            }).toList();
        }
    }

    /**
     * getAllCustomer - Retrieves all customers.
     *
     * @param state as String
     * @return List of CustomerDto
     */

    public List<CustomerDto> getAllCustomer(String state, String search) {
        List<Customer> customers;
        if (search != null && !search.isBlank()) {
            customers = customerRepo.searchAllBySalesSupplierTrueList(search);
            if (state != null && !state.isBlank()) {
                customers = customers.stream().filter(c -> state.equalsIgnoreCase(c.getState())).toList();
            }
        } else if (state != null && !state.isBlank()) {
            customers = customerRepo.findAllByStateAndBlockFalseAndSalesSupplierTrueAndDeletedFalse(state);
        } else {
            customers = customerRepo.findAllByBlockFalseAndSalesSupplierTrueAndDeletedFalse();
        }
        return customers.stream().map(m -> {
            CustomerDto dto = mapFromCustomerEntityForSales(m);
            if (m.getSegmentIds() != null)
                dto.setSegments(segmentationRepo.findAllByIdAndSalesSupplierTrue(m.getSegmentIds()).stream().map(this::mapFromSegmentEntityForSales).toList());
            return dto;
        }).toList();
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

    public ContainWithPageInformation getSegmentation(int page, int size, String search) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Segmentation> segmentationPage = (search != null && !search.isBlank())
                ? segmentationRepo.searchAllBySalesSupplierTrue(search, pageable)
                : segmentationRepo.findAllAndSalesSupplierTrue(pageable);
        List<SegmentationDTO> segmentationList = segmentationPage.getContent().stream().map(this::mapFromSegmentEntityForSales).toList();
        return new ContainWithPageInformation(segmentationList, new Pagination(segmentationPage.getNumber(), segmentationPage.getTotalElements(), segmentationPage.getTotalPages()));
    }

    public Map<String, List<SegmentationDTO>> getAllSegmentation(String search) {
        if (search != null && !search.isBlank()) {
            List<SegmentationDTO> all = segmentationRepo.searchAllBySalesSupplierTrueList(search).stream().map(this::mapFromSegmentEntityForSales).toList();
            List<SegmentationDTO> customerList = all.stream().filter(SegmentationDTO::isCustomerId).toList();
            List<SegmentationDTO> brokerList = all.stream().filter(SegmentationDTO::isBrokerId).toList();
            return Map.of("customerSegmentationList", customerList, "brokerSegmentationList", brokerList);
        }
        return getAllSegmentation();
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
        List<SegmentationDTO> customerSegmentationList = segmentationRepo.findAllByCustomerIdAndSalesSupplierTrueAndDeletedFalse(true).stream().map(this::mapFromSegmentEntityForSales).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByBrokerIdAndSalesSupplierTrueAndDeletedFalse(true).stream().map(this::mapFromSegmentEntityForSales).toList();

        return Map.of("customerSegmentationList", customerSegmentationList, "brokerSegmentationList", brokerSegmentationList);
    }

    private Map<String, List<SegmentationDTO>> getAllFavoriteSegmentation() {
        List<SegmentationDTO> customerSegmentationList = segmentationRepo.findAllByFavoriteAndCustomerIdAndSalesSupplierTrueAndDeletedFalse(true, true).stream().map(this::mapFromSegmentEntityForSales).toList();

        List<SegmentationDTO> brokerSegmentationList = segmentationRepo.findAllByFavoriteAndBrokerIdAndSalesSupplierTrueAndDeletedFalse(true, true).stream().map(this::mapFromSegmentEntityForSales).toList();

        return Map.of("customerSegmentationList", customerSegmentationList, "brokerSegmentationList", brokerSegmentationList);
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
        return segments.stream().map(this::mapFromSegmentEntityForSales).toList();
    }

    // Global Function
    public Map<String, Object> getAllFavoriteBrokerCustomerAndSegmentation(String state) {
        return Map.of("broker", getAllFavoriteBroker(state), "customer", getAllFavoriteCustomer(state), "segmentation", getAllFavoriteSegmentation());
    }

    public Map<String, Object> getAlleBrokerCustomerAndSegmentation(String state) {
        return Map.of("broker", getAllBroker(state, null), "customer", getAllCustomer(state, null), "segmentation", getAllSegmentation(null));
    }

    //    public Map<String, Object> getAlleBrokerCustomerWithProductSaudaResponse() {
//        List<Broker> brokerList = brokerRepo.findAllByDeletedFalse();
//        List<Customer> customerList = customerRepo.findAllByDeletedFalse();
//
//        List<BrokerDTO> brokerDTOList = brokerList.stream().map(broker -> {
//            BrokerDTO brokerDTO = modelMapper.map(broker, BrokerDTO.class);
//
//            List<ProductSaudaResponseDTO> saudaResponses = productSaudaResponseRepo.findAllByBrokerIdAndOfficerStatusAndDeletedFalse(broker.getId(), ProductResponse.SCHEDULED).parallelStream().map(e -> {
//                ProductSaudaResponseDTO response = super.mapFromProductSaudaResponseEntity(e);
//                if (Objects.nonNull(response.getPurchaseOrderInformation())) {
//                    response.getPurchaseOrderInformation().setBroker(null);
//                    response.getPurchaseOrderInformation().setCustomer(null);
//                    response.setResponseBy(null);
//                }
//                return response;
//            }).toList();
//
//            brokerDTO.setProductSaudaResponses(saudaResponses);
//            return brokerDTO;
//        }).toList();
//
//        List<CustomerDto> customerDTOList = customerList.parallelStream().map(customer -> {
//            CustomerDto customerDTO = modelMapper.map(customer, CustomerDto.class);
//
//            List<ProductSaudaResponseDTO> saudaResponses = productSaudaResponseRepo.findAllByCustomerIdAndOfficerStatusAndDeletedFalse(customer.getId(), ProductResponse.SCHEDULED).stream().map(e -> {
//                ProductSaudaResponseDTO response = super.mapFromProductSaudaResponseEntity(e);
//                if (Objects.nonNull(response.getPurchaseOrderInformation())) {
//                    response.getPurchaseOrderInformation().setBroker(null);
//                    response.getPurchaseOrderInformation().setCustomer(null);
//                    response.setResponseBy(null);
//                }
//                return response;
//            }).toList();
//
//            customerDTO.setProductSaudaResponses(saudaResponses);
//            return customerDTO;
//        }).toList();
//
//        brokerDTOList = brokerDTOList.stream().filter(brokerDTO -> !brokerDTO.getProductSaudaResponses().isEmpty()).toList();
//        customerDTOList = customerDTOList.stream().filter(customerDTO -> !customerDTO.getProductSaudaResponses().isEmpty()).toList();
//
//        return Map.of("broker", brokerDTOList, "customer", customerDTOList);
//    }

    /**
     * getAlleBrokerCustomerWithProductSaudaResponse - Retrieves all brokers and customers that have at
     * least one SCHEDULED sauda response, with optional name/contact-number search and pagination.
     *
     * @param search optional keyword – matched against name, contactNumber, and whatsappNumber (case-insensitive)
     * @param page   zero-based page index
     * @param size   page size
     * @return Map with keys {@code "broker"} and {@code "customer"}, each holding a
     * {@link ContainWithPageInformation} with the paged list and pagination metadata.
     */
    public BrokerCustomerPagedResponse getAlleBrokerCustomerWithProductSaudaResponse(String search, int page, int size) {
        // 1. Fetch matching entities (search applied at DB level)
        List<Customer> customerList = StringUtils.hasLength(search)
                ? customerRepo.searchAllByDeletedFalseList(search)
                : customerRepo.findAllByDeletedFalse();

        List<Broker> brokerList = StringUtils.hasLength(search)
                ? brokerRepo.searchAllByDeletedFalseList(search)
                : brokerRepo.findAllByDeletedFalse();

        // 2. Extract IDs for batch sauda-response queries
        List<Long> customerIds = customerList.stream().map(Customer::getId).toList();
        List<Long> brokerIds = brokerList.stream().map(Broker::getId).toList();

        // 3. Batch-fetch all SCHEDULED sauda responses
        List<ProductSaudaResponse> customerSaudaResponses = customerIds.isEmpty() ? List.of()
                : productSaudaResponseRepo.findAllByCustomerIdInAndOfficerStatusAndDeletedFalse(customerIds, ProductResponse.SCHEDULED);
        List<ProductSaudaResponse> brokerSaudaResponses = brokerIds.isEmpty() ? List.of()
                : productSaudaResponseRepo.findAllByBrokerIdInAndOfficerStatusAndDeletedFalse(brokerIds, ProductResponse.SCHEDULED);

        // 4. Group responses by owner ID
        Map<Long, List<ProductSaudaResponse>> customerSaudaMap = customerSaudaResponses.stream()
                .collect(Collectors.groupingBy(ProductSaudaResponse::getCustomerId));
        Map<Long, List<ProductSaudaResponse>> brokerSaudaMap = brokerSaudaResponses.stream()
                .collect(Collectors.groupingBy(ProductSaudaResponse::getBrokerId));

        // 5. Map DTOs, filter to only those with at least one sauda
        List<CustomerDto> allCustomerDTOs = customerList.parallelStream()
                .map(customer -> modelMapper.map(customer, CustomerDto.class))
                .filter(dto -> customerSaudaMap.containsKey(dto.getId()))
                .toList();

        List<BrokerDTO> allBrokerDTOs = brokerList.parallelStream()
                .map(broker -> modelMapper.map(broker, BrokerDTO.class))
                .filter(dto -> brokerSaudaMap.containsKey(dto.getId()))
                .toList();

        // 6. In-memory pagination applied after "has-sauda" filter so counts are accurate
        int customerFrom = page * size;
        int customerTo = Math.min(customerFrom + size, allCustomerDTOs.size());
        List<CustomerDto> pagedCustomers = customerFrom < allCustomerDTOs.size()
                ? allCustomerDTOs.subList(customerFrom, customerTo)
                : List.of();
        long totalCustomerPages = size > 0 ? (long) Math.ceil((double) allCustomerDTOs.size() / size) : 0;

        int brokerFrom = page * size;
        int brokerTo = Math.min(brokerFrom + size, allBrokerDTOs.size());
        List<BrokerDTO> pagedBrokers = brokerFrom < allBrokerDTOs.size()
                ? allBrokerDTOs.subList(brokerFrom, brokerTo)
                : List.of();
        long totalBrokerPages = size > 0 ? (long) Math.ceil((double) allBrokerDTOs.size() / size) : 0;

        return new BrokerCustomerPagedResponse(
                Map.of("customer", pagedCustomers, "broker", pagedBrokers),
                Map.of(
                        "customer", new Pagination(page, allCustomerDTOs.size(), totalCustomerPages),
                        "broker", new Pagination(page, allBrokerDTOs.size(), totalBrokerPages)
                )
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

