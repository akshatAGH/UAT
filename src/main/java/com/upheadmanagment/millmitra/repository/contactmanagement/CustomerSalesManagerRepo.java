/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.contactmanagement;

import com.upheadmanagment.millmitra.entity.contactmanagement.CustomerSalesManager;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * CustomerSalesManagerRepo - Repository for Customer-SalesManager many-to-many mapping
 *
 * @author Mill Mitra
 * @since 20-01-26
 */
@Repository
public interface CustomerSalesManagerRepo extends JpaRepository<CustomerSalesManager, Long> {

    List<CustomerSalesManager> findAllByCustomerIdAndDeletedFalse(Long customerId);

    List<CustomerSalesManager> findAllBySalesManagerIdAndDeletedFalse(Long salesManagerId);

    List<CustomerSalesManager> findAllByCustomerIdInAndDeletedFalse(Collection<Long> customerIds);

    Optional<CustomerSalesManager> findByCustomerIdAndSalesManagerIdAndDeletedFalse(Long customerId, Long salesManagerId);

    boolean existsByCustomerIdAndSalesManagerIdAndDeletedFalse(Long customerId, Long salesManagerId);

    void deleteAllByCustomerIdAndDeletedFalse(Long customerId);

    void deleteAllBySalesManagerIdAndDeletedFalse(Long salesManagerId);
}
