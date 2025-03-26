/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service;

import jakarta.mail.MessagingException;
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

    public void sendReportToMail(byte[] csvData, String filename, List<String> receiver, String subject, String reportName) throws Exception {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        String date = LocalDateTime.now().format(formatter);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true);

        helper.setSubject(subject + " " + date);
        helper.setText(String.format("Good Day,<br>Please find the attached Daily %s Report.<br><br>Best Regards", reportName), true);
        helper.addAttachment(filename, new ByteArrayDataSource(csvData, "text/csv"));

        receiver.forEach(mail -> {
            try {
                log.info("Sending email to: {}", mail);
                helper.setTo(mail);
                mailSender.send(message);
            } catch (MessagingException e) {
                log.error("Error sending email: ", e);
            }
        });
    }
}
