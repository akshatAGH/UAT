/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.contactmanagement;

import com.upheadmanagment.millmitra.dto.features.broker_app.helper.CustomResponseWithPage;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.CustomerDto;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.contactmanagement.CustomerSalesManager;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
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

    /**
     * getAllTraders - Retrieves a paginated list of all active Traders based on role.
     *
     * @param page it uses for pagination it represents page number
     * @param size it uses for pagination it represents size of page
     * @return returns CustomResponseWithPage containing list of TraderDto and pagination info
     */
    public CustomResponseWithPage<List<CustomerDto>, Object> getAllTraders(int page, int size, String search) throws AppException, InvalidArgumentException {
        Pageable pageable = PageRequest.of(page, size);
        User user = userAuthProvider.getUser();
        AuthUserDetails userDetails = userAuthProvider.getUserDetails();

        boolean hasSearch = search != null && !search.isBlank();
        Page<Customer> customerPage;
        if (userDetails.getRoles().contains(Roles.ADMIN.name()) || userDetails.getRoles().contains(Roles.SALE_HEAD.name())) {
            customerPage = hasSearch
                    ? customerRepo.searchAllByDeletedFalse(search, pageable)
                    : customerRepo.findAllByDeletedFalse(pageable);
        } else if (userDetails.getRoles().contains(Roles.SALE_MANAGER.name())) {
            List<Long> assignedCustomerIds = customerSalesManagerRepo.findAllBySalesManagerIdAndDeletedFalse(user.getId())
                    .stream()
                    .map(CustomerSalesManager::getCustomerId)
                    .toList();
            customerPage = customerRepo.findAllByIdInAndDeletedFalse(assignedCustomerIds, pageable);
        } else {
            // Default for others
            customerPage = hasSearch
                    ? customerRepo.searchAllByDeletedFalse(search, pageable)
                    : customerRepo.findAllByDeletedFalse(pageable);
        }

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

    /**
     * assignSalesManager - Assigns a single sales manager to a trader.
     *
     * @param traderId       ID of the Trader
     * @param salesManagerId ID of the Sales Manager (User)
     * @return Updated CustomerDto with sales manager assignment
     */
    @SneakyThrows
    @Transactional
    public CustomerDto assignSalesManager(Long traderId, Long salesManagerId) {
        // Validate trader exists
        Customer trader = customerRepo.findByIdAndDeletedFalse(traderId)
                .orElseThrow(() -> new InvalidArgumentException("Trader not found with ID: " + traderId));

        if (!trader.isTrader()) {
            throw new InvalidArgumentException("Customer is not a trader");
        }

        // Validate sales manager exists
        userRepo.findById(salesManagerId)
                .orElseThrow(() -> new InvalidArgumentException("Sales Manager not found with ID: " + salesManagerId));

        // Check if assignment already exists
        if (!customerSalesManagerRepo.existsByCustomerIdAndSalesManagerIdAndDeletedFalse(traderId, salesManagerId)) {
            CustomerSalesManager assignment = CustomerSalesManager.builder()
                    .customerId(traderId)
                    .salesManagerId(salesManagerId)
                    .build();
            customerSalesManagerRepo.save(assignment);
        }

        return this.mapFromCustomerEntityForSales(trader);
    }

    /**
     * assignMultipleSalesManagers - Assigns multiple sales managers to a trader.
     *
     * @param traderId        ID of the Trader
     * @param salesManagerIds List of Sales Manager IDs
     * @return Updated CustomerDto with sales manager assignments
     */
    @SneakyThrows
    @Transactional
    public CustomerDto assignMultipleSalesManagers(Long traderId, List<Long> salesManagerIds) {
        // Validate trader exists
        Customer trader = customerRepo.findByIdAndDeletedFalse(traderId)
                .orElseThrow(() -> new InvalidArgumentException("Trader not found with ID: " + traderId));

        if (!trader.isTrader()) {
            throw new InvalidArgumentException("Customer is not a trader");
        }

        // Assign each sales manager
        for (Long salesManagerId : salesManagerIds) {
            if (userRepo.existsById(salesManagerId) &&
                    !customerSalesManagerRepo.existsByCustomerIdAndSalesManagerIdAndDeletedFalse(traderId, salesManagerId)) {
                CustomerSalesManager assignment = CustomerSalesManager.builder()
                        .customerId(traderId)
                        .salesManagerId(salesManagerId)
                        .build();
                customerSalesManagerRepo.save(assignment);
            }
        }

        return this.mapFromCustomerEntityForSales(trader);
    }

    /**
     * unassignSalesManager - Removes a sales manager assignment from a trader.
     *
     * @param traderId       ID of the Trader
     * @param salesManagerId ID of the Sales Manager to remove
     * @return Updated CustomerDto
     */
    @SneakyThrows
    @Transactional
    public CustomerDto unassignSalesManager(Long traderId, Long salesManagerId) {
        Customer trader = customerRepo.findByIdAndDeletedFalse(traderId)
                .orElseThrow(() -> new InvalidArgumentException("Trader not found with ID: " + traderId));

        customerSalesManagerRepo.findByCustomerIdAndSalesManagerIdAndDeletedFalse(traderId, salesManagerId)
                .ifPresent(assignment -> {
                    assignment.setDeleted(true);
                    customerSalesManagerRepo.save(assignment);
                });

        return this.mapFromCustomerEntityForSales(trader);
    }

    /**
     * updateSalesManagers - Updates the complete list of sales managers for a trader.
     * Removes old assignments and creates new ones.
     *
     * @param traderId        ID of the Trader
     * @param salesManagerIds New list of Sales Manager IDs
     * @return Updated CustomerDto
     */
    @SneakyThrows
    @Transactional
    public CustomerDto updateSalesManagers(Long traderId, List<Long> salesManagerIds) {
        // Validate trader exists
        Customer trader = customerRepo.findByIdAndDeletedFalse(traderId)
                .orElseThrow(() -> new InvalidArgumentException("Trader not found with ID: " + traderId));

        if (!trader.isTrader()) {
            throw new InvalidArgumentException("Customer is not a trader");
        }

        // Remove all existing assignments
        List<CustomerSalesManager> existingAssignments = customerSalesManagerRepo
                .findAllByCustomerIdAndDeletedFalse(traderId);
        existingAssignments.forEach(assignment -> {
            assignment.setDeleted(true);
            customerSalesManagerRepo.save(assignment);
        });

        // Create new assignments
        if (salesManagerIds != null && !salesManagerIds.isEmpty()) {
            for (Long salesManagerId : salesManagerIds) {
                if (userRepo.existsById(salesManagerId)) {
                    CustomerSalesManager assignment = CustomerSalesManager.builder()
                            .customerId(traderId)
                            .salesManagerId(salesManagerId)
                            .build();
                    customerSalesManagerRepo.save(assignment);
                }
            }
        }

        return this.mapFromCustomerEntityForSales(trader);
    }
}
