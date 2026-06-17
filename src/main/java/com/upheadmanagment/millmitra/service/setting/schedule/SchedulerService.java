/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.setting.schedule;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.upheadmanagment.millmitra.annotation.DynamicScheduler;
import com.upheadmanagment.millmitra.dto.request_response.notification.Attachment;
import com.upheadmanagment.millmitra.dto.request_response.setting.SchedulerDTO;
import com.upheadmanagment.millmitra.entity.settings.Scheduler;
import com.upheadmanagment.millmitra.enums.SchedulerPropertyEnum;
import com.upheadmanagment.millmitra.enums.auth.Roles;
import com.upheadmanagment.millmitra.exception.AppException;
import com.upheadmanagment.millmitra.exception.InvalidArgumentException;
import com.upheadmanagment.millmitra.repository.helper.UserDetailsWithRoles;
import com.upheadmanagment.millmitra.repository.helper.UserForSchedule;
import com.upheadmanagment.millmitra.repository.setting.SchedulerRepository;
import com.upheadmanagment.millmitra.service.BaseService;
import com.upheadmanagment.millmitra.service.notification.FirebaseService;
import com.upheadmanagment.millmitra.service.notification.MailSender;
import com.upheadmanagment.millmitra.service.other.CSVReportsService;
import com.upheadmanagment.millmitra.service.production.ProductionService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import com.upheadmanagment.millmitra.utils.PartialUpdateUtil;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class SchedulerService extends BaseService {
    @Autowired
    public SchedulerRepository schedulerRepository;
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private MassagesUtil massagesUtil;
    @Autowired
    private FirebaseService firebaseService;
    @Autowired
    private ProductionService productionService;
    @Autowired
    private CSVReportsService csvReportGenerator;
    @Autowired
    private MailSender mailSender;

    /**
     * createScheduler - Creates a new scheduler.
     * Maps the provided DTO to an entity, checks for existing scheduler, and saves the new scheduler.
     *
     * @param schedulerDTO The SchedulerDTO containing scheduler details to be created.
     * @return SchedulerDTO containing the created scheduler details.
     * @throws InvalidArgumentException If a scheduler already exists for the given user ID.
     */
    public SchedulerDTO createScheduler(SchedulerDTO schedulerDTO) throws InvalidArgumentException {
        if (schedulerRepository.existsByUserIDAndDeletedFalse(schedulerDTO.getUserID())) {
            throw new InvalidArgumentException(massagesUtil.languageProcess("global.scheduler.mail.already.exists", null));
        }
        Scheduler scheduler = modelMapper.map(schedulerDTO, Scheduler.class);
        scheduler.setUserID(schedulerDTO.getUserID());
        scheduler = schedulerRepository.save(scheduler);
        return mapFromEntityToDTO(scheduler);
    }

    /**
     * updateScheduler - Updates an existing scheduler.
     * Finds the scheduler by user ID, updates its fields, and saves the updated scheduler.
     *
     * @param schedulerDTO The SchedulerDTO containing updated scheduler details.
     * @return SchedulerDTO containing the updated scheduler details.
     */
    public SchedulerDTO updateScheduler(SchedulerDTO schedulerDTO) {
        Scheduler newScheduler = schedulerRepository.findByUserIDAndDeletedFalse(schedulerDTO.getUserID()).orElse(Scheduler.builder().userID(schedulerDTO.getUserID()).build());
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getInwardReport(), newScheduler::setInwardReport);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getDailyProductionReport(), newScheduler::setDailyProductionReport);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getInwardTracking(), newScheduler::setInwardTracking);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getPurchasePendingSauda(), newScheduler::setPurchasePendingSauda);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getSalesPendingSauda(), newScheduler::setSalesPendingSauda);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getInwardSummary(), newScheduler::setInwardSummary);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getSaudaOutstandingReport(), newScheduler::setSaudaOutstandingReport);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getTransportReport(), newScheduler::setTransportReport);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getDispatchReport(), newScheduler::setDispatchReport);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getShootingReport(), newScheduler::setShootingReport);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getStockSummary(), newScheduler::setStockSummary);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getRequisitionReport(), newScheduler::setRequisitionReport);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getWheatStockReport(), newScheduler::setWheatStockReport);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getInboundDetailsReport(), newScheduler::setInboundDetailsReport);
        PartialUpdateUtil.updateBooleanIfNotNull(schedulerDTO.getMonthlyConsumtionReport(), newScheduler::setMonthlyConsumtionReport);
        newScheduler = schedulerRepository.save(newScheduler);
        return mapFromEntityToDTO(newScheduler);
    }

    /**
     * getScheduler - Retrieves a scheduler by ID.
     * Fetches the scheduler by its ID if not marked as deleted.
     *
     * @param id The ID of the scheduler to retrieve.
     * @return SchedulerDTO containing the retrieved scheduler details.
     */
    public SchedulerDTO getScheduler(Long id) {
        Scheduler scheduler = schedulerRepository.findByIdAndDeletedFalse(id).orElse(null);
        return mapFromEntityToDTO(scheduler);
    }

    /**
     * getSchedulerByUserId - Retrieves a scheduler by user ID.
     * Fetches the scheduler by its user ID if not marked as deleted.
     *
     * @param userId The user ID of the scheduler to retrieve.
     * @return SchedulerDTO containing the retrieved scheduler details.
     */
    public SchedulerDTO getSchedulerByUserId(Long userId) {
        Scheduler scheduler = schedulerRepository.findByUserIDAndDeletedFalse(userId).orElse(null);
        return mapFromEntityToDTO(scheduler);
    }

    /**
     * deleteScheduler - Deletes a scheduler by ID.
     * Marks the scheduler as deleted if it exists and saves the changes.
     *
     * @param id The ID of the scheduler to delete.
     * @return SchedulerDTO containing the deleted scheduler details.
     */
    public SchedulerDTO deleteScheduler(Long id) {
        Scheduler scheduler = schedulerRepository.findByIdAndDeletedFalse(id).orElse(null);
        if (scheduler != null) {
            scheduler.setDeleted(true);
            schedulerRepository.save(scheduler);
        }
        return mapFromEntityToDTO(scheduler);
    }

    /**
     * getScheduler - Retrieves all schedulers.
     * Fetches all schedulers that are not marked as deleted and maps them to DTOs.
     *
     * @return List of SchedulerDTO containing all active schedulers.
     */
    public List<SchedulerDTO> getScheduler() {
        List<Scheduler> schedulerList = schedulerRepository.findAllByDeletedFalse();

        Map<Long, Scheduler> schedulerMap = schedulerList.stream()
                .collect(Collectors.toMap(Scheduler::getUserID, scheduler -> scheduler));

        return userRepo.findAllUsers().stream().map(user -> {
            SchedulerDTO response = new SchedulerDTO();
            response.setUserID(user.id());
            response.setEmail(user.email());
            response.setFullName(user.fullName());
            response.setUserName(user.username());
            response.setRoles(user.roles());

            Scheduler schedule = schedulerMap.get(user.id());
            if (schedule != null) {
                response.setInwardReport(schedule.isInwardReport());
                response.setDailyProductionReport(schedule.isDailyProductionReport());
                response.setInwardTracking(schedule.isInwardTracking());
                response.setInwardSummary(schedule.isInwardSummary());
                response.setPurchasePendingSauda(schedule.isPurchasePendingSauda());
                response.setSalesPendingSauda(schedule.isSalesPendingSauda());
                response.setSaudaOutstandingReport(schedule.isSaudaOutstandingReport());
                response.setTransportReport(schedule.isTransportReport());
                response.setDispatchReport(schedule.isDispatchReport());
                response.setShootingReport(schedule.isShootingReport());
                response.setStockSummary(schedule.isStockSummary());
                response.setRequisitionReport(schedule.isRequisitionReport());
                response.setWheatStockReport(schedule.isWheatStockReport());
                response.setInboundDetailsReport(schedule.isInboundDetailsReport());
                response.setMonthlyConsumtionReport(schedule.isMonthlyConsumtionReport());
            } else {
                response.setInwardReport(false);
                response.setDailyProductionReport(false);
                response.setInwardTracking(false);
                response.setPurchasePendingSauda(false);
                response.setSalesPendingSauda(false);
                response.setInwardSummary(false);
                response.setSaudaOutstandingReport(false);
                response.setTransportReport(false);
                response.setDispatchReport(false);
                response.setShootingReport(false);
                response.setStockSummary(false);
                response.setRequisitionReport(false);
                response.setWheatStockReport(false);
                response.setInboundDetailsReport(false);
                response.setMonthlyConsumtionReport(false);
            }

            return response;
        }).toList();
    }

    /**
     * mapFromEntityToDTO - Maps a Scheduler entity to a DTO.
     * Converts a Scheduler entity to a SchedulerDTO.
     *
     * @param scheduler The Scheduler entity to map.
     * @return SchedulerDTO containing the mapped details.
     */
    public SchedulerDTO mapFromEntityToDTO(Scheduler scheduler) {
        return modelMapper.map(scheduler, SchedulerDTO.class);
    }

    /**
     * sendInwardReportEmail - Sends the inward report email.
     * Generates an Excel report for inward details and sends it to users with the inward report property enabled.
     *
     */
    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    public void sendInwardReportEmail() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByInwardReportTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.warn("No user found for the scheduler property.");
                return;
            }

            LocalDateTime startDate = LocalDate.now().atTime(0, 0, 0);
            LocalDateTime endDate = LocalDate.now().atTime(23, 59, 59);
            Map<String, Set<Roles>> rolesByEmail = userRepo.findAllUsers().stream()
                    .collect(Collectors.toMap(UserDetailsWithRoles::email, UserDetailsWithRoles::roles, (left, right) -> left));

            for (UserForSchedule user : userInformation) {
                if (!StringUtils.hasLength(user.email())) {
                    continue;
                }

                List<Long> millIds = csvReportGenerator.resolveSchedulerMillIds(user, rolesByEmail);
                if (millIds.isEmpty()) {
                    log.warn("No mills found for inward report user {}", user.email());
                    continue;
                }

                log.info("Sending inward report to {} for mills {}", user.email(), millIds);
                mailSender.sendReportToMail(
                        csvReportGenerator.buildDailyInwardReportAttachments(startDate, endDate, millIds),
                        List.of(user.email()),
                        "Daily Inward Report for",
                        "Daily Inward"
                );
            }
        } catch (Exception e) {
            log.error("Error sending daily Inward Report email: ", e);
        }
    }

    /**
     * sendDailyProductionReport - Sends the daily production report email.
     * Generates production shift and small packing Excel reports and sends them to users with the daily production report property enabled.
     *
     */
    @DynamicScheduler(SchedulerPropertyEnum.PRODUCTION_REPORT_SENDING_CRON)
    public void sendDailyProductionReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByDailyProductionReportTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.warn("No user found for the scheduler property.");
                return;
            }

            LocalDateTime requestTime = LocalDateTime.now().withHour(17);
            Map<String, Set<Roles>> rolesByEmail = userRepo.findAllUsers().stream()
                    .collect(Collectors.toMap(UserDetailsWithRoles::email, UserDetailsWithRoles::roles, (left, right) -> left));

            for (UserForSchedule user : userInformation) {
                if (!StringUtils.hasLength(user.email())) {
                    continue;
                }

                List<Long> millIds = csvReportGenerator.resolveSchedulerMillIds(user, rolesByEmail);
                if (millIds.isEmpty()) {
                    log.warn("No mills found for daily production report user {}", user.email());
                    continue;
                }

                log.info("Sending daily production report to {} for mills {}", user.email(), millIds);
                mailSender.sendReportToMail(
                        csvReportGenerator.buildDailyProductionReportAttachments(requestTime, millIds),
                        List.of(user.email()),
                        "Daily Production Report for",
                        "Daily Production"
                );
            }
        } catch (Exception e) {
            log.error("Error sending daily Production Report email: ", e);
        }
    }

    /**
     * sendInwardTrackingReport - Sends the inward tracking report email.
     * Generates a CSV report for inward tracking and sends it to users with the inward tracking property enabled.
     *
     */
//    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    @Deprecated
    public void sendInwardTrackingReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByInwardTrackingTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.error("No user found for the scheduler property when send inward tracking report.");
            }
            userInformation.forEach(user -> {
                byte[] attachments;
                try {
                    attachments = csvReportGenerator.generateInwardTrackingReport(user.millIds().stream().toList());
                } catch (AppException | InvalidArgumentException e) {
                    throw new RuntimeException(e);
                }
                mailSender.sendReportToMail(
                        attachments,
                        "inward_tracking_report.csv",
                        List.of(user.email()),
                        "Inward Tracking Report for",
                        "Inward Tracking"
                );
            });
        } catch (Exception e) {
            log.error("Error sending Inward Tracking Report email: ", e);
        }
    }

    /**
     * sendPurchasePendingSaudaTrackingReport - Sends the pending sauda for purchase tracking report email.
     * Generates a CSV report for purchase sauda tracking
     * and sends it to users with the pending sauda for purchase tracking property enabled.
     *
     * @throws Exception If an error occurs during report generation or email sending.
     */
    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    public void sendPurchasePendingSaudaTrackingReport() {
        log.info("Sending purchase pending Sauda Tracking");
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByPurchasePendingSaudaTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.error("No user found for the scheduler property when send sauda for purchase  tracking report.");
            }
            userInformation.forEach(user -> {
                byte[] attachments = csvReportGenerator.generatePendingSaudaTrackingReport(user.millIds().stream().toList());

                mailSender.sendReportToMail(
                        attachments,
                        "pending_purchase_sauda_report.csv",
                        List.of(user.email()),
                        "Pending Sauda Tracking Report for",
                        "Pending Sauda Tracking"
                );
            });
        } catch (Exception e) {
            log.error("Error sending sauda for purchase  Report email: ", e);
        }
    }

    /**
     * sendPSalesPendingSaudaTrackingReport - Sends the pending sauda for sale tracking report email.
     * Generates a CSV report for sale Sauda tracking
     * and sends it to users with the pending sauda for sale tracking property enabled.
     *
     * @throws Exception If an error occurs during report generation or email sending.
     */
    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    public void sendSalesPendingSaudaTrackingReport() {
        log.info("Sending Sales pending Sauda Tracking");
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDBySalesPendingSaudaTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.error("No user found for the scheduler property when send sauda for sale Sauda tracking report.");
            }
            userInformation.forEach(user -> {
                byte[] attachments = csvReportGenerator.pendingSaudaReportForSales(user.millIds().stream().toList());

                mailSender.sendReportToMail(
                        attachments,
                        "pending_sales_sauda_report.csv",
                        List.of(user.email()),
                        "Pending Sauda Tracking Report for",
                        "Pending Sauda Tracking"
                );
            });
        } catch (Exception e) {
            log.error("Error sending sauda for sale sauda Report email: ", e);
        }
    }

    /**
     * sendInwardSummaryReport - Sends the inward summary report email.
     * Generates an Excel report for inward summary and sends it to users with the inward summary property enabled.
     */
    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    public void sendInwardSummaryReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByInwardSummaryTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.warn("No user found for the scheduler property.");
                return;
            }

            LocalDateTime startDate = LocalDate.now().atTime(0, 0, 0);
            LocalDateTime endDate = LocalDate.now().atTime(23, 59, 59);
            Map<String, Set<Roles>> rolesByEmail = userRepo.findAllUsers().stream()
                    .collect(Collectors.toMap(UserDetailsWithRoles::email, UserDetailsWithRoles::roles, (left, right) -> left));

            for (UserForSchedule user : userInformation) {
                if (!StringUtils.hasLength(user.email())) {
                    continue;
                }

                List<Long> millIds = csvReportGenerator.resolveSchedulerMillIds(user, rolesByEmail);
                if (millIds.isEmpty()) {
                    log.warn("No mills found for inward summary report user {}", user.email());
                    continue;
                }

                log.info("Sending inward summary report to {} for mills {}", user.email(), millIds);
                mailSender.sendReportToMail(
                        csvReportGenerator.buildInwardSummaryReportAttachments(startDate, endDate, millIds),
                        List.of(user.email()),
                        "Inward Summary Report for",
                        "Inward Summary"
                );
            }
        } catch (Exception e) {
            log.error("Error sending Inward Summary Report email: ", e);
        }
    }

    /**
     * sendSaudaOutstandingReport - Sends the Sauda outstanding report email.
     * Generates an Excel report for Sauda outstanding and sends it to users with the Sauda outstanding report property enabled.
     */
    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    public void sendSaudaOutstandingReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDBySaudaOutstandingReportTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.warn("No user found for the scheduler property.");
                return;
            }

            LocalDateTime startDate = LocalDate.now().atTime(0, 0, 0);
            LocalDateTime endDate = LocalDate.now().atTime(23, 59, 59);
            Map<String, Set<Roles>> rolesByEmail = userRepo.findAllUsers().stream()
                    .collect(Collectors.toMap(UserDetailsWithRoles::email, UserDetailsWithRoles::roles, (left, right) -> left));

            for (UserForSchedule user : userInformation) {
                if (!StringUtils.hasLength(user.email())) {
                    continue;
                }

                List<Long> millIds = csvReportGenerator.resolveSchedulerMillIds(user, rolesByEmail);
                if (millIds.isEmpty()) {
                    log.warn("No mills found for sauda outstanding report user {}", user.email());
                    continue;
                }

                log.info("Sending sauda outstanding report to {} for mills {}", user.email(), millIds);
                mailSender.sendReportToMail(
                        csvReportGenerator.buildSaudaOutstandingReportAttachments(startDate, endDate, millIds),
                        List.of(user.email()),
                        "Sauda Outstanding Report for",
                        "Sauda Outstanding"
                );
            }
        } catch (Exception e) {
            log.error("Error sending Sauda Outstanding Report email: ", e);
        }
    }

    /**
     * sendTransportReport - Sends the transport report email.
     * Generates a CSV report for transport register and sends it to users with the transport report property enabled.
     *
     * @throws Exception If an error occurs during report generation or email sending.
     */
    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    public void sendTransportReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByTransportReportTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.error("No user found for the scheduler property when send transport register report.");
            }
            userInformation.forEach(user -> {
                byte[] attachments;
                try {
                    attachments = csvReportGenerator.generateTransporterRegisterCSV(LocalDateTime.now().withHour(0).withMinute(0).withSecond(0), LocalDateTime.now().withHour(23).withMinute(59).withSecond(59), true, user.millIds().stream().toList());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                mailSender.sendReportToMail(
                        attachments,
                        "transport_report.csv",
                        List.of(user.email()),
                        "Transport Register Report for",
                        "Transport Register"
                );
            });
        } catch (Exception e) {
            log.error("Error sending Inward Report email: ", e);
        }
    }

    /**
     * sendDispatchReport - Sends the dispatch report email.
     * Generates an Excel report for dispatch deliveries and sends it to users with the dispatch report property enabled.
     */
    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    public void sendDispatchReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByDispatchReportTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.warn("No user found for the scheduler property.");
                return;
            }

            LocalDateTime startDate = LocalDate.now().atTime(0, 0, 0);
            LocalDateTime endDate = LocalDate.now().atTime(23, 59, 59);
            Map<String, Set<Roles>> rolesByEmail = userRepo.findAllUsers().stream()
                    .collect(Collectors.toMap(UserDetailsWithRoles::email, UserDetailsWithRoles::roles, (left, right) -> left));

            for (UserForSchedule user : userInformation) {
                if (!StringUtils.hasLength(user.email())) {
                    continue;
                }

                List<Long> millIds = csvReportGenerator.resolveSchedulerMillIds(user, rolesByEmail);
                if (millIds.isEmpty()) {
                    log.warn("No mills found for dispatch report user {}", user.email());
                    continue;
                }

                log.info("Sending dispatch report to {} for mills {}", user.email(), millIds);
                mailSender.sendReportToMail(
                        csvReportGenerator.buildDispatchReportAttachments(startDate, endDate, millIds),
                        List.of(user.email()),
                        "Dispatch Report for",
                        "Dispatch"
                );
            }
        } catch (Exception e) {
            log.error("Error sending Dispatch Report email: ", e);
        }
    }

    /**
     * sendShootingReport - Sends the shooting report email.
     * Generates a CSV report for electric and shooting details and sends it to users with the shooting report property enabled.
     *
     * @throws Exception If an error occurs during report generation or email sending.
     */
    @DynamicScheduler(SchedulerPropertyEnum.PRODUCTION_REPORT_SENDING_CRON)
    public void sendShootingReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByShootingReportTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.error("No user found for the scheduler property when send shooting report.");
            }
            userInformation.forEach(user -> {
                byte[] csvAttachment;
                try {
                    csvAttachment = csvReportGenerator.generateShootingReportCSV(
                            LocalDateTime.now().withHour(0).withMinute(0).withSecond(0),
                            LocalDateTime.now().withHour(23).withMinute(59).withSecond(59),
                            true,
                            user.millIds().stream().toList(),
                            null,
                            null
                    );
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }

                mailSender.sendReportToMail(
                        csvAttachment,
                        "electric_shooting_report.csv",
                        List.of(user.email()),
                        "Electric And Shooting Report for",
                        "Electric And Shooting"
                );
            });
        } catch (Exception e) {
            log.error("Error sending Inward Report email: ", e);
        }
    }

    /**
     * sendStockSummaryReport - Sends the stock summary report email.
     * Generates a CSV report for stock summary and sends it to users with the stock summary property enabled.
     *
     * @throws Exception If an error occurs during report generation or email sending.
     */
    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    public void sendStockSummaryReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByStockSummaryTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.warn("No user found for the scheduler property when send stock summary report.");
                return;
            }

            Map<String, Set<Roles>> rolesByEmail = userRepo.findAllUsers().stream()
                    .collect(Collectors.toMap(UserDetailsWithRoles::email, UserDetailsWithRoles::roles, (left, right) -> left));

            for (UserForSchedule user : userInformation) {
                if (!StringUtils.hasLength(user.email())) {
                    continue;
                }

                List<Long> millIds = csvReportGenerator.resolveSchedulerMillIds(user, rolesByEmail);
                if (millIds.isEmpty()) {
                    log.warn("No mills found for stock summary report user {}", user.email());
                    continue;
                }

                log.info("Sending stock summary report to {} for mills {}", user.email(), millIds);
                byte[] csvAttachment = csvReportGenerator.generateStockSummary(millIds);
                mailSender.sendReportToMail(
                        csvAttachment,
                        "stock_summary_report.csv",
                        List.of(user.email()),
                        "Stock Summary Report for",
                        "Stock Summary"
                );
            }
        } catch (Exception e) {
            log.error("Error sending Stock Summary Report email: ", e);
        }
    }

    /**
     * sendRequisitionReport - Sends the requisition report email.
     * Generates a CSV report for requisitions and sends it to users with the requisition report property enabled.
     *
     * @throws Exception If an error occurs during report generation or email sending.
     */
    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    public void sendRequisitionReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByRequisitionReportTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.error("No user found for the scheduler property when send requisition report.");
            }
            userInformation.forEach(user -> {
                byte[] csvAttachment;
                try {
                    csvAttachment = csvReportGenerator.generateRequisitionCSV(LocalDateTime.now().withHour(0).withMinute(0).withSecond(0), LocalDateTime.now().withHour(23).withMinute(59).withSecond(59), user.millIds().stream().toList());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                mailSender.sendReportToMail(
                        csvAttachment,
                        "requisition_report.csv",
                        List.of(user.email()),
                        "Requisition Report for",
                        "Requisition"
                );
            });
        } catch (Exception e) {
            log.error("Error sending Inward Report email: ", e);
        }
    }

    /**
     * sendWheatStockReport - Sends the wheat stock report email.
     * Generates a CSV report for wheat stock and sends it to users with the wheat stock report property enabled.
     *
     * @throws Exception If an error occurs during report generation or email sending.
     */
    @DynamicScheduler(SchedulerPropertyEnum.REPORT_SENDING_CRON)
    public void sendWheatStockReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByWheatStockReportTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.warn("No user found for the scheduler property when send wheat stock report.");
                return;
            }

            Map<String, Set<Roles>> rolesByEmail = userRepo.findAllUsers().stream()
                    .collect(Collectors.toMap(UserDetailsWithRoles::email, UserDetailsWithRoles::roles, (left, right) -> left));

            for (UserForSchedule user : userInformation) {
                if (!StringUtils.hasLength(user.email())) {
                    continue;
                }

                List<Long> millIds = csvReportGenerator.resolveSchedulerMillIds(user, rolesByEmail);
                if (millIds.isEmpty()) {
                    log.warn("No mills found for wheat stock report user {}", user.email());
                    continue;
                }

                log.info("Sending wheat stock report to {} for mills {}", user.email(), millIds);
                byte[] csvAttachment = csvReportGenerator.generateWheatStockCSV(millIds);
                mailSender.sendReportToMail(
                        csvAttachment,
                        "wheat_stock_report.csv",
                        List.of(user.email()),
                        "Wheat Stock Report for",
                        "Wheat Stock"
                );
            }
        } catch (Exception e) {
            log.error("Error sending Wheat Stock Report email: ", e);
        }
    }

    /**
     * sendMonthlyReport - Sends the monthly consumption report email.
     * Generates a CSV report for monthly consumption and sends it to users with the monthly consumption report property enabled.
     *
     * @throws Exception If an error occurs during report generation or email sending.
     */
    @DynamicScheduler(SchedulerPropertyEnum.MONTHLY_REPORT_SENDING_CRON)
    public void sendMonthlyReport() {
        try {
            List<UserForSchedule> userInformation = schedulerRepository.findAllUserIDByMonthlyConsumtionReportTrueAndDeletedFalse();
            if (userInformation.isEmpty()) {
                log.error("No user found for the scheduler property when send monthly consumption report.");
            }
            userInformation.forEach(user -> {
                byte[] csvAttachment = csvReportGenerator.generateMonthlyConsumptionReport(user.millIds().stream().toList());
                mailSender.sendReportToMail(
                        csvAttachment,
                        "monthly-consumption-report.csv",
                        List.of(user.email()),
                        "Monthly Consumption Report for",
                        "Monthly Consumption"
                );
            });
        } catch (Exception e) {
            log.error("Error sending Inward Report email: ", e);
        }
    }

    /**
     * sendProductionEntryNotification - Sends a production entry notification.
     * Sends a notification to production executives to enter production details.
     *
     * @throws AppException If an error occurs during notification sending.
     */
    @DynamicScheduler(SchedulerPropertyEnum.PRODUCTION_INSERT_NOTIFICATION_CRON)
    public void sendProductionEntryNotification() throws AppException {
        String time = productionService.getProductionDetails().getTimeFormat();
        firebaseService.sendNotification(
                "Enter Production Details",
                "Enter production details for " + time,
                "productionDetails",
                Roles.PRODUCTION_EXECUTIVE,
                Map.of(
                        "index", "0"
                )
        );
    }

    /**
     * sendAdjustmentNotification - Sends an adjustment notification.
     * Sends a notification to production stock managers to enter production adjustments.
     */
    @DynamicScheduler(SchedulerPropertyEnum.SHIFT_END_NOTIFICATION_CRON)
    public void sendAdjustmentNotification() {
        String time = LocalDate.now().minusDays(1).toString();
        firebaseService.sendNotification(
                "Enter Adjustment",
                "Enter production adjustments for " + time,
                "AdjustmentReport",
                Roles.PRODUCTION_STOCK_MANAGER,
                Map.of(
                        "isView", "false",
                        "data", "null"
                )
        );
    }

    /**
     * sendShootingReportNotification - Sends a shooting report notification.
     * Sends a notification to production stock managers to enter electric and shooting details.
     */
    @DynamicScheduler(SchedulerPropertyEnum.SHIFT_END_NOTIFICATION_CRON)
    public void sendShootingReportNotification() {
        String time = LocalDate.now().minusDays(1).toString();
        firebaseService.sendNotification(
                "Enter Electric & Shooting Report",
                "Enter electric and shooting details for " + time,
                "ShootingReport",
                Roles.PRODUCTION_STOCK_MANAGER,
                Map.of(
                        "isView", "false",
                        "data", "null",
                        "shiftId", StringUtils.hasLength(productionService.getShiftIdFromTime(LocalDateTime.now().withHour(18))) ? productionService.getShiftIdFromTime(LocalDateTime.now().withHour(18)) : ""
                )
        );
    }
}
