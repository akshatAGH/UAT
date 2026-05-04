/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.notification;

import com.upheadmanagment.millmitra.dto.request_response.notification.Attachment;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.util.ByteArrayDataSource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
public class MailSender {
    @Autowired
    private JavaMailSender mailSender;

    /**
     * Sends a report to multiple email addresses.
     *
     * @param csvData    The CSV data to be sent as an attachment.
     * @param filename   The name of the file to be attached.
     * @param receivers  The list of email addresses to send the report to.
     * @param subject    The subject of the email.
     * @param reportName The name of the report.
     */
    public void sendReportToMail(byte[] csvData, String filename, List<String> receivers, String subject, String reportName) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        String date = LocalDateTime.now().format(formatter);

        for (String email : receivers) {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true);

                helper.setTo(email);
                helper.setSubject(subject + " " + date);
                helper.setText(String.format(
                        "Good Day,<br>Please find the attached %s Report.<br><br>Best Regards", reportName), true);
                helper.addAttachment(filename, new ByteArrayDataSource(csvData, "text/csv"));

                log.info("Sending email to: {}", email);
                mailSender.send(message);
            } catch (Exception e) {
                log.error("Error sending email to {}: {}", email, e.getMessage(), e);
            }
        }
    }

    /**
     * Sends a report with multiple attachments to multiple email addresses.
     *
     * @param attachments The list of attachments to be sent.
     * @param receivers   The list of email addresses to send the report to.
     * @param subject     The subject of the email.
     * @param reportName  The name of the report.
     */
    public void sendReportToMail(List<Attachment> attachments, List<String> receivers, String subject, String reportName) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        String date = LocalDateTime.now().format(formatter);

        for (String email : receivers) {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true);

                helper.setTo(email);
                helper.setSubject(subject + " " + date);
                helper.setText(String.format(
                        "Good Day,<br>Please find the attached Daily %s Report(s).<br><br>Best Regards", reportName), true);

                for (Attachment attachment : attachments) {
                    helper.addAttachment(
                            attachment.fileName(),
                            new ByteArrayDataSource(attachment.data(), attachment.contentType())
                    );
                }

                log.info("With Multiple file Sending email to: {}", email);
                mailSender.send(message);
            } catch (Exception e) {
                log.error("Error sending email to {}: {}", email, e.getMessage(), e);
            }
        }
    }

    /**
     * Sends a purchase sauda creation notification email.
     *
     * @param email            The email address of the broker/party.
     * @param recipientName    The name of the broker/party.
     * @param saudaId          The unique sauda ID.
     * @param truckCount       The number of trucks in the sauda.
     * @param pricePerQuintal  The price per quintal.
     * @param stateName        The state name.
     * @param millName         The mill name.
     * @param expectedDelivery The expected delivery date.
     */
    @Async
    public void sendPurchaseSaudaCreationEmail(String email, String recipientName, String saudaId,
                                               int truckCount, BigDecimal pricePerQuintal,
                                               String stateName, String millName, LocalDateTime expectedDelivery) {
        if (!StringUtils.hasLength(email)) {
            log.warn("Cannot send purchase sauda email - email is empty for recipient: {}", recipientName);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
            String deliveryDate = expectedDelivery != null ? expectedDelivery.format(formatter) : "To be confirmed";
            String currentDate = LocalDateTime.now().format(formatter);

            helper.setTo(email);
            helper.setSubject("Purchase Sauda Confirmation - " + saudaId);
            helper.setText(buildPurchaseSaudaEmailBody(recipientName, saudaId, truckCount,
                    pricePerQuintal, stateName, millName, deliveryDate, currentDate), true);

            log.info("Sending purchase sauda creation email to: {} for sauda: {}", email, saudaId);
            mailSender.send(message);
            log.info("Successfully sent purchase sauda creation email to: {}", email);
        } catch (Exception e) {
            log.error("Error sending purchase sauda creation email to {}: {}", email, e.getMessage(), e);
        }
    }

    /**
     * Sends a sales sauda creation notification email.
     *
     * @param email            The email address of the broker/customer.
     * @param recipientName    The name of the broker/customer.
     * @param saudaId          The unique sauda ID.
     * @param productName      The product name.
     * @param quantity         The quantity.
     * @param pricePerQuintal  The price per quintal.
     * @param regionName       The region name.
     * @param millName         The mill name.
     * @param expectedDelivery The expected delivery date.
     * @param deliveryType     The delivery type (FOR/Ex-Mill).
     */
    @Async
    public void sendSalesSaudaCreationEmail(String email, String recipientName, String saudaId,
                                            String productName, BigDecimal quantity,
                                            BigDecimal pricePerQuintal, String regionName,
                                            String millName, LocalDateTime expectedDelivery,
                                            String deliveryType) {
        if (!StringUtils.hasLength(email)) {
            log.warn("Cannot send sales sauda email - email is empty for recipient: {}", recipientName);
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
            String deliveryDate = expectedDelivery != null ? expectedDelivery.format(formatter) : "To be confirmed";
            String currentDate = LocalDateTime.now().format(formatter);

            helper.setTo(email);
            helper.setSubject("Sales Sauda Confirmation - " + saudaId);
            helper.setText(buildSalesSaudaEmailBody(recipientName, saudaId, productName, quantity,
                    pricePerQuintal, regionName, millName, deliveryDate, deliveryType, currentDate), true);

            log.info("Sending sales sauda creation email to: {} for sauda: {}", email, saudaId);
            mailSender.send(message);
            log.info("Successfully sent sales sauda creation email to: {}", email);
        } catch (Exception e) {
            log.error("Error sending sales sauda creation email to {}: {}", email, e.getMessage(), e);
        }
    }

    /**
     * Sends a purchase sauda edited notification email to a Purchase Head.
     *
     * @param email            The email address of the Purchase Head.
     * @param recipientName    The name of the recipient.
     * @param saudaId          The unique sauda ID.
     * @param truckCount       The (updated) number of trucks.
     * @param pricePerQuintal  The (updated) price per quintal.
     * @param stateName        The state name.
     * @param millName         The mill name.
     * @param expectedDelivery The (updated) expected delivery date.
     * @param editorName       The name of the user who made the edit.
     */
    @Async
    public void sendPurchaseSaudaEditedEmail(String email, String recipientName, String saudaId,
                                             int truckCount, BigDecimal pricePerQuintal,
                                             String stateName, String millName,
                                             LocalDateTime expectedDelivery, String editorName) {
        if (!StringUtils.hasLength(email)) {
            log.warn("Cannot send sauda-edited email - email is empty for recipient: {}", recipientName);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
            String deliveryDate = expectedDelivery != null ? expectedDelivery.format(formatter) : "To be confirmed";
            String editDate = LocalDateTime.now().format(formatter);

            helper.setTo(email);
            helper.setSubject("Purchase Sauda Edited - " + saudaId);
            helper.setText(buildPurchaseSaudaEditedEmailBody(recipientName, saudaId, truckCount,
                    pricePerQuintal, stateName, millName, deliveryDate, editDate, editorName), true);

            log.info("Sending purchase sauda edited email to: {} for sauda: {}", email, saudaId);
            mailSender.send(message);
            log.info("Successfully sent purchase sauda edited email to: {}", email);
        } catch (Exception e) {
            log.error("Error sending purchase sauda edited email to {}: {}", email, e.getMessage(), e);
        }
    }

    /**
     * Builds the HTML email body for purchase sauda edit notification.
     */
    private String buildPurchaseSaudaEditedEmailBody(String recipientName, String saudaId,
                                                     int truckCount, BigDecimal pricePerQuintal,
                                                     String stateName, String millName,
                                                     String deliveryDate, String editDate,
                                                     String editorName) {
        return String.format("""
                        <html>
                        <body style="font-family: Arial, sans-serif; line-height: 1.6; color: #333;">
                            <div style="max-width: 600px; margin: 0 auto; padding: 20px;">
                                <h2 style="color: #c0392b;">Purchase Sauda Edited</h2>
                                <p>Dear <strong>%s</strong>,</p>
                                <p>Please be informed that the following purchase sauda has been <strong>edited</strong>. The updated details are shown below:</p>
                        
                                <table style="width: 100%%; border-collapse: collapse; margin: 20px 0;">
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Sauda ID</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Number of Trucks</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%d</td>
                                    </tr>
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Price per Quintal</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">₹%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>State</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Mill</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Expected Delivery Date</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Edited By</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Edit Date</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                </table>
                        
                                <p>If you have any questions, please contact the relevant team immediately.</p>
                        
                                <p>Best Regards,<br><strong>Mill Mitra Team</strong></p>
                            </div>
                        </body>
                        </html>
                        """, recipientName, saudaId, truckCount, pricePerQuintal.toString(),
                stateName, millName, deliveryDate, editorName, editDate);
    }

    /**
     * Builds the HTML email body for purchase sauda notification.
     */
    private String buildPurchaseSaudaEmailBody(String recipientName, String saudaId, int truckCount,
                                               BigDecimal pricePerQuintal, String stateName,
                                               String millName, String deliveryDate, String currentDate) {
        return String.format("""
                        <html>
                        <body style="font-family: Arial, sans-serif; line-height: 1.6; color: #333;">
                            <div style="max-width: 600px; margin: 0 auto; padding: 20px;">
                                <h2 style="color: #2c5530;">Purchase Sauda Confirmation</h2>
                                <p>Dear <strong>%s</strong>,</p>
                                <p>We are pleased to confirm that your purchase sauda has been successfully created. Please find the details below:</p>
                        
                                <table style="width: 100%%; border-collapse: collapse; margin: 20px 0;">
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Sauda ID</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Number of Trucks</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%d</td>
                                    </tr>
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Price per Quintal</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">₹%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>State</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Mill</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Expected Delivery Date</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Sauda Date</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                </table>
                        
                                <p>If you have any questions or need further assistance, please don't hesitate to contact us.</p>
                        
                                <p>Best Regards,<br><strong>Mill Mitra Team</strong></p>
                            </div>
                        </body>
                        </html>
                        """, recipientName, saudaId, truckCount, pricePerQuintal.toString(),
                stateName, millName, deliveryDate, currentDate);
    }

    /**
     * Builds the HTML email body for sales sauda notification.
     */
    private String buildSalesSaudaEmailBody(String recipientName, String saudaId, String productName,
                                            BigDecimal quantity, BigDecimal pricePerQuintal,
                                            String regionName, String millName, String deliveryDate,
                                            String deliveryType, String currentDate) {
        return String.format("""
                        <html>
                        <body style="font-family: Arial, sans-serif; line-height: 1.6; color: #333;">
                            <div style="max-width: 600px; margin: 0 auto; padding: 20px;">
                                <h2 style="color: #2c5530;">Sales Sauda Confirmation</h2>
                                <p>Dear <strong>%s</strong>,</p>
                                <p>We are pleased to confirm that your sales sauda has been successfully created. Please find the details below:</p>
                        
                                <table style="width: 100%%; border-collapse: collapse; margin: 20px 0;">
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Sauda ID</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Product</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Quantity (Quintal)</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Price per Quintal</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">₹%s</td>
                                    </tr>
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Region</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Mill</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Delivery Type</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr>
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Expected Delivery Date</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                    <tr style="background-color: #f5f5f5;">
                                        <td style="padding: 10px; border: 1px solid #ddd;"><strong>Sauda Date</strong></td>
                                        <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
                                    </tr>
                                </table>
                        
                                <p>If you have any questions or need further assistance, please don't hesitate to contact us.</p>
                        
                                <p>Best Regards,<br><strong>Mill Mitra Team</strong></p>
                            </div>
                        </body>
                        </html>
                        """, recipientName, saudaId, productName, quantity.toString(),
                pricePerQuintal.toString(), regionName, millName, deliveryType, deliveryDate, currentDate);
    }
}
