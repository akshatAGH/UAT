/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.order;

import com.upheadmanagment.millmitra.dto.features.broker_app.request.order.OrderRequest;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.OrderResponse;
import com.upheadmanagment.millmitra.entity.features.broker_app.order.Order;
import com.upheadmanagment.millmitra.enums.features.OrderStatus;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.features.broker_app.order.OrderRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import jakarta.mail.Part;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService extends BrokerAppBaseService {

    private final OrderRepo orderRepo;

    public OrderResponse createOrder(OrderRequest request) throws AppException, InvalidArgumentException {
        Order entity = modelMapper.map(request, Order.class);
        entity.setDeleted(false);
        entity.setOrderStatus(OrderStatus.PENDING);
        Order saved = orderRepo.save(entity);
        String orderNumber = "#ORD" + (1000 + saved.getId());
        saved.setOrderNumber(orderNumber);
        saved = orderRepo.save(saved);
        return mapToDTO(saved);
    }

    public OrderResponse updateOrder(OrderRequest request) throws EntityNotFoundException {
        Order entity = orderRepo.findByIdAndDeletedFalse(request.getId())
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        PartialUpdateUtil.updateIfNotNull(request.getOrderDate(), entity::setOrderDate);
        PartialUpdateUtil.updateIfNotNull(request.getOrderValue(), entity::setOrderValue);
        PartialUpdateUtil.updateIfNotNull(request.getOrderStatus(), entity::setOrderStatus);
        Order updated = orderRepo.save(entity);
        return mapToDTO(updated);
    }

    public OrderResponse getOrderById(Long orderId) throws EntityNotFoundException {
        Order entity = orderRepo.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        return mapToDTO(entity);
    }

    public List<OrderResponse> getAllOrders() {
        return orderRepo.findByDeletedFalse()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public void deleteOrder(Long orderId) throws EntityNotFoundException {
        Order entity = orderRepo.findByIdAndDeletedFalse(orderId)
                .orElseThrow(() -> new EntityNotFoundException(massagesUtil.languageProcess("global.entity.notFound.message", null)));
        entity.setDeleted(true);
        orderRepo.save(entity);
    }

}