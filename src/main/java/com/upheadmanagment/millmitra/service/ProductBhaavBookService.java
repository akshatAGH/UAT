/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.configration.UserAuthProvider;
import com.upheadmanagment.millmitra.dto.ProductBhaavBookDTO;
import com.upheadmanagment.millmitra.dto.ProductSaudaResponseDTO;
import com.upheadmanagment.millmitra.entity.*;
import com.upheadmanagment.millmitra.enums.DeliveryType;
import com.upheadmanagment.millmitra.enums.NotificationRequestType;
import com.upheadmanagment.millmitra.enums.ProductResponse;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.*;
import com.upheadmanagment.millmitra.utils.ListUtils;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ProductBhaavBookService {
    @Autowired
    private ProductBhaavBookRepo productBhaavBookRepo;
    @Autowired
    private ProductSaudaResponseRepo productSaudaResponseRepo;
    @Autowired
    private ProductsRepo productsRepo;
    @Autowired
    private FreightRepo freightRepo;
    @Autowired
    private UserMillRepo userMillRepo;
    @Autowired
    private UserAuthProvider userAuthProvider;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MillService millService;
    @Autowired
    private ProductService productService;
    @Autowired
    private MillRepo millRepo;
    @Autowired
    private NotificationServiceSales notificationServiceSales;
    @Autowired
    private BrokerRepo brokerRepo;
    @Autowired
    private CustomerRepo customerRepo;
    @Autowired
    private SalesBrokerCustomerAndSegmentationService salesBrokerCustomerAndSegmentationService;
    @Autowired
    private StateRepo stateRepo;
    @Autowired
    private StateService stateService;
    @Autowired
    private UserService userService;
    @Autowired
    private UserRepo userRepo;

    @Transactional
    public ProductBhaavBookDTO createProductBhaavBook(ProductBhaavBookDTO productBhaavBookDTO) throws InvalidArgumentException, AppException {
        LocalDate today = LocalDate.now();
        List<List<Long>> existingProductIds = productBhaavBookRepo.findAllProductIdsByCreatedAtBetween(today.atStartOfDay(), today.atTime(23, 59, 59));
        log.error("{}",ListUtils.collectUniqueValues(existingProductIds));
        productBhaavBookDTO.setProductIds(ListUtils.removeAllRequestIds(productBhaavBookDTO.getProductIds(), ListUtils.collectUniqueValues(existingProductIds)));
        log.error("Product Ids: {}", productBhaavBookDTO.getProductIds());
        if (productBhaavBookDTO.getProductIds().isEmpty()) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("ProductService.TodayProduct.Present.message", null));
        }
        Map<Long, BigDecimal> unitPricePerQuintal = productsRepo.findAll().stream()
                .collect(Collectors.toMap(
                        Products::getId,
                        Products::getUnitPricePerQuintal
                ));

        Map<Long, BigDecimal> unitPricePerBag = productsRepo.findAll().stream()
                .collect(Collectors.toMap(
                        Products::getId,
                        Products::getUnitPricePerBag
                ));

        Map<Long, BigDecimal> todayFreightBook = freightRepo.findAll().stream()
                .collect(Collectors.toMap(
                        Freight::getStateId,
                        Freight::getAmount
                ));

        ProductBhaavBook productBhaavBook = ProductBhaavBook.builder()
                .productIds(productBhaavBookDTO.getProductIds())
                .millIds(userMillRepo.findAllByUserId(userAuthProvider.getUser().getId()).stream().map(UserMill::getMillId).toList())
                .freightPriceList(todayFreightBook)
                .productPriceListListPerBag(unitPricePerBag)
                .productPriceListPerQuintal(unitPricePerQuintal)
                .active(true)
                .build();

        productBhaavBook = productBhaavBookRepo.save(productBhaavBook);
        notificationServiceSales.sendNotification(productBhaavBook, productBhaavBookDTO.getSupplier(), NotificationRequestType.INDIVIDUAL);
        return this.mapFromProductBookEntity(productBhaavBook);
    }

    public List<ProductBhaavBookDTO> getAllProductBhaavBook() {
        LocalDate today = LocalDate.now();
        return productBhaavBookRepo.findAllByCreatedAtBetween(
                today.atStartOfDay(),
                today.atTime(23, 59, 59)
        ).stream().map(this::mapFromProductBookEntity).toList();
    }

    @Transactional
    public ProductBhaavBookDTO requestFromSupplier(ProductSaudaResponseDTO productSaudaResponseDTO) throws EntityNotFoundException, InvalidArgumentException {
        LocalDate today = LocalDate.now();
        ProductBhaavBook productBhaavBook = productBhaavBookRepo.findByProductIdAndCreatedAtBetween(productSaudaResponseDTO.getProductId(), today.atStartOfDay(), today.atTime(23, 59, 59))
                .orElseThrow(() -> new EntityNotFoundException("Not Process"));
        ProductSaudaResponse productSaudaResponse;
        if (brokerRepo.existsByWhatsappNumberAndPurchaseSupplierTrue(productSaudaResponseDTO.getWhatsappNumber())) {
            Broker broker = brokerRepo.findByWhatsappNumberAndSalesSupplierTrue(productSaudaResponseDTO.getWhatsappNumber()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("BrokerService.global.EntityNotFoundException.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });

            productSaudaResponse = productSaudaResponseRepo.findByProductBhaavBookIdAndBrokerIdAndProductId(productBhaavBook.getId(), broker.getId(), productSaudaResponseDTO.getProductId())
                    .orElse(ProductSaudaResponse.builder()
                            .productId(productSaudaResponseDTO.getProductId())
                            .productBhaavBookId(productBhaavBook.getId())
                            .brokerId(broker.getId())
                            .negotiationProcess(false)
                            .build());
        } else if (customerRepo.existsByWhatsappNumberAndSalesSupplierTrue(productSaudaResponseDTO.getWhatsappNumber())) {
            Customer customer = customerRepo.findByWhatsappNumberAndSalesSupplierTrue(productSaudaResponseDTO.getWhatsappNumber()).orElseThrow(() -> {
                try {
                    return new EntityNotFoundException(massagesUtil.languageProcess("PartyService.global.EntityNotFoundException.message", null));
                } catch (InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
            });
            productSaudaResponse = productSaudaResponseRepo.findByProductBhaavBookIdAndCustomerIdAndProductId(productBhaavBook.getId(), customer.getId(), productSaudaResponseDTO.getProductId())
                    .orElse(ProductSaudaResponse.builder()
                            .productId(productSaudaResponseDTO.getProductId())
                            .productBhaavBookId(productBhaavBook.getId())
                            .brokerId(customer.getId())
                            .negotiationProcess(false)
                            .build());
        } else {
            throw new EntityNotFoundException(massagesUtil.languageProcess("global.entity.not.found.message", null));
        }
        productSaudaResponse.setSupplierRequestPrice(productSaudaResponseDTO.getSupplierRequestPrice());
        PartialUpdateUtil.updateIfNotNull(productSaudaResponseDTO.getExpectedDeliveryDate(), productSaudaResponse::setExpectedDeliveryDate);
        PartialUpdateUtil.updateIfNotNull(productSaudaResponseDTO.getProductId(), productSaudaResponse::setProductId);
        PartialUpdateUtil.updateIfNotNull(productSaudaResponseDTO.getQuantity(), productSaudaResponse::setQuantity);
        PartialUpdateUtil.updateIfNotNull(productSaudaResponseDTO.getDeliveryType(), productSaudaResponse::setDeliveryType);
        PartialUpdateUtil.updateIfNotNull(productSaudaResponseDTO.getStateId(), productSaudaResponse::setStateId);
        productSaudaResponse.setLatestResponsePrice(productSaudaResponseDTO.getSupplierRequestPrice());

        BigDecimal totalPriceForExMill = productBhaavBook.getFreightPriceList().get(productSaudaResponse.getStateId())
                .add(productBhaavBook.getProductPriceListPerQuintal().get(productSaudaResponse.getProductId()));
        if (!productSaudaResponseDTO.getSupplierStatus().equals(ProductResponse.REJECT)) {
            if (productSaudaResponse.getDeliveryType().equals(DeliveryType.EX_MILL)) {
                // totalPriceForExMill >= productSaudaResponseDTO.getSupplierRequestPrice()
                if (totalPriceForExMill.compareTo(productSaudaResponseDTO.getSupplierRequestPrice()) >= 0) {
                    productSaudaResponse.setSupplierStatus(ProductResponse.ACCEPT);
                } else {
                    productSaudaResponse.setSupplierStatus(ProductResponse.REQUEST);
                }
            } else {
                // productBhaavBook.getProductPriceListPerQuintal().get(productSaudaResponse.getStateId()) >= productSaudaResponseDTO.getSupplierRequestPrice()
                if (productBhaavBook.getProductPriceListPerQuintal().get(productSaudaResponse.getStateId()).compareTo(productSaudaResponseDTO.getSupplierRequestPrice()) >= 0) {
                    productSaudaResponse.setSupplierStatus(ProductResponse.ACCEPT);
                } else {
                    productSaudaResponse.setSupplierStatus(ProductResponse.REQUEST);
                }
            }
        } else {
            productSaudaResponse.setSupplierStatus(productSaudaResponseDTO.getSupplierStatus());
        }


        productSaudaResponseRepo.save(productSaudaResponse);
        return this.mapFromProductBookEntity(productBhaavBook);
    }

//    public List<ProductSaudaResponseDTO> getAllRequest(LocalDateTime dateTime){
//        LocalDate today = dateTime.toLocalDate();
//        List<Long>
//    }

    //    Mapper methods
    public ProductBhaavBookDTO mapFromProductBookEntity(ProductBhaavBook productBhaavBook) {
        ProductBhaavBookDTO productBhaavBookDTO = modelMapper.map(productBhaavBook, ProductBhaavBookDTO.class);
        productBhaavBookDTO.setProducts(productsRepo.findAllById(productBhaavBook.getProductIds()).stream().map(productService::mapFromProductEntity).toList());
        productBhaavBookDTO.setMill(millRepo.findAllById(productBhaavBook.getMillIds()).stream().map(millService::mapFromEntity).toList());
        return productBhaavBookDTO;
    }

    public ProductSaudaResponseDTO mapFromProductSaudaResponseEntity(ProductSaudaResponse productSaudaResponse) {
        ProductSaudaResponseDTO response = modelMapper.map(productSaudaResponse, ProductSaudaResponseDTO.class);
        if (productSaudaResponse.getBrokerId() != null) {
            response.setBroker(brokerRepo.findById(productSaudaResponse.getBrokerId()).map(salesBrokerCustomerAndSegmentationService::mapFromBrokerEntity).orElse(null));
        }
        if (productSaudaResponse.getCustomerId() != null) {
            response.setCustomer(customerRepo.findById(productSaudaResponse.getCustomerId()).map(salesBrokerCustomerAndSegmentationService::mapFromCustomerEntity).orElse(null));
        }
        if (productSaudaResponse.getStateId() != null) {
            response.setState(stateRepo.findById(productSaudaResponse.getStateId()).map(stateService::mapFromEntity).orElse(null));
        }
        if (productSaudaResponse.getResponseByUserId() != null) {
            response.setResponseBy(userRepo.findById(productSaudaResponse.getResponseByUserId()).map(userService::mapFromEntity).orElse(null));
        }
        if (productSaudaResponse.getProductBhaavBookId() != null) {
            response.setProductBhaavBook(productBhaavBookRepo.findById(productSaudaResponse.getProductBhaavBookId()).map(this::mapFromProductBookEntity).orElse(null));
        }
        if (productSaudaResponse.getProductId() != null) {
            response.setProduct(productsRepo.findById(productSaudaResponse.getProductId()).map(productService::mapFromProductEntity).orElse(null));
        }
        response.setLatestResponsePrice(productSaudaResponse.getLatestResponsePrice());
        return response;
    }

    //    Helper Methods
    private BigDecimal collectPriceFromMap(Map<Long, BigDecimal> map, Long id) {
        return map.get(id);
    }
}
