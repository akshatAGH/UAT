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
 * DistributorService - Service class for managing Distributors.
 *
 * @implNote Distributor uses Party ID as primary key (shared primary key mapping).
 * @since 17-12-25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DistributorService extends BrokerAppBaseService {

    /**
     * getAllDistributors - Retrieves all distributors based on role restriction.
     *
     * @return List of distributors
     */
    public CustomResponseWithPage<List<CustomerDto>, Object> getAllDistributors(int page, int size, String search) throws AppException, InvalidArgumentException {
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
     * createDistributor - Creates a distributor from an existing Party.
     * <p>
     * Logic:
     * 1. Fetch Party by ID
     * 2. Validate Party exists
     * 3. Ensure Distributor does not already exist for Party
     * 4. Create and save Distributor using shared primary key
     *
     * @param customerId ID of the Party
     */
    @Transactional
    public CustomerDto createDistributor(Long customerId) {
        AtomicReference<Customer> customer = new AtomicReference<>(Customer.builder().build());
        customerRepo.findByIdAndDeletedFalse(customerId).ifPresent(customerEntity -> {
            customerEntity.setDistributor(true);
            customer.set(customerRepo.save(customerEntity));
        });
        return this.mapFromCustomerEntityForSales(customer.get());
    }

    /**
     * deleteDistributor - Deletes a distributor by Party ID.
     *
     * @param customerId Party ID / Distributor ID
     */
    @Transactional
    public CustomerDto deleteDistributor(Long customerId) {
        AtomicReference<Customer> customer = new AtomicReference<>(Customer.builder().build());
        customerRepo.findByIdAndDeletedFalse(customerId).ifPresent(customerEntity -> {
            customerEntity.setDistributor(false);
            customer.set(customerRepo.save(customerEntity));
        });
        return this.mapFromCustomerEntityForSales(customer.get());
    }

    /**
     * assignSalesManager - Assigns a single sales manager to a distributor.
     *
     * @param distributorId  ID of the Distributor
     * @param salesManagerId ID of the Sales Manager (User)
     * @return Updated CustomerDto with sales manager assignment
     */
    @SneakyThrows
    @Transactional
    public CustomerDto assignSalesManager(Long distributorId, Long salesManagerId) {
        // Validate distributor exists
        Customer distributor = customerRepo.findByIdAndDeletedFalse(distributorId)
                .orElseThrow(() -> new InvalidArgumentException("Distributor not found with ID: " + distributorId));

        if (!distributor.isDistributor()) {
            throw new InvalidArgumentException("Customer is not a distributor");
        }

        // Validate sales manager exists
        userRepo.findById(salesManagerId)
                .orElseThrow(() -> new InvalidArgumentException("Sales Manager not found with ID: " + salesManagerId));

        // Check if assignment already exists
        if (!customerSalesManagerRepo.existsByCustomerIdAndSalesManagerIdAndDeletedFalse(distributorId, salesManagerId)) {
            CustomerSalesManager assignment = CustomerSalesManager.builder()
                    .customerId(distributorId)
                    .salesManagerId(salesManagerId)
                    .build();
            customerSalesManagerRepo.save(assignment);
        }

        return this.mapFromCustomerEntityForSales(distributor);
    }

    /**
     * assignMultipleSalesManagers - Assigns multiple sales managers to a distributor.
     *
     * @param distributorId   ID of the Distributor
     * @param salesManagerIds List of Sales Manager IDs
     * @return Updated CustomerDto with sales manager assignments
     */
    @SneakyThrows
    @Transactional
    public CustomerDto assignMultipleSalesManagers(Long distributorId, List<Long> salesManagerIds) {
        // Validate distributor exists
        Customer distributor = customerRepo.findByIdAndDeletedFalse(distributorId)
                .orElseThrow(() -> new InvalidArgumentException("Distributor not found with ID: " + distributorId));

        if (!distributor.isDistributor()) {
            throw new InvalidArgumentException("Customer is not a distributor");
        }

        // Assign each sales manager
        for (Long salesManagerId : salesManagerIds) {
            if (userRepo.existsById(salesManagerId) &&
                    !customerSalesManagerRepo.existsByCustomerIdAndSalesManagerIdAndDeletedFalse(distributorId, salesManagerId)) {
                CustomerSalesManager assignment = CustomerSalesManager.builder()
                        .customerId(distributorId)
                        .salesManagerId(salesManagerId)
                        .build();
                customerSalesManagerRepo.save(assignment);
            }
        }

        return this.mapFromCustomerEntityForSales(distributor);
    }

    /**
     * unassignSalesManager - Removes a sales manager assignment from a distributor.
     *
     * @param distributorId  ID of the Distributor
     * @param salesManagerId ID of the Sales Manager to remove
     * @return Updated CustomerDto
     */
    @SneakyThrows
    @Transactional
    public CustomerDto unassignSalesManager(Long distributorId, Long salesManagerId) {
        Customer distributor = customerRepo.findByIdAndDeletedFalse(distributorId)
                .orElseThrow(() -> new InvalidArgumentException("Distributor not found with ID: " + distributorId));

        customerSalesManagerRepo.findByCustomerIdAndSalesManagerIdAndDeletedFalse(distributorId, salesManagerId)
                .ifPresent(assignment -> {
                    assignment.setDeleted(true);
                    customerSalesManagerRepo.save(assignment);
                });

        return this.mapFromCustomerEntityForSales(distributor);
    }

    /**
     * updateSalesManagers - Updates the complete list of sales managers for a distributor.
     * Removes old assignments and creates new ones.
     *
     * @param distributorId   ID of the Distributor
     * @param salesManagerIds New list of Sales Manager IDs
     * @return Updated CustomerDto
     */
    @SneakyThrows
    @Transactional
    public CustomerDto updateSalesManagers(Long distributorId, List<Long> salesManagerIds) {
        // Validate distributor exists
        Customer distributor = customerRepo.findByIdAndDeletedFalse(distributorId)
                .orElseThrow(() -> new InvalidArgumentException("Distributor not found with ID: " + distributorId));

        if (!distributor.isDistributor()) {
            throw new InvalidArgumentException("Customer is not a distributor");
        }

        // Remove all existing assignments
        List<CustomerSalesManager> existingAssignments = customerSalesManagerRepo
                .findAllByCustomerIdAndDeletedFalse(distributorId);
        existingAssignments.forEach(assignment -> {
            assignment.setDeleted(true);
            customerSalesManagerRepo.save(assignment);
        });

        // Create new assignments
        if (salesManagerIds != null && !salesManagerIds.isEmpty()) {
            for (Long salesManagerId : salesManagerIds) {
                if (userRepo.existsById(salesManagerId)) {
                    CustomerSalesManager assignment = CustomerSalesManager.builder()
                            .customerId(distributorId)
                            .salesManagerId(salesManagerId)
                            .build();
                    customerSalesManagerRepo.save(assignment);
                }
            }
        }

        return this.mapFromCustomerEntityForSales(distributor);
    }
}
