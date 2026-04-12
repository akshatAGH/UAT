/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.spec;

import com.upheadmanagment.millmitra.entity.features.broker_app.order.Order;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class OrderSpecification {

    public static Specification<Order> withFilters(Long userId, Long distributorId, Long retailerId, Long visitId) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Always filter out deleted orders
            predicates.add(criteriaBuilder.equal(root.get("deleted"), false));

            // Filter by userId (createdBy)
            if (userId != null) {
                predicates.add(criteriaBuilder.equal(root.get("createdBy"), userId));
            }

            // Filter by distributorId
            if (distributorId != null) {
                predicates.add(criteriaBuilder.equal(root.get("distributorId"), distributorId));
            }

            // Filter by retailerId
            if (retailerId != null) {
                predicates.add(criteriaBuilder.equal(root.get("retailerId"), retailerId));
            }

            // Filter by visitId
            if (visitId != null) {
                predicates.add(criteriaBuilder.equal(root.get("visitId"), visitId));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    public static Specification<Order> withFiltersAndAccessScope(
            Long userId,
            Long distributorId,
            Long retailerId,
            Long visitId,
            Long scopedSalesManagerId,
            Collection<Long> allowedDistributorIds,
            Collection<Long> allowedRetailerIds,
            LocalDate date,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(criteriaBuilder.equal(root.get("deleted"), false));

            if (userId != null) {
                predicates.add(criteriaBuilder.equal(root.get("createdBy"), userId));
            }
            if (distributorId != null) {
                predicates.add(criteriaBuilder.equal(root.get("distributorId"), distributorId));
            }
            if (retailerId != null) {
                predicates.add(criteriaBuilder.equal(root.get("retailerId"), retailerId));
            }
            if (visitId != null) {
                predicates.add(criteriaBuilder.equal(root.get("visitId"), visitId));
            }

            // Single date takes priority over range
            if (date != null) {
                predicates.add(criteriaBuilder.equal(root.get("orderDate"), date));
            } else {
                if (fromDate != null) {
                    predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("orderDate"), fromDate));
                }
                if (toDate != null) {
                    predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("orderDate"), toDate));
                }
            }

            if (scopedSalesManagerId != null) {
                List<Predicate> scopedPredicates = new ArrayList<>();
                scopedPredicates.add(criteriaBuilder.equal(root.get("createdBy"), scopedSalesManagerId));

                if (allowedDistributorIds != null && !allowedDistributorIds.isEmpty()) {
                    scopedPredicates.add(root.get("distributorId").in(allowedDistributorIds));
                }
                if (allowedRetailerIds != null && !allowedRetailerIds.isEmpty()) {
                    scopedPredicates.add(root.get("retailerId").in(allowedRetailerIds));
                }

                predicates.add(criteriaBuilder.or(scopedPredicates.toArray(new Predicate[0])));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    //    Set<Long> findAllVisitIdByDeletedFalseAndVisitIdNotNullAndCreatedAtBetween(LocalDateTime createdAt, LocalDateTime createdAt2);
    public static Specification<Order> collectVisitId(LocalDateTime fromDate, LocalDateTime toDate) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Filter out deleted orders
            predicates.add(criteriaBuilder.equal(root.get("deleted"), false));

            // Filter where visitId is not null
            predicates.add(criteriaBuilder.isNotNull(root.get("visitId")));

            if (fromDate != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), fromDate));
            }
            if (toDate != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("createdAt"), toDate));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}

