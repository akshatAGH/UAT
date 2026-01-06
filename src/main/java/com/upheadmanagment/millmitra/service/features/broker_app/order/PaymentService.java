/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.order;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.order.PaymentRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.PaymentResponse;
import com.upheadmanagment.millmitra.entity.features.broker_app.order.Payment;
import com.upheadmanagment.millmitra.enums.features.PaymentStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.order.PaymentRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentService extends BrokerAppBaseService {

    private final PaymentRepo paymentRepo;

    public PaymentResponse createPayment(PaymentRequest request) throws AppException, InvalidArgumentException {
        Payment entity = modelMapper.map(request, Payment.class);
        entity.setDeleted(false);
        entity.setPaymentStatus(PaymentStatus.PENDING);
        Payment saved = paymentRepo.save(entity);
        return mapToDTO(saved);
    }

    public PaymentResponse updatePayment(PaymentRequest request) throws EntityNotFoundException {
        Payment entity = paymentRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        PartialUpdateUtil.updateIfNotNull(request.getOrderId(), entity::setOrderId);
        PartialUpdateUtil.updateIfNotNull(request.getInvoiceId(), entity::setInvoiceId);
        PartialUpdateUtil.updateIfNotNull(request.getPaymentDate(), entity::setPaymentDate);
        PartialUpdateUtil.updateIfNotNull(request.getPaymentAmount(), entity::setPaymentAmount);
        PartialUpdateUtil.updateIfNotNull(request.getInvoiceNumber(), entity::setInvoiceNumber);
        PartialUpdateUtil.updateIfNotNull(request.getPaymentType(), entity::setPaymentType);
        Payment updated = paymentRepo.save(entity);
        return mapToDTO(updated);
    }

    public PaymentResponse getPaymentById(Long paymentId) throws EntityNotFoundException {
        Payment entity = paymentRepo.findByIdAndDeletedFalse(paymentId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        return mapToDTO(entity);
    }

    public List<PaymentResponse> getAllPayments() {
        return paymentRepo.findByDeletedFalse()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public List<PaymentResponse> getPaymentsByOrderId(Long orderId) {
        return paymentRepo.findByOrderIdAndDeletedFalse(orderId)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public void deletePayment(Long paymentId) throws EntityNotFoundException {
        Payment entity = paymentRepo.findByIdAndDeletedFalse(paymentId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        entity.setDeleted(true);
        paymentRepo.save(entity);
    }
}