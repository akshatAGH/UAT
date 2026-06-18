/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app;

import com.upheadmanagment.millmitra.dto.features.broker_app.response.attendance.AttendanceResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.document.DocumentResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseConfigurationResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.expense.ExpenseResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.DailyGoalProductResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.DailyGoalResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.MonthlyGoalProductBaseResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.goal_planning.MonthlyGoalResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.OrderResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.order.PaymentResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.plan.MarketPlanResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign.FeedbackResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.re_assign.VisitResponse;
import com.upheadmanagment.millmitra.dto.features.broker_app.response.route.RoutesResponse;
import com.upheadmanagment.millmitra.dto.request_response.BaseDTO;
import com.upheadmanagment.millmitra.dto.request_response.contactmanagement.RetailerDto;
import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.contactmanagement.Broker;
import com.upheadmanagment.millmitra.entity.contactmanagement.Customer;
import com.upheadmanagment.millmitra.entity.features.broker_app.attendance.Attendance;
import com.upheadmanagment.millmitra.entity.features.broker_app.document.Document;
import com.upheadmanagment.millmitra.entity.features.broker_app.expense.Expense;
import com.upheadmanagment.millmitra.entity.features.broker_app.expense.ExpenseConfiguration;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.DailyGoal;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.DailyGoalProducts;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoal;
import com.upheadmanagment.millmitra.entity.features.broker_app.goal_planning.MonthlyGoalProductBase;
import com.upheadmanagment.millmitra.entity.features.broker_app.order.Order;
import com.upheadmanagment.millmitra.entity.features.broker_app.order.Payment;
import com.upheadmanagment.millmitra.entity.features.broker_app.plan.MarketPlan;
import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Feedback;
import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Visit;
import com.upheadmanagment.millmitra.entity.features.broker_app.route.Routes;
import com.upheadmanagment.millmitra.repository.features.broker_app.goal_planning.RoutesRepo;
import com.upheadmanagment.millmitra.repository.setting.ProductBagMappingRepo;
import com.upheadmanagment.millmitra.service.BaseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * BaseServiceImpl
 *
 * @author SUNIT MAL
 * @since 09-12-25
 */
@Service
@Slf4j
public class BrokerAppBaseService extends BaseService {
    @Autowired
    protected ProductBagMappingRepo productBagMappingRepo;
    @Autowired
    private RoutesRepo routesRepo;

    protected MarketPlanResponse mapToDTO(MarketPlan entity) {
        if (entity == null) {
            return null;
        }

        MarketPlanResponse response = modelMapper.map(entity, MarketPlanResponse.class);
        // Map user details
        if (entity.getUserId() != null) {
            userRepo.findByIdAndDeletedFalse(entity.getUserId())
                    .ifPresent(user -> response.setUser(mapFromUserEntity(user)));
        }
        // Map route details
        if (entity.getRouteId() != null) {
            routesRepo.findByIdAndDeletedFalse(entity.getRouteId())
                    .ifPresent(route -> response.setRoute(mapToDTO(route)));
        }
        // Map distributor details
        if (entity.getAssociatedTrader() != null) {
            customerRepo.findByIdAndDeletedFalse(entity.getAssociatedTrader())
                    .ifPresent(trader -> response.setDistributor(mapFromCustomerEntityForSales(trader)));
        }
        return response;
    }

    protected MarketPlanResponse mapToDTO(MarketPlan entity, User user) {
        if (entity == null) {
            return null;
        }

        MarketPlanResponse response = modelMapper.map(entity, MarketPlanResponse.class);
        // Set user if provided
        if (user != null) {
            response.setUser(mapFromUserEntity(user));
        } else if (entity.getUserId() != null) {
            userRepo.findByIdAndDeletedFalse(entity.getUserId())
                    .ifPresent(u -> response.setUser(mapFromUserEntity(u)));
        }
        // Map route details
        if (entity.getRouteId() != null) {
            routesRepo.findByIdAndDeletedFalse(entity.getRouteId())
                    .ifPresent(route -> response.setRoute(mapToDTO(route)));
        }
        // Map distributor details
        if (entity.getAssociatedTrader() != null) {
            customerRepo.findByIdAndDeletedFalse(entity.getAssociatedTrader())
                    .ifPresent(trader -> response.setDistributor(mapFromCustomerEntityForSales(trader)));
        }
        return response;
    }

    protected ExpenseConfigurationResponse mapToDTO(ExpenseConfiguration entity, User user) {
        if (entity == null) {
            return null;
        }
        ExpenseConfigurationResponse response = modelMapper.map(entity, ExpenseConfigurationResponse.class);
        // Set user if provided
        if (user != null) {
            response.setUser(mapFromUserEntity(user));
        } else if (entity.getUserId() != null) {
            userRepo.findByIdAndDeletedFalse(entity.getUserId())
                    .ifPresent(u -> response.setUser(mapFromUserEntity(u)));
        }
        return response;
    }

    protected DocumentResponse mapToDTO(Document document) {
        if (document == null) {
            return null;
        }
        return modelMapper.map(document, DocumentResponse.class);
    }

    protected PaymentResponse mapToDTO(Payment payment) {
        if (payment == null) {
            return null;
        }
        return modelMapper.map(payment, PaymentResponse.class);
    }

    protected OrderResponse mapToDTO(Order order) {
        if (order == null) {
            return null;
        }
        OrderResponse response = modelMapper.map(order, OrderResponse.class);
        if (order.getRetailerId() != null) {
            brokerRepo.findByIdAndDeletedFalse(order.getRetailerId())
                    .ifPresent(retailer -> response.setRetailer(mapFromBroker(retailer)));
        }
        if (order.getDistributorId() != null) {
            customerRepo.findById(order.getDistributorId()).ifPresent(
                    distributor -> response.setDistributor(this.mapFromCustomerEntityForSales(distributor))
            );
        }

        return response;
    }

    protected ExpenseResponse mapToDTO(Expense expense, User user) {
        if (expense == null) {
            return null;
        }
        ExpenseResponse response = modelMapper.map(expense, ExpenseResponse.class);
        if (user != null) {
            response.setUser(super.mapFromUserEntity(user));
        }
        // Map route from Routes entity based on routeId
        if (expense.getRouteId() != null) {
            routesRepo.findByIdAndDeletedFalse(expense.getRouteId())
                    .ifPresent(route -> response.setRoute(mapToDTO(route)));
        }
        return response;
    }

    protected FeedbackResponse mapToDTO(Feedback feedback) {
        if (feedback == null) {
            return null;
        }
        FeedbackResponse response = modelMapper.map(feedback, FeedbackResponse.class);
        if (feedback.getVisit() != null) {
            response.setVisitId(feedback.getVisit().getId());
        }
        return response;
    }

    protected VisitResponse mapToDTO(Visit visit, User user, Customer customer) {
        if (visit == null) {
            return null;
        }
        VisitResponse response = modelMapper.map(visit, VisitResponse.class);

        // Set visitToDetails based on visitToType
        BaseDTO visitToDetails = null;
        if (visit.getVisitToType() != null && visit.getVisitTo() != null) {
            switch (visit.getVisitToType()) {
                case DISTRIBUTOR:
                case TRADER:
                    // For DISTRIBUTOR and TRADER, return CustomerDto
                    if (customer != null) {
                        visitToDetails = super.mapFromCustomerEntityForSales(customer);
                    } else {
                        visitToDetails = customerRepo.findByIdAndDeletedFalse(visit.getVisitTo())
                                .map(super::mapFromCustomerEntityForSales)
                                .orElse(null);
                    }
                    break;
                case RETAILER:
                case BROKER:
                    // For RETAILER, return RetailerDto
                    visitToDetails = brokerRepo.findByIdAndDeletedFalse(visit.getVisitTo())
                            .map(this::mapFromBroker)
                            .orElse(null);
                    break;
            }
        } else if (customer != null) {
            // Fallback: if visitToType is null, use customer if provided
            visitToDetails = super.mapFromCustomerEntityForSales(customer);
        }

        response.setVisitToDetails(visitToDetails);
        if (user != null) {
            response.setUser(Objects.requireNonNullElse(super.mapFromUserEntity(user), null));
        }
        return response;
    }

    private RetailerDto mapFromBroker(Broker broker) {
        if (broker == null) {
            return null;
        }
        return modelMapper.map(broker, RetailerDto.class);
    }


    protected AttendanceResponse mapToDTO(Attendance attendance, User user) {
        if (attendance == null) {
            return null;
        }
        AttendanceResponse mappedEntity = modelMapper.map(attendance, AttendanceResponse.class);
        mappedEntity.setUser(Objects.requireNonNullElse(super.mapFromUserEntity(user), null));
        return mappedEntity;
    }

    /**
     * mapFromEntityToDTO - Maps a Routes entity to a DTO.
     * <p>
     * Converts a Routes entity to a RoutesDTO.
     *
     * @param routes The Routes entity to map.
     * @return RoutesDTO containing the mapped details.
     */
    protected RoutesResponse mapToDTO(Routes routes) {
        if (routes == null) {
            return null;
        }
        return modelMapper.map(routes, RoutesResponse.class);
    }

    /**
     * mapToDTO - Maps a DailyGoal entity to a DTO.
     *
     * @param dailyGoal The DailyGoal entity to map.
     * @return DailyGoalResponse containing the mapped details.
     */
    protected DailyGoalResponse mapToDTO(DailyGoal dailyGoal) {
        if (dailyGoal == null) {
            return null;
        }
        DailyGoalResponse response = modelMapper.map(dailyGoal, DailyGoalResponse.class);

        // Map salesExecutive from User entity
        if (dailyGoal.getSalesExecutiveId() != null) {
            userRepo.findById(dailyGoal.getSalesExecutiveId())
                    .ifPresent(user -> response.setSalesExecutive(mapFromUserEntity(user)));
        }

        // Map route from Routes entity
        if (dailyGoal.getRouteId() != null) {
            routesRepo.findByIdAndDeletedFalse(dailyGoal.getRouteId())
                    .ifPresent(route -> response.setRoute(mapToDTO(route)));
        }

        // Map products
        if (dailyGoal.getProducts() != null) {
            List<DailyGoalProductResponse> productResponses = dailyGoal.getProducts().stream()
                    .filter(p -> !p.isDeleted())
                    .map(this::mapProductToDTO)
                    .toList();
            response.setProducts(productResponses);
        }

        return response;
    }

    /**
     * mapProductToDTO - Maps a DailyGoalProducts entity to a DTO.
     *
     * @param product The DailyGoalProducts entity to map.
     * @return DailyGoalProductResponse containing the mapped details.
     */
    protected DailyGoalProductResponse mapProductToDTO(DailyGoalProducts product) {
        if (product == null) {
            return null;
        }
        DailyGoalProductResponse response = modelMapper.map(product, DailyGoalProductResponse.class);
        // Set dailyGoalId
        if (product.getDailyGoal() != null) {
            response.setDailyGoalId(product.getDailyGoal().getId());
        }

        // Map productBagMapping from ProductBagMapping entity
        if (product.getProductBagMappingId() != null) {
            productBagMappingRepo.findByIdAndDeletedFalse(product.getProductBagMappingId())
                    .ifPresent(pbm -> response.setProductBagMapping(mapFromProductBagMapping(pbm)));
        }

        return response;
    }

    /**
     * mapToDTO - Maps a MonthlyGoal entity to a DTO.
     *
     * @param monthlyGoal The MonthlyGoal entity to map.
     * @return MonthlyGoalResponse containing the mapped details.
     */
    protected MonthlyGoalResponse mapToDTO(MonthlyGoal monthlyGoal) {
        if (monthlyGoal == null) {
            return null;
        }
        MonthlyGoalResponse response = MonthlyGoalResponse.builder()
                .salesExecutive(null)
                .party(null)
                .monthOfYear(monthlyGoal.getMonthOfYear())
                .year(monthlyGoal.getYear())
                .build();

        // Set base fields
        response.setId(monthlyGoal.getId());
        response.setCreatedAt(monthlyGoal.getCreatedAt());
        response.setUpdatedAt(monthlyGoal.getUpdatedAt());
        response.setCreatedBy(monthlyGoal.getCreatedBy());
        response.setUpdatedBy(monthlyGoal.getUpdatedBy());
        response.setAssociatedMillIds(monthlyGoal.getAssociatedMillIds());

        // Map salesExecutive from User entity
        if (monthlyGoal.getSalesExecutiveId() != null) {
            userRepo.findById(monthlyGoal.getSalesExecutiveId())
                    .ifPresent(user -> response.setSalesExecutive(mapFromUserEntity(user)));
        }

        // Map party (customer for sales) from Customer entity
        if (monthlyGoal.getPartyId() != null) {
            customerRepo.findByIdAndDeletedFalse(monthlyGoal.getPartyId())
                    .ifPresent(customer -> response.setParty(mapFromCustomerEntityForSales(customer)));
        }

        // Note: product-level targets are now stored in MonthlyGoalProductBase entity
        return response;
    }

    /**
     * mapToDTO - Maps a MonthlyGoalProductBase entity to a DTO.
     *
     * @param productBase The MonthlyGoalProductBase entity to map.
     * @return MonthlyGoalProductBaseResponse containing the mapped details.
     */
    protected MonthlyGoalProductBaseResponse mapToDTO(MonthlyGoalProductBase productBase) {
        if (productBase == null) {
            return null;
        }

        MonthlyGoalProductBaseResponse response = modelMapper.map(productBase, MonthlyGoalProductBaseResponse.class);

        // Ensure monthlyGoalId is set
        response.setMonthlyGoalId(productBase.getMonthlyGoalId());

        // Map productBagMapping from ProductBagMapping entity
        if (productBase.getProductBagMappingId() != null) {
            productBagMappingRepo.findByIdAndDeletedFalse(productBase.getProductBagMappingId())
                    .ifPresent(pbm -> response.setProductBagMapping(mapFromProductBagMapping(pbm)));
        }

        // Map unit
        response.setUnit(productBase.getUnit());

        // previousMonthTargetAmount is set by the caller when needed
        return response;
    }
}
