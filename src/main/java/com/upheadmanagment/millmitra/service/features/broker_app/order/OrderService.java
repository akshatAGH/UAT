/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.order;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.order.OrderRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.order.ProductWiseInfoRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.InvoiceBaseInfo;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.OrderResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.PaymentResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.ProductWiseInfoResponse;
import com.upheadmanagment.millmitra.entity.features.broker_app.order.Order;
import com.upheadmanagment.millmitra.entity.features.broker_app.order.Payment;
import com.upheadmanagment.millmitra.entity.features.broker_app.order.ProductWiseDetails;
import com.upheadmanagment.millmitra.entity.prices.ExMillPrice;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.features.OrderStatus;
import com.upheadmanagment.millmitra.enums.features.PaymentStatus;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.features.broker_app.order.OrderRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.order.PaymentRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.order.ProductWiseDetailsRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.spec.OrderSpecification;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.service.sauda.sales.ProductSaudaService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import com.upheadmanagment.millmitra.utils.sauda.sales.ProductHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService extends BrokerAppBaseService {

    private final ProductBagMappingRepo productBagMappingRepo;
    private final OrderRepo orderRepo;
    private final ProductWiseDetailsRepo productWiseDetailsRepo;
    private final PaymentRepo paymentRepo;
    private final ProductSaudaService productSaudaService;
    private final ProductHelper productHelper;

    @Transactional
    public OrderResponse createOrder(OrderRequest request) {
        Order entity = modelMapper.map(request, Order.class);
        entity.setDeleted(false);
        entity.setOrderStatus(OrderStatus.PENDING);
        Order saved = orderRepo.save(entity);
        String orderNumber = "#ORD" + (1000 + saved.getId());
        saved.setOrderNumber(orderNumber);
        saved = orderRepo.save(saved);
        storeProductWiseDetails(request.getProductWiseDetails(), saved.getId());

//        // Auto-create a standardLoanSauda for this order (best-effort: runs in its own transaction)
//        try {
//            productSaudaService.autoCreateFromOrder(saved, request.getProductWiseDetails());
//        } catch (Exception e) {
//            log.warn("Auto-create standardLoanSauda failed for order {}: {}", saved.getOrderNumber(), e.getMessage());
//        }

        return mapToDTO(saved);
    }

    @Transactional
    public OrderResponse updateOrder(OrderRequest request) throws EntityNotFoundException {
        Order entity = orderRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null)));
        PartialUpdateUtil.updateIfNotNull(request.getOrderDate(), entity::setOrderDate);
        PartialUpdateUtil.updateIfNotNull(request.getOrderValue(), entity::setOrderValue);
        PartialUpdateUtil.updateIfNotNull(request.getOrderStatus(), entity::setOrderStatus);
        PartialUpdateUtil.updateIfNotNull(request.getDistributorId(), entity::setDistributorId);
        PartialUpdateUtil.updateIfNotNull(request.getRetailerId(), entity::setRetailerId);
        PartialUpdateUtil.updateIfNotNull(request.getVisitId(), entity::setVisitId);
        entity.setEdited(true);
        Order updated = orderRepo.save(entity);
        updateProductWiseDetailsEntity(entity.getProductWiseDetails(), request.getProductWiseDetails(), updated.getId());
        return mapToDTO(updated);
    }

    public OrderResponse getOrderById(Long orderId) throws EntityNotFoundException {
        Order entity = orderRepo.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        OrderResponse response = mapToDTO(entity);

        // Populate detailed category summaries (product-wise breakdown)
        if (entity.getProductWiseDetails() != null && !entity.getProductWiseDetails().isEmpty()) {
            Map<Long, ProductBagMapping> productBagMappingMap = productBagMappingRepo.findAllByDeletedFalse()
                    .stream()
                    .collect(Collectors.toMap(ProductBagMapping::getId, pbm -> pbm));

            Map<Long, ProductWiseDetails> productWiseDetailsMap = entity.getProductWiseDetails()
                    .stream()
                    .collect(Collectors.toMap(ProductWiseDetails::getProductBagMappingId, pwd -> pwd));

            List<ProductBagMapping> productBagMappings = entity.getProductWiseDetails()
                    .stream()
                    .map(pwd -> productBagMappingMap.get(pwd.getProductBagMappingId()))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            response.setCategorySummaries(generateCategorySummaries(productBagMappings, productWiseDetailsMap));
        }

        return response;
    }

    @SneakyThrows
    public List<OrderResponse> getAllOrders(Long userId, Long distributorId, Long retailerId, Long visitId, LocalDate date, LocalDateTime fromDate, LocalDateTime toDate) {
        Long scopedSalesManagerId = null;
        Set<Long> allowedDistributorIds = new HashSet<>();
        Set<Long> allowedRetailerIds = new HashSet<>();
        Long normalizedUserIdFilter = userId;

        Roles activeRole = userAuthProvider.getUser().getActiveRole();
        log.info("Order getAllOrders filters userId={}, distributorId={}, retailerId={}, visitId={}, date={}, fromDate={}, toDate={}, activeRole={}",
                userId, distributorId, retailerId, visitId, date, fromDate, toDate, activeRole);
        try {
            // Helps verify the app is querying the same schema the user is inspecting in SQL.
            log.info("Order getAllOrders db={} mysqlHost={} mysqlPort={} mysqlUuid={} totalRowsInSalesOrders={} notDeletedRowsInSalesOrders={}",
                    orderRepo.currentDatabase(),
                    orderRepo.serverHostname(),
                    orderRepo.serverPort(),
                    orderRepo.serverUuid(),
                    orderRepo.countAllNative(),
                    orderRepo.countNotDeletedNative());
        } catch (Exception e) {
            log.warn("Order getAllOrders unable to read db metadata: {}", e.getMessage());
        }

        if (activeRole == Roles.SALE_MANAGER) {
            scopedSalesManagerId = userAuthProvider.getUser().getId();
            normalizedUserIdFilter = null;

            allowedDistributorIds = customerSalesManagerRepo.findAllBySalesManagerIdAndDeletedFalse(scopedSalesManagerId)
                    .stream()
                    .map(com.upheadmanagment.millmitra.entity.contactmanagement.CustomerSalesManager::getCustomerId)
                    .collect(Collectors.toSet());

            if (!allowedDistributorIds.isEmpty()) {
                allowedRetailerIds = brokerRepo.findAllByAssociatedTraderInAndSalesSupplierTrueAndDeletedFalse(allowedDistributorIds)
                        .stream()
                        .map(com.upheadmanagment.millmitra.entity.contactmanagement.Broker::getId)
                        .collect(Collectors.toSet());
            }
        }

        boolean noFiltersProvided = normalizedUserIdFilter == null
                && distributorId == null
                && retailerId == null
                && visitId == null
                && scopedSalesManagerId == null
                && (allowedDistributorIds == null || allowedDistributorIds.isEmpty())
                && (allowedRetailerIds == null || allowedRetailerIds.isEmpty())
                && date == null
                && fromDate == null
                && toDate == null;

        List<Order> orders;
        if (noFiltersProvided) {
            // Avoid Criteria/Specification converter quirks for the "plain get-all" call path.
            orders = orderRepo.findAllNotDeletedNative();
        } else {
            orders = orderRepo.findAll(OrderSpecification.withFiltersAndAccessScope(
                    normalizedUserIdFilter,
                    distributorId,
                    retailerId,
                    visitId,
                    scopedSalesManagerId,
                    allowedDistributorIds,
                    allowedRetailerIds,
                    date,
                    fromDate != null ? fromDate.toLocalDate() : null,
                    toDate != null ? toDate.toLocalDate() : null
            ));
        }
        log.info("Order getAllOrders resultCount={}", orders != null ? orders.size() : 0);
        CompletableFuture<Map<Long, ProductBagMapping>> productBagMappingFuture = CompletableFuture.supplyAsync(() -> productBagMappingRepo.findAllByDeletedFalse()
                .stream()
                .collect(Collectors.toMap(ProductBagMapping::getId, pbm -> pbm)));
        // Ex-mill prices are not used for this response; keep fetches minimal to avoid auth-context NPEs.
        CompletableFuture.allOf(productBagMappingFuture).join();
        Map<Long, ProductBagMapping> productBagMappingMap = productBagMappingFuture.join();
        return orders
                .stream()
                .map(order -> {
                            OrderResponse response = mapToDTO(order);
                            List<ProductWiseDetails> wiseDetails = Optional.ofNullable(order.getProductWiseDetails())
                                    .orElseGet(Collections::emptyList);
                            Map<Long, ProductWiseDetails> wiseDetailsMap = wiseDetails.stream()
                                    .filter(Objects::nonNull)
                                    .filter(pwd -> pwd.getProductBagMappingId() != null)
                                    .collect(Collectors.toMap(
                                            ProductWiseDetails::getProductBagMappingId,
                                            pwd -> pwd,
                                            (existing, replacement) -> existing
                                    ));
                            response.setCategorySummaries(
                                    generateCategorySummaries(
                                            wiseDetailsMap.keySet()
                                                    .stream()
                                                    .map(productBagMappingMap::get)
                                                    .filter(Objects::nonNull)
                                                    .collect(Collectors.toList()),
                                            wiseDetailsMap
                                    )
                            );
                            return response;
                        }
                )
                .collect(Collectors.toList());
    }

    public List<OrderResponse.CategorySummaryResponse> getDefaultInfo() {
        Map<Long, ExMillPrice> exMillPriceMap = exMillPriceRepo.findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills())
                .stream()
                .collect(Collectors.toMap(ExMillPrice::getProductBagMappingId, emp -> emp, (existing, replacement) -> {
                    if (existing.getUnitPricePerBag() == null) return replacement;
                    if (replacement.getUnitPricePerBag() == null) return existing;
                    return existing.getUnitPricePerBag().compareTo(replacement.getUnitPricePerBag()) > 0 ? existing : replacement;
                }));
        return productBagMappingRepo.findAllByDeletedFalse()
                .stream()
                .filter(pwd -> pwd.getProduct() != null && pwd.getProduct().getProductName() != null)
                .collect(Collectors.groupingBy(pwd -> pwd.getProduct().getProductName()))
                .entrySet()
                .stream()
                .map(entry -> {
                    String categoryName = entry.getKey();
                    List<ProductWiseInfoResponse> products = entry.getValue()
                            .stream()
                            .map(pwd -> {
                                ExMillPrice exMillPrice = exMillPriceMap.get(pwd.getId());
                                BigDecimal unitRate = exMillPrice != null ? exMillPrice.getUnitPricePerBag() : null;
                                return ProductWiseInfoResponse.builder()
                                        .productSku(
                                                productHelper.buildSku(pwd)
                                        )
                                        .productBagMappingId(
                                                pwd.getId()
                                        )
                                        .unitRate(unitRate)
                                        .build();
                            })
                            .collect(Collectors.toList());
                    return new OrderResponse.CategorySummaryResponse(categoryName, products);
                })
                .collect(Collectors.toList());
    }

    public List<InvoiceBaseInfo> getInvoiceBaseInfo(LocalDateTime fromDate, LocalDateTime toDate) {
        List<Order> orders = orderRepo.findAllByOrderDateBetweenAndDeletedFalse(fromDate.toLocalDate(), toDate.toLocalDate());
        Set<Long> orderIds = orders.stream().map(Order::getId).collect(Collectors.toSet());
        List<Payment> payments = paymentRepo.findAllByOrderIdInAndDeletedFalse(orderIds);

        return orders.stream().map(
                entity -> {
                    AtomicReference<BigDecimal> totalPayments = new AtomicReference<>(BigDecimal.ZERO);
                    List<PaymentResponse> paymentsResponse = payments.stream()
                            .filter(payment -> payment.getOrderId().equals(entity.getId()))
                            .map(e -> {
                                totalPayments.updateAndGet(current -> current.add(e.getPaymentAmount() != null ? e.getPaymentAmount() : BigDecimal.ZERO));
                                return mapToDTO(e);
                            }).toList();
                    BigDecimal orderValue = entity.getOrderValue() != null ? entity.getOrderValue() : BigDecimal.ZERO;
                    OrderResponse orderResponse = mapToDTO(entity);
                    return InvoiceBaseInfo.builder()
                            .order(orderResponse)
                            .overallPaymentStatus(
                                    determinePaymentStatus(
                                            totalPayments.get(),
                                            orderValue
                                    )
                            )
                            .payments(paymentsResponse)
                            .build();
                }
        ).collect(Collectors.toList());
    }

    public void deleteOrder(Long orderId) throws EntityNotFoundException {
        Order entity = orderRepo.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        entity.setDeleted(true);
        orderRepo.save(entity);
    }

    private void updateProductWiseDetailsEntity(List<ProductWiseDetails> productWiseDetails, List<ProductWiseInfoRequest> infoRequest, Long orderId) {
        Map<Long, ProductWiseInfoRequest> updateData = infoRequest.stream().filter(e -> e.getId() != null)
                .collect(Collectors.toMap(ProductWiseInfoRequest::getId, pwd -> pwd));

        ArrayList<ProductWiseDetails> finalData = productWiseDetails.stream().filter(e -> updateData.containsKey(e.getId())).peek(e -> {
            ProductWiseInfoRequest request = updateData.get(e.getId());
            PartialUpdateUtil.updateIfNotNull(request.getQuantity(), e::setQuantity);
            BigDecimal totalPrice = e.getUnitRate().multiply(BigDecimal.valueOf(e.getQuantity()));
            e.setPayableAmount(totalPrice);
        }).collect(Collectors.toCollection(ArrayList::new));

        finalData.addAll(
                infoRequest.stream().filter(e -> e.getId() == null).map(infoRequestItem -> {
                    ProductWiseDetails entity = modelMapper.map(infoRequestItem, ProductWiseDetails.class);
                    entity.setOrderId(orderId);
                    BigDecimal totalPrice = entity.getUnitRate().multiply(BigDecimal.valueOf(entity.getQuantity()));
                    entity.setPayableAmount(totalPrice);
                    return entity;
                }).toList()
        );
        productWiseDetailsRepo.saveAll(finalData);
    }

    private void storeProductWiseDetails(List<ProductWiseInfoRequest> productWiseDetails, Long orderId) {
        List<ProductWiseDetails> productWiseDetailsEntities = productWiseDetails.stream()
                .map(infoRequest -> {
                    ProductWiseDetails entity = modelMapper.map(infoRequest, ProductWiseDetails.class);
                    entity.setOrderId(orderId);
                    return entity;
                })
                .toList();
        productWiseDetailsRepo.saveAll(productWiseDetailsEntities);
    }

    private List<OrderResponse.CategorySummaryResponse> generateCategorySummaries(List<ProductBagMapping> productBagMappings, Map<Long, ProductWiseDetails> wiseDetailsMap) {
        return productBagMappings
                .stream()
                .filter(Objects::nonNull)
                .filter(pbm -> pbm.getProduct() != null && pbm.getProduct().getProductName() != null)
                .filter(e -> wiseDetailsMap.containsKey(e.getId()))
                .collect(Collectors.groupingBy(pwd -> pwd.getProduct().getProductName()))
                .entrySet()
                .stream()
                .map(entry -> {
                    String categoryName = entry.getKey();
                    List<ProductWiseInfoResponse> products = entry.getValue()
                            .stream()
                            .map(pwd -> {
                                ProductWiseDetails productWiseDetails = wiseDetailsMap.get(pwd.getId());
                                ProductWiseInfoResponse response = modelMapper.map(productWiseDetails, ProductWiseInfoResponse.class);
                                response.setProductSku(productHelper.buildSku(pwd));
                                return response;
                            })
                            .collect(Collectors.toList());
                    return new OrderResponse.CategorySummaryResponse(categoryName, products);
                })
                .collect(Collectors.toList());
    }

    private PaymentStatus determinePaymentStatus(BigDecimal totalPayments, BigDecimal orderValue) {
        if (totalPayments.compareTo(BigDecimal.ZERO) == 0) {
            return PaymentStatus.PENDING;
        } else if (totalPayments.compareTo(orderValue) >= 0) {
            return PaymentStatus.COMPLETED;
        } else {
            return PaymentStatus.PARTIALLY_PAID;
        }
    }
}
