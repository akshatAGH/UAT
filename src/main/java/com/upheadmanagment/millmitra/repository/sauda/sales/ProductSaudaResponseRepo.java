/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.sales;

import com.upheadmanagment.millmitra.entity.sauda.sales.ProductSaudaResponse;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.repository.helper.ProductQuantity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductSaudaResponseRepo extends JpaRepository<ProductSaudaResponse, Long> {
    List<ProductSaudaResponse> findAllByProductBhaavBookId(Long productBhaavBookId);

    @Query("SELECT b FROM ProductSaudaResponse b " +
            "WHERE b.productBhaavBookId IN :productBhaavBookIds AND b.deleted = false")
    List<ProductSaudaResponse> findAllByProductBhaavBookIds(@Param("productBhaavBookIds") List<Long> productBhaavBookIds);

    @Query(value = "SELECT * FROM product_sauda_response b " +
            "WHERE b.product_bhaav_book_id IS NULL AND b.deleted = 'false' AND b.created_at BETWEEN :startDate AND :endDate " +
            "AND (b.hidden = false OR b.hidden IS NULL) " +
            "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) )", nativeQuery = true)
    List<ProductSaudaResponse> findAllDirectSauda(@Param("startDate") LocalDateTime startDate,
                                                  @Param("endDate") LocalDateTime endDate,
                                                  @Param("millIds") String millIds);

    @Query(value = "SELECT * FROM product_sauda_response b " +
            "WHERE b.product_bhaav_book_id IS NULL AND b.deleted = 'false' AND b.created_at BETWEEN :startDate AND :endDate " +
            "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON) )", nativeQuery = true)
    List<ProductSaudaResponse> findAllDirectSaudaIncludingHidden(@Param("startDate") LocalDateTime startDate,
                                                                 @Param("endDate") LocalDateTime endDate,
                                                                 @Param("millIds") String millIds);

    @Query(value = "SELECT * FROM product_sauda_response b " +
            "WHERE b.officer_status IN :officerStatusList AND b.deleted = 'false' AND b.created_at BETWEEN :startDate AND :endDate " +
            "AND (b.hidden = false OR b.hidden IS NULL) " +
            "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON))", nativeQuery = true)
    List<ProductSaudaResponse> findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(List<String> officerStatusList, @Param("startDate") LocalDateTime startDate,
                                                                                        @Param("endDate") LocalDateTime endDate, @Param("millIds") String millIds);

    List<ProductSaudaResponse> findAllByNegotiationProcessTrueAndCreatedAtBetween(@Param("startDate") LocalDateTime startDate,
                                                                                  @Param("endDate") LocalDateTime endDate);

    Optional<ProductSaudaResponse> findByProductBhaavBookIdAndBrokerIdAndProductId(Long productBhaavBookId, Long brokerId, Long productId);

    Optional<ProductSaudaResponse> findByProductBhaavBookIdAndCustomerIdAndProductId(Long productBhaavBookId, Long customerId, Long productId);

    List<ProductSaudaResponse> findAllByBrokerIdAndOfficerStatusAndDeletedFalse(Long brokerId, ProductResponse officerStatus);

    List<ProductSaudaResponse> findAllByCustomerIdAndOfficerStatusAndDeletedFalse(Long customerId, ProductResponse officerStatus);

    List<ProductSaudaResponse> findAllByOfficerStatusAndCreatedAtBeforeAndDeletedFalse(ProductResponse officerStatus, LocalDateTime requestDate);

    @Query(value = "SELECT * FROM product_sauda_response b " +
            "WHERE b.officer_status = :officerStatus AND b.deleted = 'false' AND b.created_at < :requestDate " +
            "AND (b.hidden = false OR b.hidden IS NULL) " +
            "AND JSON_OVERLAPS( b.mill_ids, cast(:millIds as JSON))", nativeQuery = true)
    List<ProductSaudaResponse> findAllByOfficerStatusWithMill(@Param("officerStatus") String officerStatus, @Param("requestDate") LocalDateTime requestDate,
                                                              @Param("millIds") String millIds);

    @Query(value = """
            SELECT psr.* FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND psr.created_at < :requestDate
              AND JSON_OVERLAPS(psr.mill_ids, cast(:millIds as JSON))
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            ORDER BY psr.created_at DESC, psr.id DESC
            """,
            countQuery = """
            SELECT COUNT(psr.id) FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND psr.created_at < :requestDate
              AND JSON_OVERLAPS(psr.mill_ids, cast(:millIds as JSON))
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            """,
            nativeQuery = true)
    Page<ProductSaudaResponse> findPendingSaudaWithMillAndSearch(
            @Param("officerStatus") String officerStatus,
            @Param("requestDate") LocalDateTime requestDate,
            @Param("millIds") String millIds,
            @Param("search") String search,
            @Param("includeHidden") boolean includeHidden,
            Pageable pageable
    );

    @Query(value = """
            SELECT psr.* FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND psr.created_at < :requestDate
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            ORDER BY psr.created_at DESC, psr.id DESC
            """,
            countQuery = """
            SELECT COUNT(psr.id) FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND psr.created_at < :requestDate
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            """,
            nativeQuery = true)
    Page<ProductSaudaResponse> findPendingSaudaWithSearch(
            @Param("officerStatus") String officerStatus,
            @Param("requestDate") LocalDateTime requestDate,
            @Param("search") String search,
            @Param("includeHidden") boolean includeHidden,
            Pageable pageable
    );

    @Query(value = """
            SELECT psr.* FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND psr.created_at BETWEEN :fromDate AND :toDate
              AND JSON_OVERLAPS(psr.mill_ids, cast(:millIds as JSON))
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            ORDER BY psr.created_at DESC, psr.id DESC
            """,
            countQuery = """
            SELECT COUNT(psr.id) FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND psr.created_at BETWEEN :fromDate AND :toDate
              AND JSON_OVERLAPS(psr.mill_ids, cast(:millIds as JSON))
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            """,
            nativeQuery = true)
    Page<ProductSaudaResponse> findPendingSaudaWithMillAndSearchBetween(
            @Param("officerStatus") String officerStatus,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("millIds") String millIds,
            @Param("search") String search,
            @Param("includeHidden") boolean includeHidden,
            Pageable pageable
    );

    @Query(value = """
            SELECT psr.* FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND psr.created_at BETWEEN :fromDate AND :toDate
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            ORDER BY psr.created_at DESC, psr.id DESC
            """,
            countQuery = """
            SELECT COUNT(psr.id) FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND psr.created_at BETWEEN :fromDate AND :toDate
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            """,
            nativeQuery = true)
    Page<ProductSaudaResponse> findPendingSaudaWithSearchBetween(
            @Param("officerStatus") String officerStatus,
            @Param("fromDate") LocalDateTime fromDate,
            @Param("toDate") LocalDateTime toDate,
            @Param("search") String search,
            @Param("includeHidden") boolean includeHidden,
            Pageable pageable
    );

    /**
     * Pending sauda search without any created_at date restriction.
     * Used when caller provides {@code search} and expects date filters to be ignored.
     */
    @Query(value = """
            SELECT psr.* FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND JSON_OVERLAPS(psr.mill_ids, cast(:millIds as JSON))
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            ORDER BY psr.created_at DESC, psr.id DESC
            """,
            countQuery = """
            SELECT COUNT(psr.id) FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND JSON_OVERLAPS(psr.mill_ids, cast(:millIds as JSON))
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            """,
            nativeQuery = true)
    Page<ProductSaudaResponse> findPendingSaudaWithMillAndSearchNoDate(
            @Param("officerStatus") String officerStatus,
            @Param("millIds") String millIds,
            @Param("search") String search,
            @Param("includeHidden") boolean includeHidden,
            Pageable pageable
    );

    /**
     * Same as {@link #findPendingSaudaWithMillAndSearchNoDate} but without mill filter (ADMIN / edge cases).
     */
    @Query(value = """
            SELECT psr.* FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            ORDER BY psr.created_at DESC, psr.id DESC
            """,
            countQuery = """
            SELECT COUNT(psr.id) FROM product_sauda_response psr
            LEFT JOIN broker b ON b.id = psr.broker_id
            LEFT JOIN customer c ON c.id = psr.customer_id
            WHERE psr.officer_status = :officerStatus
              AND psr.deleted = 'false'
              AND (:includeHidden = true OR psr.hidden = false OR psr.hidden IS NULL)
              AND (:search IS NULL
                   OR psr.product_sauda_id LIKE CONCAT('%', :search, '%')
                   OR b.name LIKE CONCAT('%', :search, '%')
                   OR c.name LIKE CONCAT('%', :search, '%'))
            """,
            nativeQuery = true)
    Page<ProductSaudaResponse> findPendingSaudaWithSearchNoDate(
            @Param("officerStatus") String officerStatus,
            @Param("search") String search,
            @Param("includeHidden") boolean includeHidden,
            Pageable pageable
    );

    @Query("SELECT b.productSaudaId FROM ProductSaudaResponse b " +
            "WHERE b.productSaudaId IS NOT NULL")
    List<String> findAllSaudaIdsWhichAreNotNull();

    @Query(value = """
            SELECT * FROM product_sauda_response b
            WHERE b.officer_status = :officerStatus
              AND b.deleted = 'false'
              AND (b.hidden = false OR b.hidden IS NULL)
              AND b.created_at BETWEEN :startDate AND :endDate
              AND JSON_OVERLAPS(b.mill_ids, cast(:millIds as JSON))
            """, nativeQuery = true)
    List<ProductSaudaResponse> findAllPendingSaudaWithMillBetweenFinancialYear(
            @Param("officerStatus") String officerStatus,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("millIds") String millIds
    );


    List<ProductSaudaResponse> findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(
            ProductResponse officerStatus,
            LocalDateTime startDate,
            LocalDateTime endDate
    );


    @Query("""
                SELECT new com.upheadmanagment.millmitra.repository.helper.ProductQuantity(
                    dp.productId,
                    SUM(dp.productQuantityPerQuintal),
                    SUM(dp.productQuantityPerBag)
                )
                FROM DirectSaudaProduct dp
                WHERE dp.purchaseOrderInformationId.productSaudaResponseId = :saudaResponseId AND
                      dp.deleted = false
                GROUP BY dp.productId
            """)
    List<ProductQuantity> findAllGroupedProductQuantitiesBySaudaResponseId(@Param("saudaResponseId") Long saudaResponseId);

    List<ProductSaudaResponse> findAllByCustomerIdInAndOfficerStatusAndDeletedFalse(
            List<Long> customerIds,
            ProductResponse officerStatus
    );

    List<ProductSaudaResponse> findAllByBrokerIdInAndOfficerStatusAndDeletedFalse(
            List<Long> brokerIds,
            ProductResponse officerStatus
    );

    List<ProductSaudaResponse> findAllByResponseByUserIdInAndCreatedAtBetweenAndDeletedFalse(Collection<Long> userIds, LocalDateTime start, LocalDateTime end);

    @Query(value = "SELECT * FROM product_sauda_response b " +
            "WHERE b.product_bhaav_book_id IN :productBhaavBookIds AND b.deleted = 'false'", nativeQuery = true)
    List<ProductSaudaResponse> findAllByProductBhaavBookIdsIncludingHidden(@Param("productBhaavBookIds") List<Long> productBhaavBookIds);

    // ── Visibility management (bypass @SQLRestriction via native queries) ──

    @Query(value = "SELECT * FROM product_sauda_response WHERE hidden = true AND deleted = false", nativeQuery = true)
    List<ProductSaudaResponse> findAllHidden();

    @Modifying
    @jakarta.transaction.Transactional
    @Query(value = "UPDATE product_sauda_response SET hidden = :hidden WHERE id = :id", nativeQuery = true)
    void setHidden(@Param("id") Long id, @Param("hidden") boolean hidden);

    @Query(value = "SELECT * FROM product_sauda_response WHERE id = :id AND deleted = false", nativeQuery = true)
    Optional<ProductSaudaResponse> findByIdIgnoreHidden(@Param("id") Long id);
}
