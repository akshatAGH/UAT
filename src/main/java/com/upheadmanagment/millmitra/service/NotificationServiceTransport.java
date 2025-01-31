///*
// * Copyright (c) Uphead Management 2024.  All rights reserved.
// * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
// * including photocopying, recording, or other electronic or mechanical methods.
// */
//
//package com.upheadmanagment.millmitra.service;
//
//import com.upheadmanagment.millmitra.dto.records.Supplier;
//import com.upheadmanagment.millmitra.dto.records.SuppliersId;
//import com.upheadmanagment.millmitra.entity.ProductBhaavBook;
//import com.upheadmanagment.millmitra.entity.ProductSaudaResponse;
//import com.upheadmanagment.millmitra.entity.PurchaseOrderInformation;
//import com.upheadmanagment.millmitra.entity.SalesSMSRecord;
//import com.upheadmanagment.millmitra.enums.NotificationRequestType;
//import com.upheadmanagment.millmitra.repository.*;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.scheduling.annotation.Async;
//import org.springframework.stereotype.Service;
//
//import java.util.ArrayList;
//import java.util.HashSet;
//import java.util.List;
//
//// TODO: Spring Events
//@Slf4j
//@Service
//public class NotificationServiceTransport {
//    @Autowired
//    private TransporterRepo transporterRepo;
//    @Autowired
//    private TransportRequestRepo transportRequestRepo;
//    @Autowired
//    private SalesSMSRecordRepo salesSMSRecordRepo;
//    @Autowired
//    private SegmentationRepo segmentationRepo;
//    @Autowired
//    private CustomerRepo customerRepo;
//
//    // Segment Process Done
//    @Async
//    public void sendNotification(ProductBhaavBook productBhaavBook, Supplier supplier, NotificationRequestType requestType) {
//        ArrayList<Long> brokerIds = new ArrayList<>(supplier.brokerIds());
//        ArrayList<Long> customerIds = new ArrayList<>(supplier.customerIds());
//        if (supplier.segmentIds() != null && !supplier.segmentIds().isEmpty()) {
//            convertSegmentToEntity(brokerIds, customerIds, supplier);
//        }
//        SalesSMSRecord salesSMSRecord = salesSMSRecordRepo.findByProductBhaavBookId(productBhaavBook.getId()).orElse(SalesSMSRecord.builder().productBhaavBookId(productBhaavBook.getId())
//                .brokerIds(new ArrayList<>())
//                .customerIds(new ArrayList<>()).build());
//        if (requestType == NotificationRequestType.BROADCAST) {
//            transporterRepo.findAllByBlockFalseAndPurchaseSupplierTrue().forEach(broker -> {
//
//                        salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), broker.getId()));
//                        log.info("Sending notification to broker: {}, Name : {} from sendNotification", broker.getId(), broker.getName());
//                    }
//            );
//            customerRepo.findAllByBlockFalseAndSalesSupplierTrue().forEach(customer -> {
//                salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), customer.getId()));
//                log.info("Sending notification to customer: {}, Name : {} from sendNotification", customer.getId(), customer.getName());
//            });
//        } else if (requestType == NotificationRequestType.INDIVIDUAL) {
//            transporterRepo.findAllById(brokerIds).forEach(broker -> {
//                salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), broker.getId()));
//                log.info("Sending Individual notification to broker: {}, Name : {}", broker.getId(), broker.getName());
//            });
//            customerRepo.findAllById(customerIds).forEach(customer -> {
//                salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), customer.getId()));
//                log.info("Sending notification to customer: {}, Name : {}", customer.getId(), customer.getName());
//            });
//        } else {
//            log.error("Invalid request type");
//        }
//        salesSMSRecordRepo.save(salesSMSRecord);
//    }
//
//    @Async
//    public void negotiationMassageSend(SuppliersId suppliersId, ProductSaudaResponse productSaudaResponse) {
//        SalesSMSRecord salesSMSRecord = salesSMSRecordRepo.findByProductBhaavBookId(productSaudaResponse.getProductBhaavBookId()).orElse(SalesSMSRecord.builder().productBhaavBookId(productSaudaResponse.getProductBhaavBookId())
//                .brokerIds(new ArrayList<>())
//                .customerIds(new ArrayList<>()).build());
//        log.info("Sending negotiation message Supplier");
//        if (suppliersId.brokerId() != null) {
//            transporterRepo.findById(suppliersId.brokerId()).ifPresent(broker -> {
//                salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), broker.getId()));
//                log.info("Sending negotiation massage to broker: {}, Name : {}, Negotiate Amount : {}", broker.getId(), broker.getName(), productSaudaResponse.getOfficerNegotiatedPrice());
//            });
//        }
//        if (suppliersId.customerId() != null) {
//            customerRepo.findById(suppliersId.customerId()).ifPresent(customer -> {
//                salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), customer.getId()));
//                log.info("Sending negotiation massage to customer: {}, Name : {}, Negotiate Amount : {}", customer.getId(), customer.getName(), productSaudaResponse.getOfficerNegotiatedPrice());
//            });
//        }
//        // After message send maintain log in productResponse // TODO: PENDING
//        salesSMSRecordRepo.save(salesSMSRecord);
//    }
//
//    @Async
//    public void sendApproveNotification(SuppliersId suppliersId, ProductSaudaResponse productSaudaResponse) {
//        SalesSMSRecord salesSMSRecord = salesSMSRecordRepo.findByProductBhaavBookId(productSaudaResponse.getProductBhaavBookId()).orElse(SalesSMSRecord.builder().productBhaavBookId(productSaudaResponse.getProductBhaavBookId())
//                .brokerIds(new ArrayList<>())
//                .customerIds(new ArrayList<>()).build());
//        log.info("Sending Approve message to Supplier");
//        if (suppliersId.brokerId() != null) {
//            transporterRepo.findById(suppliersId.brokerId()).ifPresent(broker -> {
//                salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), broker.getId()));
//                log.info("Sending Approve massage to broker: {}, Name : {}", broker.getId(), broker.getName());
//            });
//        }
//        if (suppliersId.customerId() != null) {
//            customerRepo.findById(suppliersId.customerId()).ifPresent(customer -> {
//                salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), customer.getId()));
//                log.info("Sending Approve massage to customer: {}, Name : {}", customer.getId(), customer.getName());
//            });
//        }
//        // After message send maintain log in productResponse // TODO: PENDING
//        salesSMSRecordRepo.save(salesSMSRecord);
//    }
//
//    @Async
//    public void sendRejectNotification(SuppliersId suppliersId, ProductSaudaResponse productSaudaResponse) {
//        SalesSMSRecord salesSMSRecord = salesSMSRecordRepo.findByProductBhaavBookId(productSaudaResponse.getProductBhaavBookId()).orElse(SalesSMSRecord.builder().productBhaavBookId(productSaudaResponse.getProductBhaavBookId())
//                .brokerIds(new ArrayList<>())
//                .customerIds(new ArrayList<>()).build());
//        log.info("Sending Reject message to broker");
//        if (suppliersId.brokerId() != null) {
//            transporterRepo.findById(suppliersId.brokerId()).ifPresent(broker -> {
//                salesSMSRecord.setBrokerIds(updateList(salesSMSRecord.getBrokerIds(), broker.getId()));
//                log.info("Sending Reject massage to broker: {}, Name : {}", broker.getId(), broker.getName());
//            });
//        }
//        if (suppliersId.customerId() != null) {
//            customerRepo.findById(suppliersId.customerId()).ifPresent(customer -> {
//                salesSMSRecord.setCustomerIds(updateList(salesSMSRecord.getCustomerIds(), customer.getId()));
//                log.info("Sending Reject massage to customer: {}, Name : {}", customer.getId(), customer.getName());
//            });
//        }
//        // After message send maintain log in productResponse // TODO: PENDING
//        salesSMSRecordRepo.save(salesSMSRecord);
//    }
//
//    @Async
//    public void sendNonActiveMassage(SuppliersId suppliersId) {
//        log.info("Sending non active message to Supplier");
//        if (suppliersId.brokerId() != null) {
//            transporterRepo.findById(suppliersId.brokerId()).ifPresent(broker -> {
//                log.info("Sending Non Active massage to broker: {}, Name : {}", broker.getId(), broker.getName());
//            });
//        }
//        if (suppliersId.customerId() != null) {
//            customerRepo.findById(suppliersId.customerId()).ifPresent(customer -> {
//                log.info("Sending Non Active massage to customer: {}, Name : {}", customer.getId(), customer.getName());
//            });
//        }
//    }
//
//    @Async
//    public void sendDirectDispatchNotification(SuppliersId suppliersId, PurchaseOrderInformation purchaseOrderInformation) {
//        if (suppliersId.brokerId() != null) {
//            transporterRepo.findById(suppliersId.brokerId()).ifPresent(broker -> {
//                log.info("Sending Direct Dispatch massage to broker: {}, Name : {}", broker.getId(), broker.getName());
//            });
//        }
//        if (suppliersId.customerId() != null) {
//            customerRepo.findById(suppliersId.customerId()).ifPresent(customer -> {
//                log.info("Sending Direct Dispatch massage to customer: {}, Name : {}", customer.getId(), customer.getName());
//            });
//        }
//    }
//
//    private void convertSegmentToEntity(ArrayList<Long> brokerIds, ArrayList<Long> customerIds, Supplier supplier) {
//        segmentationRepo.findAllById(supplier.segmentIds()).forEach(segmentation -> {
//            if (segmentation.isBrokerId()) {
//                updateList(brokerIds, segmentation.getIds());
//            } else if (segmentation.isCustomerId()) {
//                updateList(customerIds, segmentation.getIds());
//            }
//        });
//    }
//
//    private List<Long> updateList(List<Long> previousIds, Long newId) {
//        HashSet<Long> idSet = new HashSet<>(previousIds); // Ensure uniqueness
//        idSet.add(newId); // Add the new id
//        previousIds.clear();// Clear the list
//        previousIds.addAll(idSet); // Update the list
//        return previousIds;
//    }
//
//    private void updateList(List<Long> originalIds, List<Long> newIds) {
//        if (newIds != null && originalIds != null) {
//            HashSet<Long> idSet = new HashSet<>(originalIds);
//            idSet.addAll(newIds);
//            originalIds.clear();
//            originalIds.addAll(idSet);
//        }
//    }
//}
