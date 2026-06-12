/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.sauda.sales;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upheadmanagment.millmitra.core.FeatureSource;
import com.upheadmanagment.millmitra.dto.features.broker_app.request.order.ProductWiseInfoRequest;
import com.upheadmanagment.millmitra.dto.helper.ContainWithPageInformation;
import com.upheadmanagment.millmitra.dto.helper.Pagination;
import com.upheadmanagment.millmitra.dto.request_response.auth.AuthUserDetails;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.record.SuppliersId;
import com.upheadmanagment.millmitra.dto.request_response.notification.SalesCallbackRequest;
import com.upheadmanagment.millmitra.dto.request_response.notification.SalesNegotiateInformation;
import com.upheadmanagment.millmitra.dto.request_response.notification.SalesProductInformation;
import com.upheadmanagment.millmitra.dto.request_response.prices.record.AdditionalExpensivenessRecord;
import com.upheadmanagment.millmitra.dto.request_response.prices.record.FreightRecord;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.DirectProductRequest;
import com.upheadmanagment.millmitra.dto.request_response.sauda.record.DirectSalesParams;
import com.upheadmanagment.millmitra.dto.request_response.sauda.sales.*;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductBagMappingDTO;
import com.upheadmanagment.millmitra.dto.request_response.setting.product.ProductDTO;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.challan.ChallanItem;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.dispatch.DeliveryLog;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchDelivery;
import com.upheadmanagment.millmitra.entity.dispatch.DispatchProductsRecord;
import com.upheadmanagment.millmitra.entity.features.broker_app.order.Order;
import com.upheadmanagment.millmitra.entity.prices.AdditionalExpenses;
import com.upheadmanagment.millmitra.entity.prices.ExMillPrice;
import com.upheadmanagment.millmitra.entity.prices.Freight;
import com.upheadmanagment.millmitra.entity.sauda.sales.*;
import com.upheadmanagment.millmitra.entity.sauda.transport.TransportRequest;
import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.Products;
import com.upheadmanagment.millmitra.entity.settings.sales.Region;
import com.upheadmanagment.millmitra.enums.TransportSaudaType;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.enums.global.ResponseStatus;
import com.upheadmanagment.millmitra.enums.sales.DeliveryType;
import com.upheadmanagment.millmitra.enums.sales.LoadingChargesState;
import com.upheadmanagment.millmitra.enums.sales.ProductDiscountState;
import com.upheadmanagment.millmitra.enums.sales.ProductResponse;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.ExecutionNotAllowException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.challan.ChallanItemRepo;
import com.upheadmanagment.millmitra.repository.challan.DeliveryChallanRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.BrokerRepo;
import com.upheadmanagment.millmitra.repository.contactmanagement.CustomerRepo;
import com.upheadmanagment.millmitra.repository.dispatch.DispatchDeliveryRepo;
import com.upheadmanagment.millmitra.repository.prices.AdditionalExpensesRepo;
import com.upheadmanagment.millmitra.repository.prices.ExMillPriceRepo;
import com.upheadmanagment.millmitra.repository.prices.FreightRepo;
import com.upheadmanagment.millmitra.repository.sauda.sales.*;
import com.upheadmanagment.millmitra.repository.sauda.transport.TransportRequestRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.repository.setting.RegionRepo;
import com.upheadmanagment.millmitra.security.auth.UserAuthProvider;
import com.upheadmanagment.millmitra.serializer.BigDecimalFormat;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.service.notification.NotificationServiceSales;
import com.upheadmanagment.millmitra.service.setting.sales.ProductService;
import com.upheadmanagment.millmitra.utils.ListUtils;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import com.upheadmanagment.millmitra.utils.ReportQueryHelper;
import org.springframework.data.domain.Sort;
import com.upheadmanagment.millmitra.utils.sauda.sales.ProductHelper;
import com.upheadmanagment.millmitra.utils.sauda.sales.SalesSaudaHelper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductSaudaService extends BaseService {
    private final ProductBhaavBookRepo productBhaavBookRepo;
    private final ProductSaudaResponseRepo productSaudaResponseRepo;
    private final ExMillPriceRepo exMillPriceRepo;
    private final FreightRepo freightRepo;
    private final UserAuthProvider userAuthProvider;
    private final MassagesUtil massagesUtil;
    private final ProductService productService;
    private final NotificationServiceSales notificationServiceSales;
    private final BrokerRepo brokerRepo;
    private final CustomerRepo customerRepo;
    private final PurchaseOrderInformationRepo purchaseOrderInformationRepo;
    private final AdditionalExpensesRepo additionalExpensesRepo;
    private final ProductSaudaTermService productSaudaTermService;
    private final DirectSaudaProductRepo directSaudaProductRepo;
    private final PurchaseOrderLogRepo purchaseOrderInfoLogRepo;
    private final RegionRepo regionRepo;
    private final TransportRequestRepo transportRequestRepo;
    private final ProductBagMappingRepo productBagMappingRepo;
    private final FirebaseService firebaseService;
    private final DispatchDeliveryRepo dispatchDeliveryRepo;
    private final SalesSaudaHelper salesSaudaHelper;
    private final OpenSalesSaudaRepo openSalesSaudaRepo;
    private final FeatureSource featureSource;
    private final ChallanItemRepo challanItemRepo;
    private final DeliveryChallanRepo deliveryChallanRepo;
    private final ProductHelper productHelper;


    /**
     * createProductBhaavBook - Creates a new Product Bhaav Book.
     * Logic: Validates product IDs, calculates prices, and saves the Product Bhaav Book entity.
     *
     * @param productBhaavBookDTO The DTO containing details of the Product Bhaav Book to be created.
     * @return The created ProductBhaavBookDTO.
     * @throws JsonProcessingException If an error occurs while processing JSON data.
     */
    @Transactional
    public ProductBhaavBookDTO createProductBhaavBook(ProductBhaavBookDTO productBhaavBookDTO) throws JsonProcessingException {
        log.info("AuthProvider details in createProductBhaav: {}", userAuthProvider.getUserDetails());
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        LocalDate today = LocalDate.now();
        String millsJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(authUserDetails.getMills(), List.of()));
//        List<List<Long>> existingProductIds = productBhaavBookRepo.findAllProductIdsByCreatedAtBetween(today.atStartOfDay(), today.atTime(23, 59, 59), millsJson);
        List<String> jsonProductIds = productBhaavBookRepo.findAllProductIdsByCreatedAtBetweenAndDeletedFalse(today.atStartOfDay(), today.atTime(23, 59, 59), millsJson);
        List<List<Long>> existingProductIds = jsonProductIds.stream()
                .map(json -> {
                    try {
                        return new ObjectMapper().readValue(json, new TypeReference<List<Long>>() {
                        });
                    } catch (JsonProcessingException e) {
                        log.info(" Error while parsing JSON: {}", e.getMessage());
                        return new ArrayList<Long>();
                    }
                })
                .collect(Collectors.toList());

        productBhaavBookDTO.setProductIds(ListUtils.removeAllRequestIds(productBhaavBookDTO.getProductIds(), ListUtils.collectUniqueValues(existingProductIds)));
        if (productBhaavBookDTO.getProductIds().isEmpty()) {
            Optional<ProductBhaavBook> productBhaavBook = productBhaavBookRepo.findFirstByCreatedAtBetweenAndDeletedFalseOrderByCreatedAtDesc(today.atStartOfDay(), today.atTime(23, 59, 59));
            if (productBhaavBook.isPresent()) {
                ProductBhaavBookDTO response = this.mapFromProductBookEntity(productBhaavBook.get());
                notificationServiceSales.sendNotification(productBhaavBook.get(), productBhaavBookDTO.getSupplier(), response);
                return response;
            }
        }
        List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByMillIdInAndDeletedFalse(authUserDetails.getMills());

        Map<Long, BigDecimal> unitPricePerQuintal = exMillPrices.stream()
                .collect(Collectors.toMap(
                        ExMillPrice::getProductBagMappingId,
                        ExMillPrice::getUnitPricePerQuintal,
                        BigDecimal::max
                ));

        Map<Long, BigDecimal> unitPricePerBag = exMillPrices.stream()
                .collect(Collectors.toMap(
                        ExMillPrice::getProductBagMappingId,
                        ExMillPrice::getUnitPricePerBag,
                        BigDecimal::max
                ));

//        Map<Long, BigDecimal> todayFreightBook = freightRepo.findAllByMillIdInAndDeletedFalse(authUserDetails.getMills()).stream()
//                .collect(Collectors.toMap(
//                        Freight::getRegionId,
//                        Freight::getAmountPerQuintal
//                ));
        Map<Long, BigDecimal> todayFreightBook = freightRepo.findAllByMillIdInAndDeletedFalse(authUserDetails.getMills()).stream()
                .collect(Collectors.groupingBy(
                        Freight::getRegionId,
                        Collectors.collectingAndThen(
                                Collectors.mapping(
                                        Freight::getAmountPerQuintal,
                                        Collectors.toList()
                                ),
                                list -> list.size() == 1
                                        ? list.get(0)
                                        : list.stream()
                                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                                        .divide(list.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(list.size()), 3, RoundingMode.DOWN)
                        )
                ));

        List<AdditionalExpenses> additionalExpenses = additionalExpensesRepo.findAllByMillIdInAndDeletedFalse(authUserDetails.getMills());

        Map<Long, BigDecimal> additionalExpensesListPerQuintal = additionalExpenses.stream().filter(
                        e -> Objects.nonNull(e) && Objects.nonNull(e.getId())
                )
                .collect(Collectors.toMap(
                        AdditionalExpenses::getId,
                        AdditionalExpenses::getPricePerQuintal,
                        BigDecimal::max
                ));

        Map<Long, BigDecimal> additionalExpensesListListPerBag = additionalExpenses.stream().filter(
                        e -> Objects.nonNull(e) && Objects.nonNull(e.getId())
                )
                .collect(Collectors.toMap(
                        AdditionalExpenses::getId,
                        AdditionalExpenses::getPricePerBag,
                        BigDecimal::max
                ));

        ProductBhaavBook productBhaavBook = ProductBhaavBook.builder()
                .productIds(productBhaavBookDTO.getProductIds())
                .millIds(authUserDetails.getMills())
                .freightPriceList(todayFreightBook)
                .productPriceListListPerBag(unitPricePerBag)
                .productPriceListPerQuintal(unitPricePerQuintal)
                .additionalExpensesListListPerBag(additionalExpensesListListPerBag)
                .additionalExpensesListPerQuintal(additionalExpensesListPerQuintal)
                .active(true)
                .build();

        productBhaavBook = productBhaavBookRepo.save(productBhaavBook);
        ProductBhaavBookDTO response = this.mapFromProductBookEntity(productBhaavBook);
        notificationServiceSales.sendNotification(productBhaavBook, productBhaavBookDTO.getSupplier(), response); // NOTE: Changed from NotificationRequestType.INDIVIDUAL
        sendCreateBhaavBookNotification();
        return response;
    }

    /**
     * getAllProductBhaavBook - Retrieves all Product Bhaav Books for the current day.
     * Logic: Fetches all non-deleted Product Bhaav Books created today and maps them to DTOs.
     *
     * @return A list of ProductBhaavBookDTOs.
     */
    public List<ProductBhaavBookDTO> getAllProductBhaavBook() {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        LocalDate today = LocalDate.now();
        return productBhaavBookRepo.findAllByCreatedAtBetweenAndDeletedFalse(
                today.atStartOfDay(),
                today.atTime(23, 59, 59)
        ).stream().filter(book -> book.getMillIds().stream().anyMatch(authUserDetails.getMills()::contains)).map(this::mapFromProductBookEntity).toList();
    }

    /**
     * requestFromSupplier - Processes a supplier's request for a product.
     * Logic: Validates the supplier, fetches the Product Bhaav Book, and updates the Product Sauda Response.
     *
     * @param productSaudaResponseDTO The DTO containing the supplier's request details.
     * @return A set of ProductBhaavBookDTOs related to the request.
     * @throws EntityNotFoundException If the supplier or product is not found.
     */
    @Transactional // CallBack URL
    public Object requestFromSupplier(SalesCallbackRequest productSaudaResponseDTO) throws EntityNotFoundException {
        LocalDate today = LocalDate.now();
//        Long regionId = regionRepo.findByRegionNameIgnoreCaseAndDeletedFalse(productSaudaResponseDTO.regionName()).orElse(Region.builder().build()).getId();
//        Long regionId = regionRepo.findByRegionNameIgnoreCaseAndDeletedFalse(productSaudaResponseDTO.regionName()).orElseThrow(() -> new AppException("Region name require")).getId();
        Set<ProductBhaavBookDTO> response = new HashSet<>();
        for (SalesCallbackRequest.products e : productSaudaResponseDTO.products()) {
            ProductBhaavBook productBhaavBook = productBhaavBookRepo.findByProductIdAndCreatedAtBetween(e.id(), today.atStartOfDay(), today.atTime(23, 59, 59))
                    .orElse(null);
            if (Objects.isNull(productBhaavBook)) {
                continue;
            }
            ProductSaudaResponse productSaudaResponse;
            if (brokerRepo.existsByWhatsappNumberAndSalesSupplierTrue(productSaudaResponseDTO.whatsappNumber())) {
                Broker broker = brokerRepo.findByWhatsappNumberAndSalesSupplierTrue(productSaudaResponseDTO.whatsappNumber()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));

                productSaudaResponse = productSaudaResponseRepo.findByProductBhaavBookIdAndBrokerIdAndProductId(productBhaavBook.getId(), broker.getId(), e.id())
                        .orElse(ProductSaudaResponse.builder()
                                .productId(e.id())
                                .productBhaavBookId(productBhaavBook.getId())
                                .brokerId(broker.getId())
                                .regionId(broker.getAssociatedRegion())
                                .negotiationProcess(false)
                                .negotiationCount(0)
                                .build());
            } else if (customerRepo.existsByWhatsappNumberAndSalesSupplierTrue(productSaudaResponseDTO.whatsappNumber())) {
                Customer customer = customerRepo.findByWhatsappNumberAndSalesSupplierTrue(productSaudaResponseDTO.whatsappNumber()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
                productSaudaResponse = productSaudaResponseRepo.findByProductBhaavBookIdAndCustomerIdAndProductId(productBhaavBook.getId(), customer.getId(), e.id())
                        .orElse(ProductSaudaResponse.builder()
                                .productId(e.id())
                                .productBhaavBookId(productBhaavBook.getId())
                                .customerId(customer.getId())
                                .regionId(customer.getAssociatedRegion())
                                .negotiationProcess(false)
                                .negotiationCount(0)
                                .build());
            } else {
                continue;
            }
//            if (Objects.isNull(regionId)) {
//                regionId = Optional.ofNullable(productSaudaResponse.getRegionId())
//                        .orElseThrow(() -> new AppException("Region name required"));
//            }
            productSaudaResponse.setSupplierRequestPrice(e.price());
            if (Objects.nonNull(productSaudaResponseDTO.expectedDeliveryDate()))
                PartialUpdateUtil.updateIfNotNull(productSaudaResponseDTO.expectedDeliveryDate().atTime(23, 59, 59), productSaudaResponse::setExpectedDeliveryDate);
            PartialUpdateUtil.updateIfNotNull(e.id(), productSaudaResponse::setProductId);
            PartialUpdateUtil.updateIfNotNull(e.quantity(), productSaudaResponse::setQuantityPerQuintal);
            PartialUpdateUtil.updateIfNotNull(productSaudaResponseDTO.deliveryType(), productSaudaResponse::setDeliveryType);
//            PartialUpdateUtil.updateIfNotNull(regionId, productSaudaResponse::setRegionId);
            productSaudaResponse.setLatestResponsePrice(e.price());

            if (e.id() != null && productSaudaResponse.getRegionId() != null) {
                if (productSaudaResponse.getAdditionalExpensivenessPrice() == null)
                    productSaudaResponse.setAdditionalExpensivenessPrice(additionalExpensesRepo.findByProductIdAndRegionIdAndMillIdInAndDeletedFalse(e.id(), productSaudaResponse.getRegionId(), userAuthProvider.getUserDetails().getMills())
                            .stream().map(additionalExpenses ->
                                    productBhaavBook.getAdditionalExpensesListPerQuintal().get(additionalExpenses.getId())).collect(Collectors.collectingAndThen(
                                    Collectors.toList(),
                                    list -> list.size() == 1
                                            ? list.get(0)
                                            : list.stream()
                                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                                            .divide(list.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(list.size()), 3, RoundingMode.DOWN)
                            )));
            }

            if (productSaudaResponse.getProductUnitPrice() == null)
                productSaudaResponse.setProductUnitPrice(productBhaavBook.getProductPriceListPerQuintal().get(productSaudaResponse.getProductId()));
            if (productSaudaResponse.getFreightUnitPrice() == null)
                productSaudaResponse.setFreightUnitPrice(productBhaavBook.getFreightPriceList().get(productSaudaResponse.getRegionId()));

            BigDecimal totalPriceForFor = getFORPrice(
                    productSaudaResponse.getRegionId(),
                    productSaudaResponse.getProductId(),
                    productSaudaResponse.getProductUnitPrice(),
                    productBhaavBook.getFreightPriceList(),
                    productBhaavBook.getAdditionalExpensesListPerQuintal(),
                    false,
                    productBhaavBook.getMillIds());

            BigDecimal totalPriceForExMill = productSaudaResponse.getProductUnitPrice();
            //        FOR = EX_MILL + Freight Amount + Additional Expenses
            if (!productSaudaResponseDTO.supplierStatus().equals(ProductResponse.REJECT)) {
                if (productSaudaResponse.getDeliveryType().equals(DeliveryType.EX_MILL)) {
                    // productSaudaResponseDTO.getSupplierRequestPrice() >= totalPriceForExMill
                    if (e.price().compareTo(totalPriceForExMill) >= 0) {
                        productSaudaResponse.setSupplierStatus(ProductResponse.ACCEPT);
                    } else {
                        productSaudaResponse.setSupplierStatus(ProductResponse.REQUEST);
                    }
                } else {
                    // productSaudaResponseDTO.getSupplierRequestPrice() >= totalPriceForFor
                    if (e.price().compareTo(totalPriceForFor) >= 0) {
                        productSaudaResponse.setSupplierStatus(ProductResponse.ACCEPT);
                    } else {
                        productSaudaResponse.setSupplierStatus(ProductResponse.REQUEST);
                    }
                }
            } else {
                productSaudaResponse.setSupplierStatus(productSaudaResponseDTO.supplierStatus());
            }

            if (e.quantity() != null) {
                ProductBagMapping pbm = productBagMappingRepo.findById(productSaudaResponse.getProductId()).orElse(null);
                BigDecimal bw = (pbm != null && pbm.getBagWeight() != null) ? BigDecimal.valueOf(pbm.getBagWeight()) : BigDecimal.ONE;
                BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;
                productSaudaResponse.setType("QUINTAL");
                productSaudaResponse.setQuantityPerBag(salesSaudaHelper.getBagValueFromQuintal(e.quantity(), bw, npu));
            }

            productSaudaResponse.setQuantityPerQuintal(e.quantity());

            productSaudaResponse.setMillIds(productBhaavBook.getMillIds());
            productSaudaResponse.setDirectRequest(false);
            productSaudaResponse.setNegotiationCount(productSaudaResponse.getNegotiationCount() + 1);
            productSaudaResponse.setOfficerStatus(Objects.requireNonNullElse(productSaudaResponse.getOfficerStatus(), ProductResponse.PENDING));
            productSaudaResponseRepo.save(productSaudaResponse);

            if (productBhaavBook.getFreightPriceList().containsKey(productSaudaResponse.getRegionId()))
                response.add(this.mapFromProductBookEntity(productBhaavBook));
        }
        return response;
    }

    /**
     * getAllRequest - Retrieves all Product Sauda Requests for the current day.
     * Logic: Fetches requests from Product Sauda Responses and maps them to DTOs.
     *
     * @param dateTime       The date and time to filter requests.
     * @param includeHidden  When {@code true}, hidden saudas are included alongside visible ones.
     * @return A list of ProductSaudaResponseDTOs.
     * @throws JsonProcessingException If an error occurs while processing JSON data.
     */
    public List<ProductSaudaResponseDTO> getAllRequest(LocalDateTime dateTime, boolean includeHidden) throws JsonProcessingException {
        Map<Long, BigDecimal> openSaudaExistingIds = new HashMap<>();
        if (featureSource.isEnabled("feature.open_sauda.accessibility")) {
            openSalesSaudaRepo.findAllByCreatedAtBetweenAndDeletedFalse(dateTime.toLocalDate().atStartOfDay(), dateTime.toLocalDate().atTime(LocalTime.MAX))
                    .forEach(e -> openSaudaExistingIds.put(e.getPurchaseOrderInformationId(), e.getTotalQuantity()));
        }
        List<Long> mills = Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of());
        String millsJson = objectMapper.writeValueAsString(mills);
        LocalDate today = dateTime.toLocalDate();
        List<Long> productBhaavBookIds = productBhaavBookRepo.findAllByCreatedAtBetweenAndDeletedFalse(today.atStartOfDay(), today.atTime(23, 59, 59))
                .stream().filter(book -> book.getMillIds().stream().anyMatch(userAuthProvider.getUserDetails().getMills()::contains))
                .map(ProductBhaavBook::getId).toList();
        List<ProductSaudaResponse> productSaudaResponses = includeHidden
                ? productSaudaResponseRepo.findAllByProductBhaavBookIdsIncludingHidden(productBhaavBookIds)
                : productSaudaResponseRepo.findAllByProductBhaavBookIds(productBhaavBookIds);
        List<ProductSaudaResponse> directSaudas = includeHidden
                ? productSaudaResponseRepo.findAllDirectSaudaIncludingHidden(today.atStartOfDay(), today.atTime(23, 59, 59), millsJson)
                : productSaudaResponseRepo.findAllDirectSauda(today.atStartOfDay(), today.atTime(23, 59, 59), millsJson);
        return Stream.concat(
                productSaudaResponses.stream(),
                directSaudas.stream()
        ).distinct().map(this::mapFromProductSaudaResponseEntity).peek(
                dto -> {
                    if (openSaudaExistingIds.containsKey(dto.getId())) {
                        BigDecimal totalQuantity = openSaudaExistingIds.get(dto.getId());
                        dto.setOpenSauda(true);
                        dto.setTotalQuantity(totalQuantity);
                        // Opposite rule: for open-sauda, totalQuantityInQuintals should mirror totalQuantity.
                        dto.setTotalQuantityInQuintals(totalQuantity);
                    }
                }
        ).toList();
    }

    /**
     * salesExecutiveProcess - Processes a Product Sauda Response by a sale executive.
     * Logic: Updates the officer status, negotiates prices, and generates a Sauda ID if committed.
     *
     * @param productSaudaResponseDTO The DTO containing the sale executive's response details.
     * @return The updated ProductSaudaResponseDTO.
     * @throws EntityNotFoundException If the Product Sauda Response is not found.
     */
    @Transactional
    public ProductSaudaResponseDTO salesExecutiveProcess(ProductSaudaResponseDTO productSaudaResponseDTO) throws EntityNotFoundException {
        ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(productSaudaResponseDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null)));
        productSaudaResponse.setDirectRequest(false);
        productSaudaResponse.setOfficerStatus(
                productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.REJECT) ? ProductResponse.REJECT :
                        productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.COMMIT) ? ProductResponse.SCHEDULED :
                        productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.REQUEST) ? ProductResponse.REQUEST :
                        productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.NEGOTIATE) ? ProductResponse.NEGOTIATE : ProductResponse.PENDING);

        productSaudaResponse.setResponseTimeStamps(LocalDateTime.now());
//        productSaudaResponse.setResponseByUserId(userAuthProvider.getUser().getId());

        if (productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.NEGOTIATE)) {
            productSaudaResponse.setOfficerNegotiatedPrice(productSaudaResponseDTO.getOfficerNegotiatedPrice());
            productSaudaResponse.setLatestResponsePrice(productSaudaResponseDTO.getOfficerNegotiatedPrice());
            productSaudaResponse.setNegotiationProcess(true);
            productSaudaResponse.setDirectRequest(true);
        }

        if (productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.COMMIT)) {
            productSaudaResponse.setNegotiationProcess(false);
            List<String> saudaIds = productSaudaResponseRepo.findAllSaudaIdsWhichAreNotNull();
            productSaudaResponse.setProductSaudaId(salesSaudaHelper.generateSaudaId(saudaIds));
            if (Objects.requireNonNullElse(productSaudaResponse.getMillIds(), new ArrayList<>()).isEmpty())
                productSaudaResponse.setMillIds(userAuthProvider.getUserDetails().getMills());
            productSaudaResponseRepo.save(productSaudaResponse);
            generatePurchaseOrderInformation(productSaudaResponse);

            productSaudaResponseDTO.getSaudaTerm().setProductSaudaResponseId(productSaudaResponse.getId());
            productSaudaTermService.createProductSaudaTerm(productSaudaResponseDTO.getSaudaTerm());

        } else {
            if (Objects.requireNonNullElse(productSaudaResponse.getMillIds(), new ArrayList<>()).isEmpty())
                productSaudaResponse.setMillIds(userAuthProvider.getUserDetails().getMills());
            productSaudaResponseRepo.save(productSaudaResponse);
        }

        ProductSaudaResponseDTO dto = this.mapFromProductSaudaResponseEntity(productSaudaResponse);
        SuppliersId supplier = new SuppliersId(productSaudaResponse.getBrokerId(), productSaudaResponse.getCustomerId());
        if (productSaudaResponse.getOfficerStatus().equals(ProductResponse.SCHEDULED)) {
            notificationServiceSales.sendApproveNotification(supplier, productSaudaResponse); // Send success massage
        } else if (productSaudaResponse.getOfficerStatus().equals(ProductResponse.NEGOTIATE)) {
            notificationServiceSales.negotiationMassageSend(supplier, productSaudaResponse);
        } else if (productSaudaResponse.getOfficerStatus().equals(ProductResponse.REJECT)) {
            notificationServiceSales.sendRejectNotification(supplier, productSaudaResponse); // Send reject massage
        }

        if (productSaudaResponse.getOfficerStatus().equals(ProductResponse.COMMIT) ||
                productSaudaResponse.getOfficerStatus().equals(ProductResponse.REJECT) || productSaudaResponse.getOfficerStatus().equals(ProductResponse.REQUEST)) {
            sendExecutiveNotification(dto, productSaudaResponse.getOfficerStatus());
        }

        return dto;
    }

    /**
     * getDirectSalesParams - Retrieves parameters for direct sale.
     * Logic: Fetches freight and additional expenses grouped by region and product.
     *
     * @return A DirectSalesParams object containing freight and additional expenses record.
     */
    public DirectSalesParams getDirectSalesParams() {
        Map<Long, List<Freight>> groupedFreights = freightRepo.findAllByMillIdInAndDeletedFalse(
                        userAuthProvider.getUserDetails().getMills()
                ).stream()
                .collect(Collectors.groupingBy(Freight::getRegionId));

        List<FreightRecord> freightRecords = groupedFreights.entrySet().stream()
                .map(entry -> {
                    Long regionId = entry.getKey();
                    List<Freight> freights = entry.getValue();

                    // Calculate average for amountPerQuintal if more than one record exists
                    BigDecimal averageAmountPerQuintal = freights.size() == 1
                            ? freights.get(0).getAmountPerQuintal()
                            : freights.stream()
                            .map(Freight::getAmountPerQuintal)
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .divide(BigDecimal.valueOf(freights.size()), 3, RoundingMode.DOWN);

                    // Assuming amountPerBag from the first record; adjust if needed
                    BigDecimal amountPerBag = freights.get(0).getAmountPerBag();

                    return new FreightRecord(regionId, averageAmountPerQuintal, amountPerBag);
                })
                .toList();

        // Define a composite key record for grouping
        record RegionProductKey(Long regionId, Long productId) {
        }

        Map<RegionProductKey, List<AdditionalExpensivenessRecord>> groupedExpenses = additionalExpensesRepo
                .findAllByMillIdInAndDeletedFalse(userAuthProvider.getUserDetails().getMills())
                .stream()
                .map(
                        additionalExpense -> new AdditionalExpensivenessRecord(
                                additionalExpense.getRegionId(),
                                additionalExpense.getProductId(),
                                additionalExpense.getPricePerQuintal(),
                                additionalExpense.getPricePerBag()
                        )
                )
                .collect(Collectors.groupingBy(e -> new RegionProductKey(e.regionId(), e.productId())));

        List<AdditionalExpensivenessRecord> expensivenessRecords = groupedExpenses.entrySet().stream()
                .map(entry -> {
                    RegionProductKey key = entry.getKey();
                    List<AdditionalExpensivenessRecord> expenses = entry.getValue();

                    // Calculate average for pricePerQuintal if more than one record exists
                    BigDecimal averagePricePerQuintal = expenses.size() == 1
                            ? expenses.get(0).pricePerQuintal()
                            : expenses.stream()
                            .map(AdditionalExpensivenessRecord::pricePerQuintal)
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .divide(expenses.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(expenses.size()), 3, RoundingMode.DOWN);

                    // For pricePerBag, we assume the value from the first record in the group
                    BigDecimal averagePricePerBag = expenses.size() == 1
                            ? expenses.get(0).pricePerBag()
                            : expenses.stream()
                            .map(AdditionalExpensivenessRecord::pricePerBag)
                            .filter(Objects::nonNull)
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .divide(expenses.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(expenses.size()), 3, RoundingMode.DOWN);

                    return new AdditionalExpensivenessRecord(key.regionId(), key.productId(), averagePricePerQuintal, averagePricePerBag);
                })
                .toList();

        return new DirectSalesParams(freightRecords, expensivenessRecords);
    }

    // ── Order → SalesStandardLoanSauda auto-creation ───────────────────────

    /**
     * autoCreateFromOrder - Automatically creates a standardLoanSauda whenever a new Order is placed.
     * Runs in its own REQUIRES_NEW transaction so a sauda failure never rolls back the Order.
     *
     * @param order          The newly saved Order entity.
     * @param productDetails The order line items (productBagMappingId + quantity + unitRate).
     */
    @org.springframework.transaction.annotation.Transactional(propagation = Propagation.REQUIRES_NEW)
    public void autoCreateFromOrder(Order order, List<ProductWiseInfoRequest> productDetails) {
        log.info("Auto-creating standardLoanSauda for order: {}", order.getOrderNumber());
        Broker broker = brokerRepo.findByIdAndDeletedFalse(order.getRetailerId()).orElse(
                Broker.builder().id(order.getRetailerId()).build()
        );

        // ── Resolve Retailer contact / address / region ──────────────────────
        String contactName = Objects.requireNonNullElse(broker.getName(), "");
        String mobileNumber = Objects.requireNonNullElse(broker.getWhatsappNumber(), "");
        String address = StringUtils.hasText(broker.getAddress()) ? broker.getAddress() : "";
        Long regionId = broker.getAssociatedRegion();

        // ── customerId maps to the distributor on the order ──────────────────
        Long customerId = order.getDistributorId() != null ? order.getDistributorId() :
                broker.getAssociatedTrader() != null ? broker.getAssociatedTrader() : 0L;
        Long brokerId = order.getRetailerId() != null ? order.getRetailerId() : 0L;

        LocalDateTime now = LocalDateTime.now();

        // ── Build DirectProductRequest list from order lines ─────────────────
        List<DirectProductRequest> productRequests = productDetails.stream()
                .map(pwd -> new DirectProductRequest(
                        pwd.getProductBagMappingId(),
                        null,                                                                      // outsourceMainProductId
                        null,                                                                      // quantityPerUnit
                        pwd.getQuantity() != null ? BigDecimal.valueOf(pwd.getQuantity()) : null,  // quantityPerBag
                        pwd.getUnitRate(),                                                         // productUnitPrice
                        BigDecimal.ZERO,                                                           // freightAmount (EX_MILL)
                        BigDecimal.ZERO                                                            // additionalAmount
                ))
                .collect(Collectors.toList());

        // ── Default sauda term ────────────────────────────────────────────────
        ProductSaudaTermDTO saudaTerm = ProductSaudaTermDTO.builder()
                .paymentDays(0)
                .advancePayment(false)
                .loadingChargesState(LoadingChargesState.EXTRA)
                .productDiscountState(ProductDiscountState.PERCENTAGE)
                .discount(BigDecimal.ZERO)
                .discountUnit("Percentage")
                .remarks("Auto-created from order " + order.getOrderNumber())
                .build();

        // ── Assemble the PurchaseOrderInformationDTO ──────────────────────────
        PurchaseOrderInformationDTO dto = PurchaseOrderInformationDTO.builder()
                .brokerId(brokerId)
                .customerId(customerId)
                .contactName(contactName)
                .mobileNumber(mobileNumber)
                .address(address)
                .regionId(regionId)
                .purchaseOrderDate(now)
                .deliveryType(DeliveryType.EX_MILL)
                .billingAmount(order.getOrderValue())
                .freightAmount(BigDecimal.ZERO)
                .additionalAmount(BigDecimal.ZERO)
                .discount(BigDecimal.ZERO)
                .discountUnit("")
                .GST(BigDecimal.ZERO)
                .totalAmount(order.getOrderValue())
                .expectedDeliveryDate(now.plusDays(7))
                .saudaExpiry(now.plusDays(30))
                .productRequests(productRequests)
                .saudaTerm(saudaTerm)
                .type("BAG")
                .networkSauda(false)
                .swapSauda(false)
                .build();

        this.standardLoanSauda(dto);
        log.info("Auto-created standardLoanSauda successfully for order: {}", order.getOrderNumber());
    }

    /**
     * standardLoanSauda - Creates a direct standard loan sauda (Purchase Order Information + related entities).
     */
    @Transactional
    public PurchaseOrderInformationDTO standardLoanSauda(PurchaseOrderInformationDTO purchaseOrderInformationDTO) {
        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();
        log.info("Direct Dispatch Information region: {}", purchaseOrderInformationDTO.getRegion());
        if (purchaseOrderInformationDTO.getBrokerId() != null && purchaseOrderInformationDTO.getBrokerId() <= 0L) {
            purchaseOrderInformationDTO.setBrokerId(null);
        }
        if (purchaseOrderInformationDTO.getCustomerId() != null && purchaseOrderInformationDTO.getCustomerId() <= 0L) {
            purchaseOrderInformationDTO.setCustomerId(null);
        }
        PurchaseOrderInformation purchaseOrderInformation = modelMapper.map(purchaseOrderInformationDTO, PurchaseOrderInformation.class);
        purchaseOrderInformation.setGST(purchaseOrderInformationDTO.getGST()); // explicitly save GST
        salesSaudaHelper.applyScheduledDeliveryDates(
                purchaseOrderInformation,
                purchaseOrderInformationDTO.getScheduledDeliveryDate(),
                purchaseOrderInformationDTO.getExpectedDeliveryDate());
        if (purchaseOrderInformation.getExpectedDeliveryDate() == null
                && purchaseOrderInformationDTO.getExpectedDeliveryDate() != null) {
            purchaseOrderInformation.setExpectedDeliveryDate(
                    purchaseOrderInformationDTO.getExpectedDeliveryDate().toLocalDate().atTime(23, 59, 59));
        }
        if (purchaseOrderInformationDTO.getSaudaExpiry() != null)
            purchaseOrderInformation.setSaudaExpiry(purchaseOrderInformationDTO.getSaudaExpiry().toLocalDate().atTime(23, 59, 59));
        else
            purchaseOrderInformation.setSaudaExpiry(LocalDate.now().atTime(23, 59, 59));

        // Auto-generate PO number if not provided by the user
        if (!StringUtils.hasText(purchaseOrderInformation.getPurchaseOrderNumber())) {
            List<String> existingPoNumbers = purchaseOrderInformationRepo.findAllPoNumbersWhichAreNotNull();
            purchaseOrderInformation.setPurchaseOrderNumber(salesSaudaHelper.generatePoNumber(existingPoNumbers));
        }

        ProductSaudaResponse saveProductSaudaResponse = this.saveProductSaudaResponse(purchaseOrderInformationDTO);
        purchaseOrderInformation.setProductSaudaResponseId(saveProductSaudaResponse.getId());
        PurchaseOrderInformation savepurchaseOrderInformation = purchaseOrderInformationRepo.save(purchaseOrderInformation);
        purchaseOrderInformationDTO.getProductRequests().forEach(
                product -> {
                    BigDecimal valuePerQuintal;
                    BigDecimal valuePerBag;
                    String type;
                    ProductBagMapping pbm = productBagMappingRepo.findById(product.id()).orElse(null);
                    BigDecimal bw = (pbm != null && pbm.getBagWeight() != null) ? BigDecimal.valueOf(pbm.getBagWeight()) : BigDecimal.ONE;
                    BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;

                    if (product.quantityPerBag() != null) {
                        valuePerQuintal = salesSaudaHelper.getQuintalValueFromBag(product.quantityPerBag(), bw, npu);
                        valuePerBag = product.quantityPerBag();
                        type = "BAG";
                    } else if (product.quantityPerUnit() != null) {
                        valuePerQuintal = product.quantityPerUnit();
                        valuePerBag = salesSaudaHelper.getBagValueFromQuintal(product.quantityPerUnit(), bw, npu);
                        type = "QUINTAL";
                    } else {
                        valuePerQuintal = null;
                        valuePerBag = null;
                        type = null;
                    }

                    DirectSaudaProduct directSaudaProduct = DirectSaudaProduct.builder()
                            .productId(product.id())
                            .outsourceMainProductId(product.outsourceMainProductId())
                            .productQuantityPerQuintal(valuePerQuintal)
                            .productQuantityPerBag(valuePerBag)
                            .unitPricePerQuintal(Objects.requireNonNullElseGet(product.productUnitPrice(), () -> {
                                List<ExMillPrice> exMillPrices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(product.id(), authUserDetails.getMills());
                                return exMillPrices.stream()
                                        .map(ExMillPrice::getUnitPricePerQuintal)
                                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                                        .divide(exMillPrices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(exMillPrices.size()), 3, RoundingMode.DOWN);
                            }))
                            .type(type)
                            .purchaseOrderInformationId(savepurchaseOrderInformation)
                            .build();

                    if (purchaseOrderInformationDTO.getDeliveryType().equals(DeliveryType.EX_MILL)) {
                        directSaudaProduct.setFreightAmount(BigDecimal.ZERO);
                        directSaudaProduct.setAdditionalAmount(BigDecimal.ZERO);
                    } else {
                        directSaudaProduct.setFreightAmount(product.freightAmount());
                        directSaudaProduct.setAdditionalAmount(product.additionalAmount());
                    }

                    directSaudaProductRepo.save(directSaudaProduct);
                }
        );
        purchaseOrderInformationDTO.getSaudaTerm().setProductSaudaResponseId(saveProductSaudaResponse.getId());
        productSaudaTermService.createProductSaudaTerm(purchaseOrderInformationDTO.getSaudaTerm());
        SuppliersId suppliersId = new SuppliersId(purchaseOrderInformationDTO.getBrokerId(), purchaseOrderInformationDTO.getCustomerId());

        if (purchaseOrderInformationDTO.getDeliveryType().equals(DeliveryType.FOR)) {
            transportRequestRepo.save(TransportRequest.builder()
                    .regionId(purchaseOrderInformationDTO.getRegionId())
                    .productIds(List.of())
                    .status(ResponseStatus.PENDING)
                    .type(TransportSaudaType.INITIAL)
                    .productSaudaResponseId(saveProductSaudaResponse.getId())
                    .build());
        }

        PurchaseOrderInformationDTO responseDto = this.mapFromDirectDispatchEntity(savepurchaseOrderInformation);
        ProductSaudaResponseDTO data = this.mapFromProductSaudaResponseEntity(saveProductSaudaResponse);
        sendCreateSalesSaudaNotification(responseDto, data, DeliveryType.FOR);
        notificationServiceSales.sendDirectApproveNotification(suppliersId, responseDto);
        return responseDto;
    }

    /**
     * getPurchaseOrderInformation - Retrieves Purchase Order Information by ID.
     * Logic: Fetches the Purchase Order Information entity and maps it to a DTO.
     *
     * @param id The ID of the Purchase Order Information to retrieve.
     * @return The PurchaseOrderInformationDTO.
     * @throws EntityNotFoundException If the Purchase Order Information is not found.
     */
    public PurchaseOrderInformationDTO getPurchaseOrderInformation(Long id) throws EntityNotFoundException {
        PurchaseOrderInformation purchaseOrderInformation = purchaseOrderInformationRepo.findByIdAndDeletedFalse(id).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));
        return this.mapFromDirectDispatchEntity(purchaseOrderInformation);
    }

    /**
     * saudaStatusReport - Generates a Sauda status report for a given date range.
     * Logic: Fetches Purchase Order Information and product details within the date range.
     * Returns data like getSalesPendingSauda() - quantity in Bag & price in quintal.
     *
     * @param fromDate The start date of the report (optional when search is provided).
     * @param toDate   The end date of the report (optional when search is provided).
     * @param search          Optional search keyword matched against party name, broker name, or sauda ID.
     *                        When provided without dates, searches across all records regardless of date.
     * @param includeHidden   When {@code true}, hidden saudas are included alongside visible ones.
     * @return A map containing the report and product list.
     */
    public Map<String, Object> saudaStatusReport(LocalDateTime fromDate, LocalDateTime toDate, String search, boolean includeHidden) {
        return saudaStatusReport(fromDate, toDate, search, includeHidden, null, null);
    }

    public Map<String, Object> saudaStatusReport(
            LocalDateTime fromDate,
            LocalDateTime toDate,
            String search,
            boolean includeHidden,
            Long millId,
            String order
    ) {
        // Normalise search: treat blank as null so SQL `:search IS NULL` branch fires
        final String searchParam = (search != null && !search.isBlank()) ? search.trim() : null;
        Sort.Direction createdAtOrder = ReportQueryHelper.parseCreatedAtOrder(order);

        // Resolve date range only when at least one date is provided or no search term
        final LocalDateTime resolvedFrom;
        final LocalDateTime resolvedTo;
        if (fromDate != null || toDate != null) {
            // Apply date filter
            resolvedFrom = Objects.requireNonNullElse(fromDate, LocalDateTime.now()).toLocalDate().atStartOfDay();
            resolvedTo = Objects.requireNonNullElse(toDate, resolvedFrom.toLocalDate().atTime(23, 59, 59));
        } else if (searchParam == null) {
            // No search and no dates – default to today
            resolvedFrom = LocalDateTime.now().toLocalDate().atStartOfDay();
            resolvedTo = resolvedFrom.toLocalDate().atTime(23, 59, 59);
        } else {
            // Search provided without dates – skip date filter (pass null to repo)
            resolvedFrom = null;
            resolvedTo = null;
        }

        List<Long> filterMillIds = resolveReportMillIds(millId);
        String millIdsJson = null;
        try {
            millIdsJson = filterMillIds.isEmpty() ? null : objectMapper.writeValueAsString(filterMillIds);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        // Fetch entities first so we can build the open-sauda enrichment map in a single DB call
        List<PurchaseOrderInformation> entities = purchaseOrderInformationRepo
                .findAllByCreatedAtBetweenAndDeletedFalseWithSearch(
                        resolvedFrom, resolvedTo, searchParam, includeHidden, millIdsJson);

        // Build open-sauda map: purchaseOrderInformationId → OpenSalesSauda (one batch query)
        Map<Long, com.upheadmanagment.millmitra.entity.sauda.sales.OpenSalesSauda> openSaudaMap = new HashMap<>();
        if (!entities.isEmpty()) {
            List<Long> poiIds = entities.stream().map(PurchaseOrderInformation::getId).toList();
            openSalesSaudaRepo.findAllByPurchaseOrderInformationIdInAndDeletedFalse(poiIds)
                    .forEach(oss -> openSaudaMap.put(oss.getPurchaseOrderInformationId(), oss));
        }

        // Pre-load officers in one batch – HashMap must not be mutated inside parallelStream
        List<Long> officerIds = entities.stream()
                .map(PurchaseOrderInformation::getCreatedBy)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, User> userMap = new HashMap<>();
        if (!officerIds.isEmpty()) {
            userRepo.findByIdInAndDeletedFalse(officerIds)
                    .forEach(user -> userMap.put(user.getId(), user));
        }

        // Fetch data and apply conversion in a single stream for optimization
        List<PurchaseOrderInformationDTO> reportData = entities
                .parallelStream()
                .map(entity -> {
                    PurchaseOrderInformationDTO dto = this.mapFromDirectDispatchEntity(entity);
                    if (dto != null) {
                        // Enrich with openSauda flag and totalQuantity
                        if (openSaudaMap.containsKey(entity.getId())) {
                            dto.setOpenSauda(true);
                            dto.setTotalQuantity(openSaudaMap.get(entity.getId()).getTotalQuantity());
                            dto.setTotalQuantityInQuintals(openSaudaMap.get(entity.getId()).getTotalQuantity()); // Assuming same value for both fields
                        }
                        // Map officer from the createdBy audit field
                        if (entity.getCreatedBy() != null) {
                            dto.setOfficer(this.mapFromUserEntity(userMap.get(entity.getCreatedBy())));
                        }
                        // Apply BAG to QUINTAL conversion like getSalesPendingSauda()
                        if (dto.getProduct() != null) {
                            dto.getProduct().forEach(productDto -> {
                                ProductDTO product = productDto.getProduct();
//                                if ("BAG".equalsIgnoreCase(product.getType())) {
//                                    // Convert price from BAG to QUINTAL
//                                    BigDecimal convertedPrice = salesSaudaHelper.getQuintalPriceFromBagPrice(product.getSaudaAmount(), productDto.getBagWeight());
//                                    product.setSaudaAmount(convertedPrice);
//                                    product.setType("QUINTAL");
//                                }
                            });
                        }
                    }
                    return dto;
                })
                .filter(Objects::nonNull)
                .sorted(ReportQueryHelper.baseDtoCreatedAtComparator(createdAtOrder))
                .toList();

        return Map.of(
                "report", reportData,
                "productList", productBagMappingRepo.findAllByDeletedFalse().stream().map(productService::mapFromProductBagMapping).toList()
        );
    }

    /**
     * swapForToExMill – Converts a FOR sauda to EX_MILL.
     * <p>
     * For every {@link DirectSaudaProduct} the unit price is adjusted so that the combined
     * per-unit cost (unitPrice + freight) stays the same after applying the new EX_MILL freight:
     * <pre>
     *   newUnitPrice = oldUnitPrice + oldFreight − newFreight
     * </pre>
     * BAG products derive the per-bag freight from the product's {@code bagWeight}:
     * <pre>
     *   freightPerBag = freightAmount × bagWeight / 100
     *   e.g. freightAmount = 10 /quintal, bagWeight = 50 kg → freightPerBag = 5
     * </pre>
     * QUINTAL products use {@code freightAmount} directly.  Total freight and total amount on the
     * {@link PurchaseOrderInformation} are recalculated from the updated product rows.
     * A {@link PurchaseOrderInfoLog} snapshot is saved before the PO is modified so that
     * {@link #undoSwapForToExMill} can restore original values if needed.
     *
     * @param id            PurchaseOrderInformation entity ID.
     * @param freightAmount New freight amount per quintal supplied by the user.
     *                      For BAG products the per-bag rate is derived as
     *                      {@code freightAmount × bagWeight / 100}.
     * @return Updated {@link PurchaseOrderInformationDTO}.
     * @throws EntityNotFoundException  PurchaseOrderInformation not found.
     * @throws InvalidArgumentException Delivery type is not FOR.
     */
    @Transactional
    public PurchaseOrderInformationDTO swapForToExMill(Long id, BigDecimal freightAmount)
            throws EntityNotFoundException, InvalidArgumentException {

        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess(
                        "ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        if (!poi.getDeliveryType().equals(DeliveryType.FOR)) {
            throw new InvalidArgumentException(massagesUtil.languageProcess(
                    "ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.InvalidDeliveryType.message", null));
        }

        var totals = new Object() {
            BigDecimal freight = BigDecimal.ZERO;
            BigDecimal amount = BigDecimal.ZERO;
        };

        // ── Per-product price and freight adjustment ──────────────────────────────────
        directSaudaProductRepo.findByPurchaseOrderInformationId(poi).forEach(p -> {
            if (p.getType().equalsIgnoreCase("BAG")) {
                // freightPerBag = freightAmount (per quintal) × bagWeight / 100
                // e.g. freightAmount=10, bagWeight=50 kg → freightPerBag = 10 × 50 / 100 = 5
                double bagWeight = productBagMappingRepo.findById(p.getProductId())
                        .map(ProductBagMapping::getBagWeight)
                        .orElse(100.0);
                BigDecimal freightPerBag = freightAmount
                        .multiply(BigDecimal.valueOf(bagWeight))
                        .divide(BigDecimal.valueOf(100), 3, RoundingMode.HALF_UP);

                // newUnitPrice = oldUnitPrice + oldFreight − newFreightPerBag
                BigDecimal newUnitPrice = p.getUnitPricePerQuintal()
                        .add(p.getFreightAmount().subtract(freightPerBag));
                p.setUnitPricePerQuintal(newUnitPrice);
                p.setFreightAmount(freightPerBag);
                BigDecimal qty = Objects.requireNonNullElse(p.getProductQuantityPerBag(), BigDecimal.ZERO);
                totals.freight = totals.freight.add(freightPerBag.multiply(qty));
                totals.amount = totals.amount.add(newUnitPrice.multiply(qty));
            } else {
                // newUnitPrice = oldUnitPrice + oldFreight − newFreightPerQuintal
                BigDecimal newUnitPrice = p.getUnitPricePerQuintal()
                        .add(p.getFreightAmount().subtract(freightAmount));
                p.setUnitPricePerQuintal(newUnitPrice);
                p.setFreightAmount(freightAmount);
                BigDecimal qty = Objects.requireNonNullElse(p.getProductQuantityPerQuintal(), BigDecimal.ZERO);
                totals.freight = totals.freight.add(freightAmount.multiply(qty));
                totals.amount = totals.amount.add(newUnitPrice.multiply(qty));
            }
            directSaudaProductRepo.save(p);
        });

        // ── Save PO log snapshot (before modifying PO) ───────────────────────────────
        PurchaseOrderInformation finalPoi = poi;
        PurchaseOrderInfoLog poLog = purchaseOrderInfoLogRepo.findByPurchaseOrderInfoId(poi.getId())
                .orElseGet(() -> PurchaseOrderInfoLog.builder()
                        .purchaseOrderInfoId(finalPoi.getId())
                        .build());
        BeanUtils.copyProperties(poi, poLog);
        purchaseOrderInfoLogRepo.save(poLog);

        // ── Update PO billing details ─────────────────────────────────────────────────
        poi.setDeliveryType(DeliveryType.EX_MILL);
        poi.setFreightAmount(totals.freight);
        poi.setTotalAmount(totals.amount.add(
                Objects.requireNonNullElse(poi.getAdditionalAmount(), BigDecimal.ZERO)));
        poi.setSwapSauda(true);
        poi = purchaseOrderInformationRepo.save(poi);

        // ── Sync ProductSaudaResponse delivery type ───────────────────────────────────
        productSaudaResponseRepo.findById(poi.getProductSaudaResponseId()).ifPresent(r -> {
            r.setDeliveryType(DeliveryType.EX_MILL);
            if (Objects.requireNonNullElse(r.getMillIds(), new ArrayList<>()).isEmpty())
                r.setMillIds(userAuthProvider.getUserDetails().getMills());
            productSaudaResponseRepo.save(r);
        });

        return this.mapFromDirectDispatchEntity(poi);
    }

    /**
     * undoSwapForToExMill – Reverts an EX_MILL sauda back to FOR.
     * <p>
     * <b>With {@code regionId}</b> (optional): freight is resolved from the freight-rate table
     * for that region/mill.  Each product's unit price is adjusted via reverse arithmetic so
     * that the combined per-unit cost (unitPrice + freight) is preserved:
     * <pre>
     *   newUnitPrice = currentUnitPrice + currentFreight − regionFreight
     *   newFreight   = regionFreight
     * </pre>
     * Total freight and total amount are recalculated from the updated product rows.
     * <p>
     * <b>Without {@code regionId}</b>: product prices are left unchanged; total freight and
     * total amount are recalculated directly from the current product rows (no price mutation).
     *
     * @param id       PurchaseOrderInformation entity ID.
     * @param regionId (optional) Region entity ID used to resolve the FOR freight rate.
     * @return Updated {@link PurchaseOrderInformationDTO}.
     * @throws EntityNotFoundException  PurchaseOrderInformation not found.
     * @throws InvalidArgumentException Delivery type is not EX_MILL.
     */
    @Transactional
    public PurchaseOrderInformationDTO undoSwapForToExMill(Long id, Long regionId)
            throws EntityNotFoundException, InvalidArgumentException {

        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess(
                        "ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        if (!poi.getDeliveryType().equals(DeliveryType.EX_MILL)) {
            throw new InvalidArgumentException(massagesUtil.languageProcess(
                    "ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.InvalidDeliveryType.message", null));
        }

        // ── Resolve freight from region (only when regionId is supplied) ──────────────
        final BigDecimal[] freightPerQuintal = {BigDecimal.ZERO};
        final BigDecimal[] freightPerBag = {BigDecimal.ZERO};

        if (regionId != null) {
            List<Long> millIds = Objects.requireNonNullElse(
                    poi.getAssociatedMillIds(), userAuthProvider.getUserDetails().getMills());
            List<Freight> freightList = freightRepo.findByRegionIdAndMillIdInAndDeletedFalse(regionId, millIds);
            int divisor = freightList.isEmpty() ? 1 : freightList.size();
            freightPerQuintal[0] = freightList.stream()
                    .map(Freight::getAmountPerQuintal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(divisor), 3, RoundingMode.DOWN);
            freightPerBag[0] = freightList.stream()
                    .map(Freight::getAmountPerBag)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(divisor), 3, RoundingMode.DOWN);
        }

        var totals = new Object() {
            BigDecimal freight = BigDecimal.ZERO;
            BigDecimal amount = BigDecimal.ZERO;
        };

        // ── Per-product freight revert ────────────────────────────────────────────────
        for (DirectSaudaProduct p : directSaudaProductRepo.findByPurchaseOrderInformationId(poi)) {
            if (regionId != null) {
                // Reverse arithmetic: newUnitPrice = currentUnitPrice + currentFreight − regionFreight
                if (p.getType().equalsIgnoreCase("BAG")) {
                    BigDecimal newUnitPrice = p.getUnitPricePerQuintal()
                            .add(p.getFreightAmount().subtract(freightPerBag[0]));
                    p.setUnitPricePerQuintal(newUnitPrice);
                    p.setFreightAmount(freightPerBag[0]);
                    BigDecimal qty = Objects.requireNonNullElse(p.getProductQuantityPerBag(), BigDecimal.ZERO);
                    totals.freight = totals.freight.add(freightPerBag[0].multiply(qty));
                    totals.amount = totals.amount.add(newUnitPrice.multiply(qty));
                } else {
                    BigDecimal newUnitPrice = p.getUnitPricePerQuintal()
                            .add(p.getFreightAmount().subtract(freightPerQuintal[0]));
                    p.setUnitPricePerQuintal(newUnitPrice);
                    p.setFreightAmount(freightPerQuintal[0]);
                    BigDecimal qty = Objects.requireNonNullElse(p.getProductQuantityPerQuintal(), BigDecimal.ZERO);
                    totals.freight = totals.freight.add(freightPerQuintal[0].multiply(qty));
                    totals.amount = totals.amount.add(newUnitPrice.multiply(qty));
                }
                directSaudaProductRepo.save(p);
            } else {
                // No regionId – keep product prices as-is; just recalculate PO totals
                if (p.getType().equalsIgnoreCase("BAG")) {
                    BigDecimal qty = Objects.requireNonNullElse(p.getProductQuantityPerBag(), BigDecimal.ZERO);
                    totals.freight = totals.freight.add(
                            Objects.requireNonNullElse(p.getFreightAmount(), BigDecimal.ZERO).multiply(qty));
                    totals.amount = totals.amount.add(
                            Objects.requireNonNullElse(p.getUnitPricePerQuintal(), BigDecimal.ZERO).multiply(qty));
                } else {
                    BigDecimal qty = Objects.requireNonNullElse(p.getProductQuantityPerQuintal(), BigDecimal.ZERO);
                    totals.freight = totals.freight.add(
                            Objects.requireNonNullElse(p.getFreightAmount(), BigDecimal.ZERO).multiply(qty));
                    totals.amount = totals.amount.add(
                            Objects.requireNonNullElse(p.getUnitPricePerQuintal(), BigDecimal.ZERO).multiply(qty));
                }
            }
        }

        // ── Update PO: revert delivery type and recalculate billing ──────────────────
        poi.setDeliveryType(DeliveryType.FOR);
        poi.setFreightAmount(totals.freight);
        poi.setTotalAmount(totals.amount.add(
                Objects.requireNonNullElse(poi.getAdditionalAmount(), BigDecimal.ZERO)));
        poi.setSwapSauda(false);
        if (regionId != null) {
            poi.setRegionId(regionId);
        }
        poi = purchaseOrderInformationRepo.save(poi);

        // ── Sync ProductSaudaResponse delivery type ───────────────────────────────────
        productSaudaResponseRepo.findById(poi.getProductSaudaResponseId()).ifPresent(r -> {
            r.setDeliveryType(DeliveryType.FOR);
            if (Objects.requireNonNullElse(r.getMillIds(), new ArrayList<>()).isEmpty())
                r.setMillIds(userAuthProvider.getUserDetails().getMills());
            productSaudaResponseRepo.save(r);
        });

        return this.mapFromDirectDispatchEntity(poi);
    }

    /**
     * getAllRequestForSalesHead - Retrieves all requests for the sale head.
     * Logic: Fetches Product Sauda Responses with specific statuses for the current day.
     *
     * @param requestTime The date and time to filter requests.
     * @return A list of ProductSaudaResponseDTOs.
     */
    @SneakyThrows
    public List<ProductSaudaResponseDTO> getAllRequestForSalesHead(LocalDateTime requestTime) {
        String millJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        LocalDate today = requestTime.toLocalDate();
        return Stream.concat(
                productSaudaResponseRepo.findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(List.of(ProductResponse.REQUEST.name(), ProductResponse.NEGOTIATE.name()), today.atStartOfDay(), today.atTime(23, 59, 59), millJson).stream(),
                productSaudaResponseRepo.findAllByNegotiationProcessTrueAndCreatedAtBetween(today.atStartOfDay(), today.atTime(23, 59, 59)).stream()
        ).distinct().map(this::mapFromProductSaudaResponseEntity).toList();
    }

    /**
     * getAllStatusReportList - Retrieves a status report list for the sale head.
     * Logic: Fetches Product Sauda Responses grouped by their statuses for the current day.
     *
     * @param requestTime The date and time to filter requests.
     * @return A map containing lists of ProductSaudaResponseDTOs grouped by status.
     */
    @SneakyThrows
    public Map<String, List<ProductSaudaResponseDTO>> getAllStatusReportList(LocalDateTime requestTime) {
        String millJson = objectMapper.writeValueAsString(Objects.requireNonNullElse(userAuthProvider.getUserDetails().getMills(), List.of()));
        LocalDate today = requestTime.toLocalDate();
        return Map.of(
                "commitList", productSaudaResponseRepo.findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(List.of(ProductResponse.SCHEDULED.name(), ProductResponse.COMMIT.name()), today.atStartOfDay(), today.atTime(23, 59, 59), millJson).stream().map(this::mapFromProductSaudaResponseEntity).toList(),
                "negotiationList", productSaudaResponseRepo.findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(List.of(ProductResponse.NEGOTIATE.name()), today.atStartOfDay(), today.atTime(23, 59, 59), millJson).stream().map(this::mapFromProductSaudaResponseEntity).toList(),
                "inApprovalList", productSaudaResponseRepo.findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(List.of(ProductResponse.REQUEST.name()), today.atStartOfDay(), today.atTime(23, 59, 59), millJson).stream().map(this::mapFromProductSaudaResponseEntity).toList(),
                "rejectedList", productSaudaResponseRepo.findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(List.of(ProductResponse.REJECT.name()), today.atStartOfDay(), today.atTime(23, 59, 59), millJson).stream().map(this::mapFromProductSaudaResponseEntity).toList(),
                "pendingList", productSaudaResponseRepo.findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(List.of(ProductResponse.PENDING.name()), today.atStartOfDay(), today.atTime(23, 59, 59), millJson).stream().map(this::mapFromProductSaudaResponseEntity).toList(),
                "dispatchedList", productSaudaResponseRepo.findAllByOfficerStatusAndCreatedAtBetweenAndDeletedFalse(List.of(ProductResponse.DISPATCHED.name()), today.atStartOfDay(), today.atTime(23, 59, 59), millJson).stream().map(this::mapFromProductSaudaResponseEntity).toList()
        );
    }

    // Sales Head Process

    /**
     * salesHeadProcess - Processes a Product Sauda Response by the sale head.
     * Logic: Updates the officer status, negotiates prices, and generates a Sauda ID if committed.
     *
     * @param productSaudaResponseDTO The DTO containing the sale head's response details.
     * @return The updated ProductSaudaResponseDTO.
     * @throws EntityNotFoundException If the Product Sauda Response is not found.
     */
    @Transactional
    public ProductSaudaResponseDTO salesHeadProcess(ProductSaudaResponseDTO productSaudaResponseDTO) throws EntityNotFoundException {
        ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(productSaudaResponseDTO.getId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null)));
        productSaudaResponse.setOfficerStatus(
                productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.REJECT) ? ProductResponse.REJECT :
                        productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.COMMIT) ? ProductResponse.SCHEDULED :
                        productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.NEGOTIATE) ? ProductResponse.NEGOTIATE : ProductResponse.PENDING);

        productSaudaResponse.setResponseTimeStamps(LocalDateTime.now());
//        productSaudaResponse.setResponseByUserId(userAuthProvider.getUser().getId());

        if (productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.NEGOTIATE)) {
            productSaudaResponse.setOfficerNegotiatedPrice(productSaudaResponseDTO.getOfficerNegotiatedPrice());
            productSaudaResponse.setLatestResponsePrice(productSaudaResponseDTO.getOfficerNegotiatedPrice());
            productSaudaResponse.setNegotiationProcess(true);
            productSaudaResponse.setDirectRequest(true);
        }

        if (productSaudaResponseDTO.getOfficerStatus().equals(ProductResponse.COMMIT)) {
            productSaudaResponse.setNegotiationProcess(false);
            List<String> saudaIds = productSaudaResponseRepo.findAllSaudaIdsWhichAreNotNull();
            productSaudaResponse.setProductSaudaId(salesSaudaHelper.generateSaudaId(saudaIds));
            productSaudaResponse.setDirectRequest(false);
            if (Objects.requireNonNullElse(productSaudaResponse.getMillIds(), new ArrayList<>()).isEmpty())
                productSaudaResponse.setMillIds(userAuthProvider.getUserDetails().getMills());
            productSaudaResponseRepo.save(productSaudaResponse);
            generatePurchaseOrderInformation(productSaudaResponse);
            productSaudaResponseDTO.getSaudaTerm().setProductSaudaResponseId(productSaudaResponse.getId());
            productSaudaTermService.createProductSaudaTerm(productSaudaResponseDTO.getSaudaTerm());
        } else {
            if (Objects.requireNonNullElse(productSaudaResponse.getMillIds(), new ArrayList<>()).isEmpty())
                productSaudaResponse.setMillIds(userAuthProvider.getUserDetails().getMills());
            productSaudaResponseRepo.save(productSaudaResponse);
        }

        ProductSaudaResponseDTO dto = this.mapFromProductSaudaResponseEntity(productSaudaResponse);
        SuppliersId supplier = new SuppliersId(productSaudaResponse.getBrokerId(), productSaudaResponse.getCustomerId());
        if (productSaudaResponse.getOfficerStatus().equals(ProductResponse.SCHEDULED)) {
            notificationServiceSales.sendApproveNotification(supplier, productSaudaResponse); // Send success massage
        } else if (productSaudaResponse.getOfficerStatus().equals(ProductResponse.NEGOTIATE)) {
            notificationServiceSales.negotiationMassageSend(supplier, productSaudaResponse);
        } else if (productSaudaResponse.getOfficerStatus().equals(ProductResponse.REJECT)) {
            notificationServiceSales.sendRejectNotification(supplier, productSaudaResponse); // Send reject massage
        }

        if (productSaudaResponse.getOfficerStatus().equals(ProductResponse.COMMIT) ||
                productSaudaResponse.getOfficerStatus().equals(ProductResponse.REJECT) || productSaudaResponse.getOfficerStatus().equals(ProductResponse.NEGOTIATE)) {
            sendHeadNotification(dto, productSaudaResponse.getOfficerStatus());
        }
        return dto;
    }

    /**
     * getAllCommitedSauda - Retrieves all committed Saudas for a supplier.
     * Logic: Fetches Product Sauda Responses with a scheduled status for the given supplier,
     * then enriches each DTO with the {@code openSauda} flag and {@code totalQuantity} by
     * checking {@link OpenSalesSaudaRepo} – the same enrichment applied in
     * {@link #getSalesPendingSauda}.
     *
     * @param suppliersId The ID of the supplier (broker or customer).
     * @return A list of ProductSaudaResponseDTOs.
     */
    public List<ProductSaudaResponseDTO> getAllCommitedSauda(SuppliersId suppliersId) {
        List<ProductSaudaResponse> productSaudaResponses;
        if (suppliersId.brokerId() != null)
            productSaudaResponses = productSaudaResponseRepo.findAllByBrokerIdAndOfficerStatusAndDeletedFalse(suppliersId.brokerId(), ProductResponse.SCHEDULED);
        else if (suppliersId.customerId() != null) {
            productSaudaResponses = productSaudaResponseRepo.findAllByCustomerIdAndOfficerStatusAndDeletedFalse(suppliersId.customerId(), ProductResponse.SCHEDULED);
        } else {
            productSaudaResponses = new ArrayList<>();
        }

        return productSaudaResponses.stream()
                .map(this::mapFromProductSaudaResponseEntity)
                .peek(dto -> {
                    if (dto.getPurchaseOrderInformation() != null
                            && dto.getPurchaseOrderInformation().getId() != null) {
                        openSalesSaudaRepo
                                .findByPurchaseOrderInformationId(dto.getPurchaseOrderInformation().getId())
                                .ifPresent(openSalesSauda -> {
                                    dto.setOpenSauda(true);
                                    dto.setTotalQuantity(openSalesSauda.getTotalQuantity());
                                    dto.getPurchaseOrderInformation().setOpenSauda(true);
                                    dto.getPurchaseOrderInformation().setTotalQuantity(openSalesSauda.getTotalQuantity());
                                });
                    }
                })
                .toList();
    }

    /**
     * getWhatsAppNegotiationInformation - Retrieves negotiation information for WhatsApp.
     * Logic: Fetches Product Sauda Response details for a given requirement ID and mobile number.
     *
     * @param requirementId The requirement ID.
     * @param mobileNumber  The mobile number of the supplier.
     * @return A SalesNegotiateInformation object containing negotiation details.
     * @throws EntityNotFoundException  If the supplier or product is not found.
     * @throws InvalidArgumentException If the request is invalid.
     */
    public SalesNegotiateInformation getWhatsAppNegotiationInformation(String requirementId, String mobileNumber) throws EntityNotFoundException, InvalidArgumentException {
        if (!StringUtils.hasLength(requirementId) || !StringUtils.hasLength(mobileNumber))
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.CallbackUrl.global.InvalidRequest.message", null));
        Long productId = super.collectFromRequirementId(requirementId);

        LocalDate today = LocalDate.now();
        ProductBhaavBook productBhaavBook = productBhaavBookRepo.findByProductIdAndCreatedAtBetween(productId, today.atStartOfDay(), today.atTime(23, 59, 59))
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductBhaavBookService.requestFromSupplier.EntityNotFoundException.message", null)));
        ProductSaudaResponse productSaudaResponse;

        if (brokerRepo.existsByWhatsappNumberAndSalesSupplierTrue(mobileNumber)) {
            Broker broker = brokerRepo.findByWhatsappNumberAndSalesSupplierTrue(mobileNumber).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null)));

            productSaudaResponse = productSaudaResponseRepo.findByProductBhaavBookIdAndBrokerIdAndProductId(productBhaavBook.getId(), broker.getId(), productId)
                    .orElse(ProductSaudaResponse.builder()
                            .productId(productId)
                            .productBhaavBookId(productBhaavBook.getId())
                            .brokerId(broker.getId())
                            .negotiationProcess(false)
                            .build());
        } else if (customerRepo.existsByWhatsappNumberAndSalesSupplierTrue(mobileNumber)) {
            Customer customer = customerRepo.findByWhatsappNumberAndSalesSupplierTrue(mobileNumber).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null)));
            productSaudaResponse = productSaudaResponseRepo.findByProductBhaavBookIdAndCustomerIdAndProductId(productBhaavBook.getId(), customer.getId(), productId)
                    .orElse(ProductSaudaResponse.builder()
                            .productId(productId)
                            .productBhaavBookId(productBhaavBook.getId())
                            .customerId(customer.getId())
                            .negotiationProcess(false)
                            .build());
        } else {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }

        return new SalesNegotiateInformation(
                requirementId,
                BigDecimalFormat.format(productSaudaResponse.getProductUnitPrice()),
                BigDecimalFormat.format(Objects.requireNonNullElse(productSaudaResponse.getOfficerNegotiatedPrice(), BigDecimal.ZERO))
        );
    }

    /**
     * getWhatsAppInitialInformation - Retrieves initial product information for WhatsApp.
     * Logic: Fetches Product Bhaav Books and maps them to SalesProductInformation.
     *
     * @return A SalesProductInformation object containing product details.
     * @throws InvalidArgumentException If the request is invalid.
     */
    public SalesProductInformation getWhatsAppInitialInformation(String whatsappNumber) throws InvalidArgumentException {
//        if 10 characters are not provided then throw InvalidArgumentException and if 10 characters are provided then add +91 in front of it and if +91 is already present then do nothing

        if (!StringUtils.hasLength(whatsappNumber) || whatsappNumber.length() != 10) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.CallbackUrl.global.InvalidRequest.message", null));
        }

        if (whatsappNumber.length() == 10) {
            whatsappNumber = "+91" + whatsappNumber;
        } else if (whatsappNumber.length() == 12 && !whatsappNumber.startsWith("+91")) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("SaudaService.CallbackUrl.global.InvalidRequest.message", null));
        }

        List<SalesProductInformation.SalesRequestProduct> products = new ArrayList<>();
        Optional<Broker> broker = brokerRepo.findByWhatsappNumberAndDeletedFalse(whatsappNumber);
        Optional<Customer> customer = customerRepo.findByWhatsappNumberAndDeletedFalse(whatsappNumber);
        Long associatedMill;

        Map<Long, BigDecimal> productUnitPrices = exMillPriceRepo.findAllByDeletedFalse().stream().collect(Collectors.toMap(
                ExMillPrice::getProductBagMappingId,
                ExMillPrice::getUnitPricePerQuintal,
                BigDecimal::min
        ));

        if (broker.isPresent() && Objects.nonNull(broker.get().getAssociatedPriceMillForSales())) {
            associatedMill = broker.get().getAssociatedPriceMillForSales();
            productUnitPrices = exMillPriceRepo.findAllByMillIdInAndDeletedFalse(List.of(associatedMill)).stream().collect(Collectors.toMap(
                    ExMillPrice::getProductBagMappingId,
                    ExMillPrice::getUnitPricePerQuintal,
                    BigDecimal::min
            ));
        } else if (customer.isPresent() && Objects.nonNull(customer.get().getAssociatedPriceMillForSales())) {
            associatedMill = customer.get().getAssociatedPriceMillForSales();
            productUnitPrices = exMillPriceRepo.findAllByMillIdInAndDeletedFalse(List.of(associatedMill)).stream().collect(Collectors.toMap(
                    ExMillPrice::getProductBagMappingId,
                    ExMillPrice::getUnitPricePerQuintal,
                    BigDecimal::min
            ));
        } else {
            productUnitPrices = exMillPriceRepo.findAllByDeletedFalse().stream().collect(Collectors.toMap(
                    ExMillPrice::getProductBagMappingId,
                    ExMillPrice::getUnitPricePerQuintal,
                    BigDecimal::min
            ));
        }


        Map<Long, BigDecimal> finalProductUnitPrices = productUnitPrices;
        productBhaavBookRepo.findAllByCreatedAtBetweenAndDeletedFalse(LocalDate.now().atStartOfDay(), LocalDateTime.now().withHour(23).withMinute(59).withSecond(59))
                .forEach(productBhaavBook -> {
                    ProductBhaavBookDTO productBhaavBookDTO = super.mapFromProductBookEntity(productBhaavBook);

                    List<SalesProductInformation.SalesRequestProduct> tempProduct = productBhaavBookDTO.getProducts().stream().map(
                            product -> new SalesProductInformation.SalesRequestProduct(String.valueOf(product.getId()), product.getProductSKU(), BigDecimalFormat.format(finalProductUnitPrices.get(product.getId())))
                    ).toList();
                    products.addAll(tempProduct);
                });

        return new SalesProductInformation(
                products.size(),
                LocalDate.now(),
                "--",
                products
        );
    }

    /**
     * getWhatsAppProductInformation - Retrieves product information for WhatsApp.
     * Logic: Fetches product details for the given product IDs.
     *
     * @param productIds The list of product IDs to retrieve.
     * @return A list of SalesRequestProduct objects containing product details.
     */
    public List<SalesProductInformation.SalesRequestProduct> getWhatsAppProductInformation(List<Long> productIds) {
        List<ProductBagMappingDTO> products = productBagMappingRepo.findAllByIdsAndDeletedFalse(productIds).stream().map(productService::mapFromProductBagMapping).toList();
        Map<Long, BigDecimal> productUnitPrices = exMillPriceRepo.findAllByDeletedFalse().stream().collect(Collectors.toMap(
                ExMillPrice::getProductBagMappingId,
                ExMillPrice::getUnitPricePerQuintal,
                BigDecimal::min
        ));
        return products.stream().filter(e -> productIds.contains(e.getId())).map(
                product -> new SalesProductInformation.SalesRequestProduct(String.valueOf(product.getId()),
                        product.getProductSKU(), BigDecimalFormat.format(productUnitPrices.get(product.getId())))
        ).toList();
    }

    /**
     * saveProductSaudaResponse - Saves a Product Sauda Response.
     * Logic: Generates a unique Sauda ID, maps the DTO to an entity, and saves it in the repository.
     *
     * @param purchaseOrderInformationDTO The DTO containing details of the Purchase Order Information.
     * @return The saved ProductSaudaResponse entity.
     */
    @Transactional
    protected ProductSaudaResponse saveProductSaudaResponse(PurchaseOrderInformationDTO purchaseOrderInformationDTO) {
        List<String> saudaIds = productSaudaResponseRepo.findAllSaudaIdsWhichAreNotNull();

        ProductSaudaResponse productSaudaResponse = ProductSaudaResponse.builder()
                .brokerId(purchaseOrderInformationDTO.getBrokerId())
                .customerId(purchaseOrderInformationDTO.getCustomerId())
                .millIds(userAuthProvider.getUserDetails().getMills())
                .regionId(purchaseOrderInformationDTO.getRegionId())
                .directDispatch(true)
                .officerStatus(ProductResponse.SCHEDULED)
                .supplierStatus(ProductResponse.ACCEPT)
                .productBhaavBookId(null)
                .deliveryType(purchaseOrderInformationDTO.getDeliveryType())
                .expectedDeliveryDate(purchaseOrderInformationDTO.getExpectedDeliveryDate())
                .build();
        productSaudaResponse.setProductSaudaId(salesSaudaHelper.generateSaudaId(saudaIds));
        return productSaudaResponseRepo.save(productSaudaResponse);
    }

    /**
     * generatePurchaseOrderInformation - Generates Purchase Order Information.
     * Logic: Maps the Product Sauda Response to a Purchase Order entity, saves it, and creates related entities.
     *
     * @param productSaudaResponse The Product Sauda Response entity.
     */
    @Transactional
    protected void generatePurchaseOrderInformation(ProductSaudaResponse productSaudaResponse) {
        PurchaseOrderInformation purchaseOrderInformation = purchaseOrderInformationRepo.save(
                PurchaseOrderInformation.builder()
                        .productSaudaResponseId(productSaudaResponse.getId())
                        .brokerId(productSaudaResponse.getBrokerId())
                        .customerId(productSaudaResponse.getCustomerId())
                        .regionId(productSaudaResponse.getRegionId())
                        .deliveryType(productSaudaResponse.getDeliveryType())
                        .billingAmount(productSaudaResponse.getQuantityPerQuintal().multiply(productSaudaResponse.getProductUnitPrice()))
                        .freightAmount(productSaudaResponse.getFreightUnitPrice())
                        .expectedDeliveryDate(productSaudaResponse.getExpectedDeliveryDate())
                        .saudaExpiry(productSaudaResponse.getSaudaExpiry())
                        .productSaudaResponseId(productSaudaResponse.getId())
                        .networkSauda(true)
                        .build()
        );

        // ── Auto-complete missing bag/quintal quantity using SalesSaudaHelper ─────────────
        BigDecimal quintal = productSaudaResponse.getQuantityPerQuintal();
        BigDecimal bag = productSaudaResponse.getQuantityPerBag();
        if (quintal != null || bag != null) {
            ProductBagMapping pbmFill = productBagMappingRepo.findById(productSaudaResponse.getProductId()).orElse(null);
            BigDecimal bw = (pbmFill != null && pbmFill.getBagWeight() != null) ? BigDecimal.valueOf(pbmFill.getBagWeight()) : BigDecimal.ONE;
            BigDecimal npu = (pbmFill != null && pbmFill.getNoPerUnit() != null) ? pbmFill.getNoPerUnit() : BigDecimal.ONE;
            if (quintal != null && bag == null) {
                bag = salesSaudaHelper.getBagValueFromQuintal(quintal, bw, npu);
            } else if (bag != null && quintal == null) {
                quintal = salesSaudaHelper.getWeightInQuintal(bag, bw, npu);
            }
        }

        DirectSaudaProduct directSaudaProduct = DirectSaudaProduct.builder()
                .purchaseOrderInformationId(purchaseOrderInformation)
                .productId(productSaudaResponse.getProductId())
                .productQuantityPerQuintal(quintal)
                .productQuantityPerBag(bag)
                .unitPricePerQuintal(productSaudaResponse.getProductUnitPrice())
                .freightAmount(productSaudaResponse.getFreightUnitPrice())
                .additionalAmount(productSaudaResponse.getAdditionalExpensivenessPrice())
                .type(productSaudaResponse.getType())
                .build();

        directSaudaProductRepo.save(directSaudaProduct);

        if (purchaseOrderInformation.getDeliveryType().equals(DeliveryType.FOR)) {
            transportRequestRepo.save(TransportRequest.builder()
                    .regionId(purchaseOrderInformation.getRegionId())
                    .productIds(List.of())
                    .status(ResponseStatus.PENDING)
                    .type(TransportSaudaType.INITIAL)
                    .productSaudaResponseId(productSaudaResponse.getId())
                    .build());
        }
    }

    /**
     * sendCreateSalesSaudaNotification - Sends a notification for creating a sale Sauda.
     * Logic: Constructs a message based on the delivery type and sends it to the sale head.
     *
     * @param purchaseOrderInformationDTO The DTO containing details of the Purchase Order Information.
     * @param data                        The Product Sauda Response DTO.
     * @param deliveryType                The type of delivery (FOR or Ex-Mill).
     */
    @Async
    protected void sendCreateSalesSaudaNotification(PurchaseOrderInformationDTO purchaseOrderInformationDTO,
                                                    ProductSaudaResponseDTO data, DeliveryType deliveryType) {
        try {
            // Get the customer name, if present, or fallback to the broker's name if not
            String partyName = "Unknown";
            if (Objects.nonNull(data.getCustomerId())) {
                partyName = customerRepo.findById(data.getCustomerId())
                        .map(Customer::getName)
                        .orElse("--");
            } else if (Objects.nonNull(data.getBrokerId())) {
                partyName = brokerRepo.findById(data.getBrokerId())
                        .map(Broker::getName)
                        .orElse("--");
            }

            // Formulate the message depending on the delivery type (FOR or Ex-Mill)
            String message = deliveryType.equals(DeliveryType.FOR) ?
                    String.format("%s has created a new FOR sauda with %s",
                            userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(),
                            partyName)
                    :
                    String.format("%s has created a new Ex-Mill sauda with %s for %s",
                            userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(),
                            partyName,
                            regionRepo.findById(purchaseOrderInformationDTO.getRegionId()).map(Region::getRegionName).orElse("Unknown"));

            // Send the notification
            firebaseService.sendNotification(
                    "New Direct Sauda",
                    message,
                    "saudaSummaryList",
                    Roles.SALE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(
                                    Map.of(
                                            "title", data.getCreatedAt(),
                                            "data", data,
                                            "from", ProductResponse.COMMIT
                                    )
                            )
                    )
            );
        } catch (Exception e) {
            log.error("Error sending notification when perform create a sale sauda: {}", e.getMessage());
        }
    }

    /**
     * sendHeadNotification - Sends a notification to the sale head.
     * Logic: Constructs a message based on the Product Response status and sends it to the sale manager or head.
     *
     * @param data            The Product Sauda Response DTO.
     * @param productResponse The status of the Product Response.
     */
    @Async
    protected void sendHeadNotification(
            ProductSaudaResponseDTO data,
            ProductResponse productResponse
    ) {
        try {
            String title = switch (productResponse) {
                case COMMIT -> "Sauda Approved";
                case REJECT -> "Sauda Rejected";
                case NEGOTIATE -> "Sauda Negotiation Sent";
                default -> "--";
            };
            String partyName = "Unknown";
            if (Objects.nonNull(data.getCustomerId())) {
                partyName = customerRepo.findById(data.getCustomerId())
                        .map(Customer::getName)
                        .orElse("--");
            } else if (Objects.nonNull(data.getBrokerId())) {
                partyName = brokerRepo.findById(data.getBrokerId())
                        .map(Broker::getName)
                        .orElse("--");
            }
            String message = switch (productResponse) {
                case COMMIT -> String.format("%s's sauda for %s of %s at %s has been approved.",
                        partyName,
                        data.getQuantityPerQuintal(),
                        productBagMappingRepo.findById(data.getProductId()).map(ProductBagMapping::getProduct).map(Products::getProductName).orElse("--"),
                        data.getLatestResponsePrice()
                );
                case REJECT -> String.format("%s's sauda for %s of %s at %s has been rejected.",
                        partyName,
                        data.getQuantityPerQuintal(),
                        productBagMappingRepo.findById(data.getProductId()).map(ProductBagMapping::getProduct).map(Products::getProductName).orElse("--"),
                        data.getLatestResponsePrice()
                );
                case NEGOTIATE -> String.format("%s's sauda for %s of %s has been re-negotiated for %s.",
                        partyName,
                        data.getQuantityPerQuintal(),
                        productBagMappingRepo.findById(data.getProductId()).map(ProductBagMapping::getProduct).map(Products::getProductName).orElse("--"),
                        data.getOfficerNegotiatedPrice()
                );
                default -> "--";
            };
            firebaseService.sendNotification(
                    title,
                    message,
                    "dashboard",
                    Roles.SALE_MANAGER,
                    Map.of(
                            "index", "1"
                    )
            );
        } catch (Exception e) {
            log.error("Error sending renegotiation notification to sale manager or head: {}", e.getMessage());
        }
    }

    /**
     * sendCreateBhaavBookNotification - Sends a notification for creating a Bhaav Book.
     * Logic: Constructs a message indicating the broadcast of today's Bhaav and sends it to the store head.
     */
    @Async
    protected void sendCreateBhaavBookNotification() {
        try {
            firebaseService.sendNotification(
                    "Bhaav sent to network",
                    String.format("%s has broadcast today's bhaav to network",
                            userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName()
                    ),
                    "dashboard",
                    Roles.STORE_HEAD,
                    Map.of(
                            "index", "0"
                    )
            );
        } catch (Exception e) {
            log.error("Error sending notification 'Create Sales Sauda : Network : Catalogue details : Select Contact : Send Message': {}", e.getMessage());
        }
    }

    /**
     * sendExecutiveNotification - Sends a notification to the sale executive.
     * Logic: Constructs a message based on the Product Response status and sends it to the sale head.
     *
     * @param data            The Product Sauda Response DTO.
     * @param productResponse The status of the Product Response.
     */
    @Async
    protected void sendExecutiveNotification(
            ProductSaudaResponseDTO data,
            ProductResponse productResponse
    ) {
        String partyName = "Unknown";
        if (Objects.nonNull(data.getCustomerId())) {
            partyName = customerRepo.findById(data.getCustomerId())
                    .map(Customer::getName)
                    .orElse("--");
        } else if (Objects.nonNull(data.getBrokerId())) {
            partyName = brokerRepo.findById(data.getBrokerId())
                    .map(Broker::getName)
                    .orElse("--");
        }
        try {
            ProductBagMapping productBagMapping = productBagMappingRepo.findById(data.getProductId()).orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));
            ProductBagMappingDTO productBagMappingDTO = productService.mapFromProductBagMapping(
                    productBagMapping
            );
            String title = switch (productResponse) {
                case COMMIT -> "New Sauda Committed";
                case REQUEST -> "Sauda Approval Required";
                case REJECT -> "Sauda Rejected";
                case NEGOTIATE, DISPATCHED, SCHEDULED, PENDING, ACCEPT, EXPIRED -> "--";
            };
            String message = String.format("%s has %s a sauda with %s for %s of %s (and ... more)",
                    userAuthProvider.getUser().getFirstName() + " " + userAuthProvider.getUser().getLastName(),
                    switch (productResponse) {
                        case COMMIT -> "committed";
                        case REJECT -> "rejected";
                        case REQUEST -> "requested approval for";
                        case NEGOTIATE, ACCEPT, PENDING, SCHEDULED, DISPATCHED, EXPIRED -> "--";
                    },
                    partyName,
                    data.getQuantityPerQuintal(),
                    productHelper.buildSku(productBagMapping)
            );
            firebaseService.sendNotification(
                    title,
                    message,
                    "saudaSummaryList",
                    Roles.SALE_HEAD,
                    Map.of(
                            "arguments", objectMapper.writeValueAsString(
                                    Map.of(
                                            "title", data.getCreatedAt(),
                                            "data", data,
                                            "from", switch (productResponse) {
                                                case COMMIT -> "commitList";
                                                case REQUEST -> "inApprovalList";
                                                case REJECT -> "rejectedList";
                                                default -> "--";
                                            }
                                    )
                            )
                    )
            );
        } catch (Exception e) {
            log.error("Error sending confirm sauda notification: {}", e.getMessage());
        }
    }

    /**
     * getSalesPendingSauda - Retrieves pending sale Sauda information with pagination and search.
     *
     * @param millIds     List of mill IDs to filter the Sauda responses.
     * @param requestDate The date before which the Sauda responses were created.
     * @param location    Optional context hint. When {@code "DELIVERY_CHALLAN"}, open-sauda entries
     *                    will have their product list expanded to include <b>all</b> available
     *                    {@code ProductBagMapping} products with their unit rates ({@code saudaAmount}).
     *                    Products already in the sauda retain their negotiated rate; additional
     *                    products are appended with {@code saudaAmount = 0}.
     * @param page        Zero-based page number (default 0).
     * @param size        Page size (default 20).
     * @param search      Optional search keyword matched against party name, broker name, or sauda ID.
     * @return A {@link ContainWithPageInformation} containing the paged list of pending Sauda DTOs.
     * @throws JsonProcessingException If there is an error processing JSON data.
     * @implNote Pagination is applied at DB level; enrichment (unit conversion, open sauda, delivery tracking)
     * is applied in-memory on the fetched page.
     * Unit conversion: products stay in BAG by default (dispatch unit). Pass {@code location=QUINTAL}
     * to convert BAG→QUINTAL for quintal-first views. {@code location=DELIVERY_CHALLAN} also keeps BAG.
     * @author SUNIT MAL
     * @since 23-07-25
     */
    public ContainWithPageInformation getSalesPendingSauda(List<Long> millIds, LocalDateTime requestDate, String location,
                                                           int page, int size, String search) throws JsonProcessingException {
        return getSalesPendingSauda(millIds, requestDate, null, null, location, page, size, search, false);
    }

    public ContainWithPageInformation getSalesPendingSauda(List<Long> millIds, LocalDateTime requestDate,
                                                           LocalDateTime fromDate, LocalDateTime toDate,
                                                           String location, int page, int size, String search) throws JsonProcessingException {
        return getSalesPendingSauda(millIds, requestDate, fromDate, toDate, location, page, size, search, false);
    }

    public ContainWithPageInformation getSalesPendingSauda(List<Long> millIds, LocalDateTime requestDate,
                                                           LocalDateTime fromDate, LocalDateTime toDate,
                                                           String location, int page, int size, String search,
                                                           boolean includeHidden) throws JsonProcessingException {
        return getSalesPendingSauda(millIds, requestDate, fromDate, toDate, location, page, size, search, includeHidden, null);
    }

    public ContainWithPageInformation getSalesPendingSauda(List<Long> millIds, LocalDateTime requestDate,
                                                           LocalDateTime fromDate, LocalDateTime toDate,
                                                           String location, int page, int size, String search,
                                                           boolean includeHidden, String order) throws JsonProcessingException {
        // Normalise search: treat blank as null so SQL `:search IS NULL` branch fires
        final String searchParam = (search != null && !search.isBlank()) ? search.trim() : null;

        Sort.Direction createdAtOrder = ReportQueryHelper.parseCreatedAtOrder(order);
        Pageable pageable = PageRequest.of(page, size, ReportQueryHelper.productSaudaNativeSort(createdAtOrder));
        Page<ProductSaudaResponse> responsePage;
        LocalDateTime effectiveRequestDate = Objects.requireNonNullElse(requestDate, LocalDateTime.now());

        // If caller passes no millIds (e.g. millId= empty), default to current user's mills.
        // This prevents "unfiltered" cross-mill results.
        if (millIds == null || millIds.isEmpty()) {
            List<Long> userMills = userAuthProvider.getUserDetails() != null ? userAuthProvider.getUserDetails().getMills() : null;
            millIds = Objects.requireNonNullElse(userMills, List.of());
        }

        // If search is provided, ignore date filters (created_at) and search across pending sauda.
        if (searchParam != null) {
            if (!millIds.isEmpty()) {
                String millIdsJson = objectMapper.writeValueAsString(millIds);
                responsePage = productSaudaResponseRepo.findPendingSaudaWithMillAndSearchNoDate(
                        ProductResponse.SCHEDULED.name(),
                        millIdsJson,
                        searchParam,
                        includeHidden,
                        pageable
                );
            } else {
                responsePage = productSaudaResponseRepo.findPendingSaudaWithSearchNoDate(
                        ProductResponse.SCHEDULED.name(),
                        searchParam,
                        includeHidden,
                        pageable
                );
            }
        } else if (fromDate != null || toDate != null) {
            LocalDateTime effectiveFromDate = fromDate != null ? fromDate : effectiveRequestDate.toLocalDate().atStartOfDay();
            LocalDateTime effectiveToDate = toDate != null ? toDate : effectiveFromDate.toLocalDate().atTime(LocalTime.MAX);

            if (effectiveToDate.isBefore(effectiveFromDate)) {
                LocalDateTime temp = effectiveFromDate;
                effectiveFromDate = effectiveToDate;
                effectiveToDate = temp;
            }

            if (!millIds.isEmpty()) {
                String millIdsJson = objectMapper.writeValueAsString(millIds);
                responsePage = productSaudaResponseRepo.findPendingSaudaWithMillAndSearchBetween(
                        ProductResponse.SCHEDULED.name(),
                        effectiveFromDate,
                        effectiveToDate,
                        millIdsJson,
                        searchParam,
                        includeHidden,
                        pageable
                );
            } else {
                responsePage = productSaudaResponseRepo.findPendingSaudaWithSearchBetween(
                        ProductResponse.SCHEDULED.name(),
                        effectiveFromDate,
                        effectiveToDate,
                        searchParam,
                        includeHidden,
                        pageable
                );
            }
        } else {
            LocalDateTime cutoffDate = effectiveRequestDate;

            if (!millIds.isEmpty()) {
                String millIdsJson = objectMapper.writeValueAsString(millIds);
                responsePage = productSaudaResponseRepo.findPendingSaudaWithMillAndSearch(
                        ProductResponse.SCHEDULED.name(),
                        cutoffDate,
                        millIdsJson,
                        searchParam,
                        includeHidden,
                        pageable
                );
            } else {
                responsePage = productSaudaResponseRepo.findPendingSaudaWithSearch(
                        ProductResponse.SCHEDULED.name(),
                        cutoffDate,
                        searchParam,
                        includeHidden,
                        pageable
                );
            }
        }

        // Pre-fetch all available products once when location=DELIVERY_CHALLAN,
        // to avoid repeated DB calls inside the parallel stream.
        final boolean useBagUnit = location == null
                || "DELIVERY_CHALLAN".equalsIgnoreCase(location)
                || "DISPATCH".equalsIgnoreCase(location)
                || "DISPATCH_SUPERVISOR".equalsIgnoreCase(location);
        final boolean useQuintalUnit = "QUINTAL".equalsIgnoreCase(location)
                || "SAUDA_OUTSTANDING".equalsIgnoreCase(location);
        final boolean isDeliveryChallan = "DELIVERY_CHALLAN".equalsIgnoreCase(location);
        final List<ProductBagMappingDTO> allAvailableProducts = isDeliveryChallan
                ? productBagMappingRepo.findAllByDeletedFalse().stream()
                .map(productService::mapFromProductBagMapping)
                .toList()
                : List.of();

        // Process the current page entities
        List<ProductSaudaResponseDTO> dtos = responsePage.getContent()
                .stream()
                .map(entity -> {
                    ProductSaudaResponseDTO dto = mapFromProductSaudaResponseEntity(entity);
                    if (dto == null || dto.getPurchaseOrderInformation() == null) return null;

                    // Product unit conversion: default dispatch unit is BAG; quintal only when requested
                    List<ProductBagMappingDTO> products = dto.getPurchaseOrderInformation().getProduct();
                    for (ProductBagMappingDTO productDto : products) {
                        ProductDTO product = productDto.getProduct();
                        if (useBagUnit) {
                            if ("QUINTAL".equalsIgnoreCase(product.getType())) {
                                product.setSaudaAmount(salesSaudaHelper.getBagPriceFromQuintalPrice(product.getSaudaAmount(), productDto.getBagWeight(), productDto.getNoPerUnit()));
                                product.setType("BAG");
                            }
                        } else if (useQuintalUnit) {
                            if ("BAG".equalsIgnoreCase(product.getType())) {
                                product.setSaudaAmount(salesSaudaHelper.getQuintalPriceFromBagPrice(product.getSaudaAmount(), productDto.getBagWeight(), productDto.getNoPerUnit()));
                                product.setType("QUINTAL");
                            }
                        }
                    }

                    if (dto.getPurchaseOrderInformation() != null && dto.getPurchaseOrderInformation().getId() != null) {
                        openSalesSaudaRepo.findByPurchaseOrderInformationId(dto.getPurchaseOrderInformation().getId()).ifPresent(
                                openSalesSauda -> {
                                    dto.getPurchaseOrderInformation().setOpenSauda(true);
                                    dto.setOpenSauda(true);
                                    dto.getPurchaseOrderInformation().setTotalQuantity(openSalesSauda.getTotalQuantity());
                                    // For open-sauda, align quintal summary field with the open-sauda totalQuantity
                                    // (some clients treat openSauda.totalQuantity as the canonical "quintal" number).
                                    dto.getPurchaseOrderInformation().setTotalQuantityInQuintals(openSalesSauda.getTotalQuantity());
                                    dto.setTotalQuantity(openSalesSauda.getTotalQuantity());
                                    dto.setTotalQuantityInQuintals(openSalesSauda.getTotalQuantity());
                                }
                        );
                    }

                    // When location=DELIVERY_CHALLAN and the sauda is an open sauda, include
                    // ALL available products in the product list.
                    if (isDeliveryChallan && dto.isOpenSauda() && dto.getPurchaseOrderInformation() != null) {
                        List<ProductBagMappingDTO> existingProducts = dto.getPurchaseOrderInformation().getProduct();
                        Set<Long> existingProductIds = existingProducts.stream()
                                .map(ProductBagMappingDTO::getId)
                                .filter(Objects::nonNull)
                                .collect(Collectors.toSet());

                        List<ProductBagMappingDTO> mergedProducts = new ArrayList<>(existingProducts);
                        allAvailableProducts.stream()
                                .filter(p -> p.getId() != null && !existingProductIds.contains(p.getId()))
                                .forEach(p -> {
                                    ProductBagMappingDTO cloned = new ProductBagMappingDTO();
                                    BeanUtils.copyProperties(p, cloned);
                                    if (p.getProduct() != null) {
                                        ProductDTO productClone = new ProductDTO();
                                        BeanUtils.copyProperties(p.getProduct(), productClone);
                                        productClone.setSaudaAmount(BigDecimal.ZERO);
                                        cloned.setProduct(productClone);
                                    }
                                    mergedProducts.add(cloned);
                                });
                        dto.getPurchaseOrderInformation().setProduct(mergedProducts);
                    }

                    return subTrackDeliveredQuantity(dto);
                })
                .filter(Objects::nonNull)
                .toList();

        return new ContainWithPageInformation(
                dtos,
                new Pagination(responsePage.getNumber(), responsePage.getTotalElements(), responsePage.getTotalPages())
        );
    }

    /**
     * updateBillingInformation – Updates only the billing-related fields of a
     * {@link PurchaseOrderInformation} record.  All non-billing fields (party details,
     * products, delivery type, dates, etc.) are left completely unchanged.
     *
     * <p>Only the fields that are non-{@code null} in the request are applied; a {@code null}
     * value means "keep the existing value".  The exception is {@link UpdateBillingInformationRequest#getDiscountUnit()}
     * which is also skipped when it is blank.
     *
     * @param id      The {@code PurchaseOrderInformation} entity ID.
     * @param request DTO carrying the billing fields to be updated.
     * @return Updated {@link PurchaseOrderInformationDTO}.
     * @throws EntityNotFoundException If no active {@code PurchaseOrderInformation} with the given ID exists.
     * @author SUNIT MAL
     * @since 12-04-26
     */
    @Transactional
    public PurchaseOrderInformationDTO updateBillingInformation(Long id, UpdateBillingInformationRequest request)
            throws EntityNotFoundException, ExecutionNotAllowException {

        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess(
                        "ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        salesSaudaHelper.assertSaudaEditable(poi);

        // Apply only the non-null fields from the request (partial update)
        if (request.getBillingAmount() != null) {
            poi.setBillingAmount(request.getBillingAmount());
        }
        if (request.getFreightAmount() != null) {
            poi.setFreightAmount(request.getFreightAmount());
        }
        if (request.getAdditionalAmount() != null) {
            poi.setAdditionalAmount(request.getAdditionalAmount());
        }
        if (request.getDiscount() != null) {
            poi.setDiscount(request.getDiscount());
        }
        if (request.getDiscountUnit() != null && !request.getDiscountUnit().isBlank()) {
            poi.setDiscountUnit(request.getDiscountUnit());
        }
        if (request.getGST() != null) {
            poi.setGST(request.getGST());
        }
        if (request.getTotalAmount() != null) {
            poi.setTotalAmount(request.getTotalAmount());
        }

        poi = purchaseOrderInformationRepo.save(poi);
        log.info("Billing information updated for PurchaseOrderInformation id={}", id);

        return this.mapFromDirectDispatchEntity(poi);
    }

    @Transactional
    public PurchaseOrderInformationDTO updateSaudaProduct(Long purchaseOrderId, Long saudaItemId, UpdateSaudaProductRequest request)
            throws EntityNotFoundException, ExecutionNotAllowException {
        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(purchaseOrderId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess(
                        "ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        salesSaudaHelper.assertSaudaEditable(poi);

        DirectSaudaProduct item = directSaudaProductRepo.findByIdAndPurchaseOrderInformationIdAndDeletedFalse(saudaItemId, poi)
                .orElseThrow(() -> new EntityNotFoundException("Sauda product item not found."));

        // Allow switching the product (ProductBagMapping) on an existing line
        if (request.getProductId() != null) {
            item.setProductId(request.getProductId());
        }
        if (request.getOutsourceMainProductId() != null) {
            item.setOutsourceMainProductId(request.getOutsourceMainProductId());
        }

        // Re-resolve bag/weight ratios using the (possibly updated) product mapping
        ProductBagMapping pbm = productBagMappingRepo.findById(item.getProductId()).orElse(null);
        BigDecimal bw = (pbm != null && pbm.getBagWeight() != null) ? BigDecimal.valueOf(pbm.getBagWeight()) : BigDecimal.ONE;
        BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;

        if (request.getQuantityPerBag() != null) {
            item.setProductQuantityPerBag(request.getQuantityPerBag());
            item.setProductQuantityPerQuintal(salesSaudaHelper.getQuintalValueFromBag(request.getQuantityPerBag(), bw, npu));
            item.setType("BAG");
        } else if (request.getQuantityPerUnit() != null) {
            item.setProductQuantityPerQuintal(request.getQuantityPerUnit());
            item.setProductQuantityPerBag(salesSaudaHelper.getBagValueFromQuintal(request.getQuantityPerUnit(), bw, npu));
            item.setType("QUINTAL");
        }

        if (request.getUnitPricePerQuintal() != null) {
            item.setUnitPricePerQuintal(request.getUnitPricePerQuintal());
        }
        if (request.getFreightAmount() != null) {
            item.setFreightAmount(request.getFreightAmount());
        }
        if (request.getAdditionalAmount() != null) {
            item.setAdditionalAmount(request.getAdditionalAmount());
        }

        directSaudaProductRepo.save(item);
        return this.mapFromDirectDispatchEntity(poi);
    }

    @Transactional
    public PurchaseOrderInformationDTO removeSaudaProduct(Long purchaseOrderId, Long saudaItemId)
            throws EntityNotFoundException, ExecutionNotAllowException {
        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(purchaseOrderId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess(
                        "ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        salesSaudaHelper.assertSaudaEditable(poi);

        DirectSaudaProduct item = directSaudaProductRepo.findByIdAndPurchaseOrderInformationIdAndDeletedFalse(saudaItemId, poi)
                .orElseThrow(() -> new EntityNotFoundException("Sauda product item not found."));
        item.setDeleted(true);
        directSaudaProductRepo.save(item);
        return this.mapFromDirectDispatchEntity(poi);
    }

    /**
     * editDirectSauda – Full header-level edit of a Direct Sales Sauda.
     *
     * <p>Updates all party / logistical / billing fields on a
     * {@link PurchaseOrderInformation} record in a single call.  Only non-{@code null}
     * fields in the request are applied (partial-update semantics); a {@code null}
     * value means "keep the existing value".
     *
     * <p>Special rules:
     * <ul>
     *   <li>{@code brokerId} / {@code customerId} &le; 0 → field is set to {@code null}
     *       (clearing the association).</li>
     *   <li>{@code expectedDeliveryDate} / {@code saudaExpiry} are normalised to
     *       end-of-day ({@code 23:59:59}) before persistence.</li>
     *   <li>{@code discountUnit} – skipped when blank.</li>
     *   <li>{@code products} – optional list: {@code id} null + {@code productId} set creates a line;
     *       {@code id} set updates that line (partial fields).</li>
     * </ul>
     *
     * @param id      The {@code PurchaseOrderInformation} entity ID.
     * @param request DTO carrying the fields to be updated.
     * @return Updated {@link PurchaseOrderInformationDTO}.
     * @throws EntityNotFoundException If no active record exists for the given ID.
     * @author SUNIT MAL
     * @since 14-05-26
     */
    @Transactional
    public PurchaseOrderInformationDTO editDirectSauda(Long id, EditDirectSaudaRequest request)
            throws EntityNotFoundException, InvalidArgumentException, ExecutionNotAllowException {

        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess(
                        "ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        salesSaudaHelper.assertSaudaEditable(poi);
        applyDirectSaudaHeaderEdits(poi, request);
        if ((request.getProducts() != null && !request.getProducts().isEmpty())
                || (request.getRemovedProductSaudaIds() != null && !request.getRemovedProductSaudaIds().isEmpty())) {
            salesSaudaHelper.applyProductListEdits(
                    poi,
                    request.getProducts(),
                    request.getRemovedProductSaudaIds(),
                    userAuthProvider.getUserDetails().getMills());
        }

        poi = purchaseOrderInformationRepo.save(poi);
        salesSaudaHelper.syncProductSaudaResponseHeader(poi);
        log.info("Direct sauda header updated for PurchaseOrderInformation id={}", id);
        return this.mapFromDirectDispatchEntity(poi);
    }

    private void applyDirectSaudaHeaderEdits(PurchaseOrderInformation poi, EditDirectSaudaRequest request) {
        // ── Party fields ─────────────────────────────────────────────────────
        if (request.getBrokerId() != null) {
            poi.setBrokerId(request.getBrokerId() > 0 ? request.getBrokerId() : null);
        }
        if (request.getCustomerId() != null) {
            poi.setCustomerId(request.getCustomerId() > 0 ? request.getCustomerId() : null);
        }
        if (request.getContactName() != null) {
            poi.setContactName(request.getContactName());
        }
        if (request.getMobileNumber() != null) {
            poi.setMobileNumber(request.getMobileNumber());
        }
        if (request.getSupplierName() != null) {
            poi.setSupplierName(request.getSupplierName());
        }

        // ── Location / logistics ─────────────────────────────────────────────
        if (request.getStateId() != null) {
            poi.setStateId(request.getStateId());
        }
        if (request.getRegionId() != null) {
            poi.setRegionId(request.getRegionId());
        }
        if (request.getAddress() != null) {
            poi.setAddress(request.getAddress());
        }
        if (request.getDeliveryType() != null) {
            poi.setDeliveryType(request.getDeliveryType());
        }

        // ── PO identification ────────────────────────────────────────────────
        if (StringUtils.hasText(request.getPurchaseOrderNumber())) {
            poi.setPurchaseOrderNumber(request.getPurchaseOrderNumber());
        }
        if (request.getPurchaseOrderDate() != null) {
            poi.setPurchaseOrderDate(request.getPurchaseOrderDate());
        }

        // ── Dates (normalised to end-of-day) ─────────────────────────────────
        if (request.getScheduledDeliveryDate() != null) {
            salesSaudaHelper.applyScheduledDeliveryDates(
                    poi, request.getScheduledDeliveryDate(), request.getExpectedDeliveryDate());
        } else if (request.getExpectedDeliveryDate() != null) {
            salesSaudaHelper.applyScheduledDeliveryDates(poi, null, request.getExpectedDeliveryDate());
        }
        if (request.getSaudaExpiry() != null) {
            poi.setSaudaExpiry(request.getSaudaExpiry().toLocalDate().atTime(23, 59, 59));
        }

        // ── Billing fields (mirrors updateBillingInformation) ────────────────
        if (request.getBillingAmount() != null) {
            poi.setBillingAmount(request.getBillingAmount());
        }
        if (request.getFreightAmount() != null) {
            poi.setFreightAmount(request.getFreightAmount());
        }
        if (request.getAdditionalAmount() != null) {
            poi.setAdditionalAmount(request.getAdditionalAmount());
        }
        if (request.getDiscount() != null) {
            poi.setDiscount(request.getDiscount());
        }
        if (request.getDiscountUnit() != null && !request.getDiscountUnit().isBlank()) {
            poi.setDiscountUnit(request.getDiscountUnit());
        }
        if (request.getGST() != null) {
            poi.setGST(request.getGST());
        }
        if (request.getTotalAmount() != null) {
            poi.setTotalAmount(request.getTotalAmount());
        }
    }

    /**
     * addSaudaProduct – Appends a new product line to an existing Direct Sales Sauda.
     *
     * <p>The product pricing follows the same logic as {@code standardLoanSauda}: if
     * {@code productUnitPrice} is omitted in the request the current Ex-Mill price for
     * the mill is used as the default.  Freight / additional charges are set to zero
     * when the sauda's delivery type is {@code EX_MILL}.
     *
     * @param purchaseOrderId The {@code PurchaseOrderInformation} entity ID.
     * @param product         Product line details (id, qty, unit price, freight, additional).
     * @return Updated {@link PurchaseOrderInformationDTO} with the new line included.
     * @throws EntityNotFoundException  If the {@code PurchaseOrderInformation} is not found.
     * @throws InvalidArgumentException If the {@code product.id()} is {@code null}.
     * @author SUNIT MAL
     * @since 14-05-26
     */
    @Transactional
    public PurchaseOrderInformationDTO addSaudaProduct(Long purchaseOrderId, DirectProductRequest product)
            throws EntityNotFoundException, InvalidArgumentException, ExecutionNotAllowException {

        if (product.id() == null) {
            throw new InvalidArgumentException("Product ID is required.");
        }

        AuthUserDetails authUserDetails = userAuthProvider.getUserDetails();

        PurchaseOrderInformation poi = purchaseOrderInformationRepo.findByIdAndDeletedFalse(purchaseOrderId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess(
                        "ProductBhaavBookService.switchDeliveryTypeForDirectDispatch.DirectDispatchInformation.EntityNotFound.message", null)));

        salesSaudaHelper.assertSaudaEditable(poi);

        ProductBagMapping pbm = productBagMappingRepo.findById(product.id()).orElse(null);
        BigDecimal bw = (pbm != null && pbm.getBagWeight() != null) ? BigDecimal.valueOf(pbm.getBagWeight()) : BigDecimal.ONE;
        BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;

        BigDecimal valuePerQuintal;
        BigDecimal valuePerBag;
        String type;

        if (product.quantityPerBag() != null) {
            valuePerQuintal = salesSaudaHelper.getQuintalValueFromBag(product.quantityPerBag(), bw, npu);
            valuePerBag = product.quantityPerBag();
            type = "BAG";
        } else if (product.quantityPerUnit() != null) {
            valuePerQuintal = product.quantityPerUnit();
            valuePerBag = salesSaudaHelper.getBagValueFromQuintal(product.quantityPerUnit(), bw, npu);
            type = "QUINTAL";
        } else {
            valuePerQuintal = null;
            valuePerBag = null;
            type = null;
        }

        BigDecimal unitPrice = Objects.requireNonNullElseGet(product.productUnitPrice(), () -> {
            List<ExMillPrice> prices = exMillPriceRepo.findAllByProductBagMappingIdAndMillIdInAndDeletedFalse(
                    product.id(), authUserDetails.getMills());
            return prices.stream()
                    .map(ExMillPrice::getUnitPricePerQuintal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(prices.isEmpty() ? BigDecimal.ONE : BigDecimal.valueOf(prices.size()), 3, RoundingMode.DOWN);
        });

        DirectSaudaProduct newItem = DirectSaudaProduct.builder()
                .productId(product.id())
                .outsourceMainProductId(product.outsourceMainProductId())
                .productQuantityPerQuintal(valuePerQuintal)
                .productQuantityPerBag(valuePerBag)
                .unitPricePerQuintal(unitPrice)
                .type(type)
                .purchaseOrderInformationId(poi)
                .build();

        if (DeliveryType.EX_MILL.equals(poi.getDeliveryType())) {
            newItem.setFreightAmount(BigDecimal.ZERO);
            newItem.setAdditionalAmount(BigDecimal.ZERO);
        } else {
            newItem.setFreightAmount(product.freightAmount());
            newItem.setAdditionalAmount(product.additionalAmount());
        }

        directSaudaProductRepo.save(newItem);
        log.info("New product line {} added to PurchaseOrderInformation id={}", product.id(), purchaseOrderId);
        return this.mapFromDirectDispatchEntity(poi);
    }

    /**
     * cancelSalesSauda - Cancels a sale Sauda by updating its status to REJECT.
     *
     * @param productSaudaResponseId The ID of the ProductSaudaResponse to be cancelled.
     * @return ProductSaudaResponseDTO containing the updated Sauda response information.
     * @throws EntityNotFoundException If the ProductSaudaResponse with the given ID is not found.
     * @implNote This method retrieves a ProductSaudaResponse by its ID, updates its status to REJECT, and saves the changes.
     * @author SUNIT MAL
     * @since 23-07-25
     */
    @Transactional
    public ProductSaudaResponseDTO cancelSalesSauda(Long productSaudaResponseId) throws EntityNotFoundException {
        ProductSaudaResponse productSaudaResponse = productSaudaResponseRepo.findById(productSaudaResponseId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.ProductBhaav.EntityNotFound.message")));
        productSaudaResponse.setOfficerStatus(ProductResponse.REJECT);
        productSaudaResponseRepo.save(productSaudaResponse);
        return mapFromProductSaudaResponseEntity(productSaudaResponse);
    }

    /**
     * subTrackDeliveredQuantity – Deducts already-dispatched quantities from the pending-sauda
     * product list so callers (e.g. {@link #getSalesPendingSauda}) always show the outstanding
     * (un-dispatched) balance.
     *
     * <p>Two dispatch paths are merged:
     * <ol>
     *   <li><b>Legacy dispatch</b>: {@link DispatchDelivery} → {@link DeliveryLog} →
     *       {@link DispatchProductsRecord}.  Quantities are in <em>bags</em> and are keyed
     *       by {@code ProductBagMapping.id} (= {@code product.getId()}).  Deducted from
     *       {@code quantityPerBag}.</li>
     *   <li><b>Delivery Challan</b>: {@link com.upheadmanagment.millmitra.entity.challan.DeliveryChallan}
     *       → {@link ChallanItem}.  {@code quantityToDispatchInBags} is the primary dispatch unit
     *       and is keyed by {@code DirectSaudaProduct.id} (= {@code product.getProductSaudaId()}).
     *       Deducted from {@code quantityPerBag}; cancelled challans are excluded.</li>
     * </ol>
     *
     * @param productSaudaResponseDTO the DTO to enrich (mutated in-place)
     * @return the same DTO with updated quantities
     */
    private ProductSaudaResponseDTO subTrackDeliveredQuantity(ProductSaudaResponseDTO productSaudaResponseDTO) {

        // Capture "booked" quantity in quintals BEFORE we deduct any dispatched quantity from the product list.
        // If header-level totalQuantityInQuintals is missing/null, we use this snapshot so dispatched mapping
        // (booked - balance) remains correct even after deductions.
        BigDecimal bookedQtlBeforeDeductions = BigDecimal.ZERO;
        if (productSaudaResponseDTO.getPurchaseOrderInformation() != null
                && productSaudaResponseDTO.getPurchaseOrderInformation().getProduct() != null) {
            bookedQtlBeforeDeductions = productSaudaResponseDTO.getPurchaseOrderInformation().getProduct().stream()
                    .map(p -> p.getProduct() == null
                            ? BigDecimal.ZERO
                            : Objects.requireNonNullElse(p.getProduct().getQuantityPerUnit(), BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        // ── Path 1: Legacy DispatchDelivery → DeliveryLog → DispatchProductsRecord ──────────
        // Quantities in bags, keyed by ProductBagMapping.id
        Map<Long, BigDecimal> deliveredBagsByProductMappingId = new HashMap<>();
        Map<Long, BigDecimal> deliveredQuintalByProductMappingId = new HashMap<>();
        // Total dispatched quintals from the legacy path (uses persisted quantityInQuintal when present).
        BigDecimal legacyDispatchedQtlTotal = BigDecimal.ZERO;

        List<DispatchDelivery> dispatchDeliveries =
                dispatchDeliveryRepo.findAllByProductSaudaResponseIdAndDeletedFalse(productSaudaResponseDTO.getId());

        for (DispatchDelivery delivery : dispatchDeliveries) {
            List<DeliveryLog> deliveryLogs = deliveryLogRepo.findAllByDispatchDeliveryId(delivery.getId());
            List<Long> deliveryLogIds = deliveryLogs.stream().map(DeliveryLog::getId).toList();
            List<DispatchProductsRecord> productsRecords = dispatchProductsRecordRepo.findAllByDeliveryLogIdInAndDeletedFalse(deliveryLogIds);

            for (DispatchProductsRecord record : productsRecords) {
                deliveredBagsByProductMappingId.merge(
                        record.getProductId(),
                        record.getQuantity() != null ? record.getQuantity() : BigDecimal.ZERO,
                        BigDecimal::add
                );
                // Prefer persisted quintal value (already calculated at dispatch-time)
                if (record.getQuantityInQuintal() != null && record.getQuantityInQuintal().compareTo(BigDecimal.ZERO) > 0) {
                    deliveredQuintalByProductMappingId.merge(
                            record.getProductId(),
                            record.getQuantityInQuintal(),
                            BigDecimal::add
                    );
                    legacyDispatchedQtlTotal = legacyDispatchedQtlTotal.add(record.getQuantityInQuintal());
                } else if (record.getQuantity() != null && record.getQuantity().compareTo(BigDecimal.ZERO) > 0) {
                    // Fallback: convert bags→quintal using the product mapping if quintal is not persisted.
                    ProductBagMapping pbm = productBagMappingRepo.findById(record.getProductId()).orElse(null);
                    BigDecimal bw = (pbm != null && pbm.getBagWeight() != null) ? BigDecimal.valueOf(pbm.getBagWeight()) : BigDecimal.ONE;
                    BigDecimal npu = (pbm != null && pbm.getNoPerUnit() != null) ? pbm.getNoPerUnit() : BigDecimal.ONE;
                    legacyDispatchedQtlTotal = legacyDispatchedQtlTotal.add(
                            salesSaudaHelper.getWeightInQuintal(record.getQuantity(), bw, npu));
                }
            }
        }

        // ── Path 2: Delivery Challan → ChallanItem ────────────────────────────────────────────
        // quantityToDispatchInBags is the primary dispatch unit, keyed by DirectSaudaProduct.id (= productSaudaId).
        // Populated only when the feature flag "feature.delivery_challan.accessibility" is enabled.
        Map<Long, BigDecimal> dispatchedBagsBySaudaItemId = new HashMap<>();

        if (featureSource.isEnabled("feature.delivery_challan.accessibility")
                && productSaudaResponseDTO.getPurchaseOrderInformation() != null
                && productSaudaResponseDTO.getPurchaseOrderInformation().getId() != null) {
            Long poiId = productSaudaResponseDTO.getPurchaseOrderInformation().getId();
            List<ChallanItem> challanItems = challanItemRepo.findAllByChallanSaudaId(poiId);
            for (ChallanItem item : challanItems) {
                if (item.getSaudaItemId() == null) {
                    continue;
                }
                BigDecimal qtyInBags = item.getQuantityToDispatchInBags();
                if (qtyInBags == null && item.getQuantityToDispatch() != null) {
                    qtyInBags = resolveChallanItemBagsFromQuintal(item);
                }
                if (qtyInBags != null && qtyInBags.compareTo(BigDecimal.ZERO) > 0) {
                    dispatchedBagsBySaudaItemId.merge(item.getSaudaItemId(), qtyInBags, BigDecimal::add);
                }
            }
        }

        // ── Apply deductions to the DTO product list ─────────────────────────────────────────
        if (productSaudaResponseDTO.getPurchaseOrderInformation() != null
                && productSaudaResponseDTO.getPurchaseOrderInformation().getProduct() != null) {

            productSaudaResponseDTO.getPurchaseOrderInformation().getProduct().forEach(product -> {

                // Path 1 deduction: bags keyed by ProductBagMapping.id
                BigDecimal legacyDeliveredBags =
                        deliveredBagsByProductMappingId.getOrDefault(product.getId(), BigDecimal.ZERO);
                if (product.getProduct() != null
                        && product.getProduct().getQuantityPerBag() != null
                        && legacyDeliveredBags.compareTo(BigDecimal.ZERO) > 0) {
                    product.getProduct().setQuantityPerBag(
                            product.getProduct().getQuantityPerBag().subtract(legacyDeliveredBags).max(BigDecimal.ZERO)
                    );
                }
                // Also reduce quintal quantity using BAG→QUINTAL conversion so
                // dispatchedQuantityInQuintals reflects legacy dispatch records (stored in bags).
                if (product.getProduct() != null
                        && product.getProduct().getQuantityPerUnit() != null
                        && legacyDeliveredBags.compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal legacyDeliveredQuintal = deliveredQuintalByProductMappingId.get(product.getId());
                    if (legacyDeliveredQuintal == null) {
                        BigDecimal bw = (product.getBagWeight() != null && product.getBagWeight().compareTo(BigDecimal.ZERO) > 0)
                                ? product.getBagWeight()
                                : BigDecimal.ONE;
                        BigDecimal npu = product.getNoPerUnit() != null ? product.getNoPerUnit() : BigDecimal.ONE;
                        legacyDeliveredQuintal = salesSaudaHelper.getWeightInQuintal(legacyDeliveredBags, bw, npu);
                    }
                    product.getProduct().setQuantityPerUnit(
                            product.getProduct().getQuantityPerUnit()
                                    .subtract(legacyDeliveredQuintal)
                                    .max(BigDecimal.ZERO)
                    );
                }

                // Path 2 deduction: bags keyed by DirectSaudaProduct.id (productSaudaId)
                if (product.getProductSaudaId() != null) {
                    BigDecimal challanDispatchedBags =
                            dispatchedBagsBySaudaItemId.getOrDefault(product.getProductSaudaId(), BigDecimal.ZERO);

                    if (product.getProduct() != null && challanDispatchedBags.compareTo(BigDecimal.ZERO) > 0) {
                        if (product.getProduct().getQuantityPerBag() != null) {
                            product.getProduct().setQuantityPerBag(
                                    product.getProduct().getQuantityPerBag()
                                            .subtract(challanDispatchedBags)
                                            .max(BigDecimal.ZERO)
                            );
                        }
                        if (product.getProduct().getQuantity() != null) {
                            product.getProduct().setQuantity(
                                    product.getProduct().getQuantity()
                                            .subtract(challanDispatchedBags)
                                            .max(BigDecimal.ZERO)
                            );
                        }
                        if (product.getProduct().getQuantityPerUnit() != null
                                && product.getBagWeight() != null
                                && product.getBagWeight().compareTo(BigDecimal.ZERO) > 0) {
                            BigDecimal challanDispatchedQuintal = challanDispatchedBags
                                    .multiply(product.getBagWeight())
                                    .divide(BigDecimal.valueOf(100), 3, RoundingMode.HALF_UP);
                            product.getProduct().setQuantityPerUnit(
                                    product.getProduct().getQuantityPerUnit()
                                            .subtract(challanDispatchedQuintal)
                                            .max(BigDecimal.ZERO)
                            );
                        }
                    }
                }
            });
        }

        // ── Reduce totalQuantity on the DTO to reflect outstanding (un-dispatched) balance ───
        // DeliveryChallan.totalQuantity is stored in the same unit as OpenSalesSauda.totalQuantity,
        // so we can subtract directly without any unit conversion.
        // Only applies to open-sauda entries that carry a totalQuantity value.
        if (featureSource.isEnabled("feature.delivery_challan.accessibility")
                && productSaudaResponseDTO.isOpenSauda()
                && productSaudaResponseDTO.getTotalQuantity() != null
                && productSaudaResponseDTO.getPurchaseOrderInformation() != null
                && productSaudaResponseDTO.getPurchaseOrderInformation().getId() != null) {

            BigDecimal totalDispatched = deliveryChallanRepo.sumTotalQuantityBySaudaId(
                    productSaudaResponseDTO.getPurchaseOrderInformation().getId());

            if (totalDispatched.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal remaining = productSaudaResponseDTO.getTotalQuantity()
                        .subtract(totalDispatched)
                        .max(BigDecimal.ZERO);
                productSaudaResponseDTO.setTotalQuantity(remaining);
                productSaudaResponseDTO.getPurchaseOrderInformation().setTotalQuantity(remaining);
            }
        }

        // Build outstanding summary for sauda outstanding report clarity.
        BigDecimal currentBookedQtl = BigDecimal.ZERO;
        BigDecimal currentBalanceQtl = BigDecimal.ZERO;
        BigDecimal currentDispatchedQtl = BigDecimal.ZERO;
        if (productSaudaResponseDTO.getPurchaseOrderInformation() != null
                && productSaudaResponseDTO.getPurchaseOrderInformation().getProduct() != null) {
            currentBalanceQtl = productSaudaResponseDTO.getPurchaseOrderInformation().getProduct().stream()
                    .map(p -> p.getProduct() == null ? BigDecimal.ZERO : Objects.requireNonNullElse(p.getProduct().getQuantityPerUnit(), BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            currentBookedQtl = Objects.requireNonNullElse(
                    productSaudaResponseDTO.getPurchaseOrderInformation().getTotalQuantityInQuintals(),
                    bookedQtlBeforeDeductions
            );

            // Dispatched derived from the product list (booked - outstanding balance).
            BigDecimal productDerivedDispatchedQtl = currentBookedQtl.subtract(currentBalanceQtl).max(BigDecimal.ZERO);

            // Actual dispatched quintals from challan + legacy dispatch records.
            // For OPEN sauda the product list holds template products with zero quantity, so the
            // product-derived calculation collapses to "booked" (wrong). Prefer the real dispatched
            // quantity captured from challan items / DispatchProductsRecord.quantityInQuintal.
            BigDecimal challanQtl = Objects.requireNonNullElse(
                    productSaudaResponseDTO.getPurchaseOrderInformation().getChallanQuantityInQuintals(), BigDecimal.ZERO);
            BigDecimal actualDispatchedQtl = challanQtl.max(legacyDispatchedQtlTotal);

            if (productSaudaResponseDTO.isOpenSauda()) {
                currentDispatchedQtl = actualDispatchedQtl;
                currentBalanceQtl = currentBookedQtl.subtract(currentDispatchedQtl).max(BigDecimal.ZERO);
                // For open sauda, totalQuantity mirrors the outstanding (un-dispatched) balance in quintals.
                productSaudaResponseDTO.setTotalQuantity(currentBalanceQtl);
                productSaudaResponseDTO.getPurchaseOrderInformation().setTotalQuantity(currentBalanceQtl);
            } else {
                // Non-open sauda: per-product deductions already applied, but still honour the
                // actual dispatched total when it is larger (e.g. quantities not tracked per product).
                currentDispatchedQtl = productDerivedDispatchedQtl.max(actualDispatchedQtl);
                currentBalanceQtl = currentBookedQtl.subtract(currentDispatchedQtl).max(BigDecimal.ZERO);
            }

            productSaudaResponseDTO.getPurchaseOrderInformation().setDispatchedQuantityInQuintals(currentDispatchedQtl);
            productSaudaResponseDTO.getPurchaseOrderInformation().setBalanceQuantityInQuintals(currentBalanceQtl);
            productSaudaResponseDTO.setTotalQuantityInQuintals(currentBookedQtl);
            productSaudaResponseDTO.setDispatchedQuantityInQuintals(currentDispatchedQtl);
            productSaudaResponseDTO.setBalanceQuantityInQuintals(currentBalanceQtl);
        }

        return productSaudaResponseDTO;
    }

    // ── Sales Sauda Visibility ────────────────────────────────────────────────

    /**
     * toggleSalesSaudaVisibility - Hides or unhides a sales sauda across the entire application.
     * Cascades the hidden flag to linked purchase-order and dispatch records.
     *
     * @param productSaudaResponseId the database PK of the ProductSaudaResponse to toggle
     * @param hidden                 {@code true} to hide, {@code false} to restore visibility
     * @throws EntityNotFoundException if no sales sauda exists for the given id
     */
    @Transactional
    public Map<String, Object> toggleSalesSaudaVisibility(Long productSaudaResponseId, boolean hidden) throws EntityNotFoundException {
        productSaudaResponseRepo.findByIdIgnoreHidden(productSaudaResponseId)
                .orElseThrow(() -> new EntityNotFoundException(
                        massagesUtil.languageProcess("SaudaService.global.bhaavResponse.EntityNotFoundException.message", null)));
        productSaudaResponseRepo.setHidden(productSaudaResponseId, hidden);
        purchaseOrderInformationRepo.setHiddenByProductSaudaResponseId(productSaudaResponseId, hidden);
        dispatchDeliveryRepo.setHiddenByProductSaudaResponseId(productSaudaResponseId, hidden);
        return Map.of("id", productSaudaResponseId, "hidden", hidden);
    }

    /**
     * getHiddenSalesSaudas - Lists all currently hidden sales saudas. ADMIN only.
     */
    public List<ProductSaudaResponseDTO> getHiddenSalesSaudas() {
        return productSaudaResponseRepo.findAllHidden()
                .stream()
                .map(this::mapFromProductSaudaResponseEntity)
                .toList();
    }

    private BigDecimal resolveChallanItemBagsFromQuintal(ChallanItem item) {
        BigDecimal inQuintal = item.getQuantityToDispatch();
        if (inQuintal == null || item.getSaudaItemId() == null) {
            return null;
        }
        return directSaudaProductRepo.findById(item.getSaudaItemId())
                .flatMap(dsp -> productBagMappingRepo.findById(dsp.getProductId()))
                .map(mapping -> {
                    Double bagWeight = mapping.getBagWeight();
                    if (bagWeight == null || bagWeight <= 0) {
                        return inQuintal;
                    }
                    BigDecimal bw = BigDecimal.valueOf(bagWeight);
                    BigDecimal npu = mapping.getNoPerUnit() != null ? mapping.getNoPerUnit() : BigDecimal.ONE;
                    return salesSaudaHelper.getBagValueFromQuintal(inQuintal, bw, npu);
                })
                .orElse(inQuintal);
    }

}
