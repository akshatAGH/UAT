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
import org.springframework.stereotype.Service;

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
}
