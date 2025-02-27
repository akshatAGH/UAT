/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import com.upheadmanagment.millmitra.dto.BrokerDTO;
import com.upheadmanagment.millmitra.dto.InboundResponseDTO;
import com.upheadmanagment.millmitra.dto.InboundingDTO;
import com.upheadmanagment.millmitra.dto.QualityCheckReportDTO;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.util.ByteArrayDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class CronReportGenerator { // TODO: Pending
    @Autowired
    private InboundService inboundService;
    @Autowired
    private JavaMailSender mailSender;

//    public byte[] generateInwardReport() throws IOException {
//        List<InboundResponseDTO> inboundDetails = inboundService.getInboundDetailsByDate(LocalDateTime.now().minusDays(1));
//
//        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
//        OutputStreamWriter writer = new OutputStreamWriter(outputStream);
//
//        writer.write("SL,Vehicle No.,Supplier Name,Pkts,Weight,Moisture,H.L,Refraction\n");
//
//        int serialNumber = 1;
//        for (InboundResponseDTO inbound : inboundDetails) {
//            for (InboundingDTO details : inbound.getInboundingDetails()) {
//                String baseData = serialNumber + "," +
//                        (details.getShipment().getTruckNumber() != null ? details.getShipment().getTruckNumber() : "") + "," +
//                        (details.getBroker() != null ? details.getBroker().getName() : (details.getParty() != null ? details.getParty().getName() : "")) + "," +
//                        (details.getShipment().getBags() != null ? details.getShipment().getBags() : "") + "," +
//                        (details.getShipment().getWeight() != null ? details.getShipment().getWeight() : "");
//
//                writer.write(baseData + ",");
//                writer.write(details.getInitialQualityCheckReport() != null && details.getInitialQualityCheckReport().getMoisture() != null ? details.getInitialQualityCheckReport().getMoisture() + "," : ",");
//                writer.write(details.getInitialQualityCheckReport() != null && details.getInitialQualityCheckReport().getHectorLiter() != null ? details.getInitialQualityCheckReport().getHectorLiter() + "," : ",");
//                writer.write(details.getInitialQualityCheckReport() != null && details.getInitialQualityCheckReport().getRefraction() != null ? details.getInitialQualityCheckReport().getRefraction() + "\n" : "\n");
//
//                writer.write(",,,,,");
//                writer.write(details.getIntermediateQualityCheckReport() != null && details.getIntermediateQualityCheckReport().getMoisture() != null ? details.getIntermediateQualityCheckReport().getMoisture() + "," : ",");
//                writer.write(details.getIntermediateQualityCheckReport() != null && details.getIntermediateQualityCheckReport().getHectorLiter() != null ? details.getIntermediateQualityCheckReport().getHectorLiter() + "," : ",");
//                writer.write(details.getIntermediateQualityCheckReport() != null && details.getIntermediateQualityCheckReport().getRefraction() != null ? details.getIntermediateQualityCheckReport().getRefraction() + "\n" : "\n");
//
//                serialNumber++;
//            }
//        }
//
//        writer.flush();
//        writer.close();
//
//        return outputStream.toByteArray();
//    }

    public byte[] generateInwardReport() throws IOException {
        List<InboundResponseDTO> inboundDetails = inboundService.getInboundDetailsByDate(LocalDateTime.now().minusDays(1));

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(outputStream)) {

            writer.write("SL,Sauda Id,Vehicle No.,Broker Name,Supplier Name,Pkts,Weight,Initial QC Moisture,Initial QC H.L,Initial QC Gluten,Initial QC Refraction, Intermediate QC Moisture,Intermediate QC H.L,Intermediate QC Gluten,Intermediate QC Refraction\n");

            int serialNumber = 1;
            for (InboundResponseDTO inbound : inboundDetails) {
                for (InboundingDTO details : inbound.getInboundingDetails()) {
                    writer.write(formatBaseData(serialNumber++, details));
                }
            }

            writer.flush();
            return outputStream.toByteArray();
        }
    }

    private String formatBaseData(int serialNumber, InboundingDTO details) {
        return String.join(",",
                String.valueOf(serialNumber),
                getOrEmpty(details.getSauda().getSaudaId()),
                getOrEmpty(details.getShipment().getTruckNumber()),
                getOrEmpty(Objects.requireNonNullElse(details.getBroker(), BrokerDTO.builder().build()).getName()),
                getOrEmpty(details.shipment.getSupplier()),
                getOrEmpty(details.getShipment().getBags()),
                getOrEmpty(details.getShipment().getWeight()),
                this.getQCInformation(details.getInitialQualityCheckReport()),
                this.getQCInformation(details.getIntermediateQualityCheckReport())
        ) + ",";
    }

    private String getQCInformation(QualityCheckReportDTO qualityCheckReportDTO) {
        return qualityCheckReportDTO != null ?
                getOrEmpty(qualityCheckReportDTO.getMoisture()) + "," +
                        getOrEmpty(qualityCheckReportDTO.getHectorLiter()) + "," +
                        getOrEmpty(qualityCheckReportDTO.getGluten()) + "," +
                        getOrEmpty(qualityCheckReportDTO.getRefraction()) : ",,,";
    }

    private String getSupplierName(InboundingDTO details) {
        return details.getBroker() != null ? details.getBroker().getName() :
                (details.getParty() != null ? details.getParty().getName() : "");
    }

    private String getOrEmpty(Object value) {
        return Objects.requireNonNullElse(value, "").toString();
    }

    public void sendInwardEmailWithAttachment(byte[] csvData, String filename, List<String> receiver) throws Exception {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);

        helper.setSubject("Daily Inward Report");
        helper.setText("Please find the attached inward report.");
        helper.addAttachment(filename, new ByteArrayDataSource(csvData, "text/csv"));

        receiver.forEach(mail -> {
            try {
                log.error("Sending email to: {}", mail);
                helper.setTo(mail);
                mailSender.send(message);
            } catch (MessagingException e) {
                log.error("Error sending email: ", e);
            }
        });
    }
}
