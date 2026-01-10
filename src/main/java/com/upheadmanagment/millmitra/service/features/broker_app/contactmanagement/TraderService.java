/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.contactmanagement;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.repository.contactmanagement.CustomerRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * TraderService - Service class for managing Retailers.
 *
 * @implNote Trader uses Party ID as primary key (shared primary key mapping).
 * @since 17-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TraderService extends BrokerAppBaseService {

    private final CustomerRepo customerRepo;

    /**
     * getAllTraders - Retrieves a paginated list of all active Traders.
     *
     * @param page it uses for pagination it represents page number
     * @param size it uses for pagination it represents size of page
     * @return returns CustomResponseWithPage containing list of TraderDto and pagination info
     */
    public CustomResponseWithPage<List<CustomerDto>, Object> getAllTraders(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

        Page<Customer> customerPage = customerRepo.findAllByTraderTrueAndDeletedFalse(pageable);

        List<CustomerDto> partyList = customerPage.getContent().stream()
                .map(this::mapFromCustomerEntityForSales)
                .toList();

        return new CustomResponseWithPage<>(
                partyList,
                new Pagination(
                        customerPage.getNumber(),
                        customerPage.getTotalElements(),
                        customerPage.getTotalPages()
                ),
                null
        );
    }

    /**
     * createTrader - Creates a trader from an existing Party.
     * <p>
     * Logic:
     * 1. Fetch Party by ID
     * 2. Validate Party exists
     * 3. Ensure Trader does not already exist for Party
     * 4. Create and save Trader using shared primary key
     *
     * @param customerId ID of the Customer
     */
    @Transactional
    public CustomerDto createTrader(Long customerId) {
        AtomicReference<Customer> customer = new AtomicReference<>(Customer.builder().build());
        customerRepo.findByIdAndDeletedFalse(customerId).ifPresent(customerEntity -> {
            customerEntity.setTrader(true);
            customer.set(customerRepo.save(customerEntity));
        });
        return this.mapFromCustomerEntityForSales(customer.get());
    }

    /**
     * deleteTrader - Deletes a trader by Party ID.
     *
     * @param customerId Customer ID / Trader ID
     */
    @Transactional
    public CustomerDto deleteTrader(Long customerId) {
        AtomicReference<Customer> customer = new AtomicReference<>(Customer.builder().build());
        customerRepo.findByIdAndDeletedFalse(customerId).ifPresent(customerEntity -> {
            customerEntity.setTrader(false);
            customer.set(customerRepo.save(customerEntity));
        });
        return this.mapFromCustomerEntityForSales(customer.get());
    }
}
