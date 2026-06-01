/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.service.features.broker_app.other;

import com.upheadmanagment.millmitra.entity.auth.User;
import com.upheadmanagment.millmitra.entity.features.broker_app.expense.Expense;
import com.upheadmanagment.millmitra.exception.EntityNotFoundException;
import com.upheadmanagment.millmitra.repository.auth.UserRepo;
import com.upheadmanagment.millmitra.repository.features.broker_app.expense.ExpenseRepo;
import com.upheadmanagment.millmitra.service.features.broker_app.BrokerAppBaseService;
import com.upheadmanagment.millmitra.utils.MassagesUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * CSVReportService - Service for generating CSV reports for the Broker App.
 *
 * @author AKSHAT GARG
 * @since 01-06-26
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CSVReportService extends BrokerAppBaseService {

    private final ExpenseRepo expenseRepo;
    private final UserRepo userRepo;
    private final MassagesUtil massagesUtil;

    /**
     * Generates a CSV report for expenses of a specific sales person between start and end dates.
     *
     * @param salesPersonId the ID of the sales person
     * @param startDate     the start date (inclusive)
     * @param endDate       the end date (inclusive)
     * @return byte array containing the CSV data
     * @throws EntityNotFoundException if the sales person is not found
     */
    public byte[] generateExpenseReport(Long salesPersonId, LocalDate startDate, LocalDate endDate) throws EntityNotFoundException {
        try {
            // Validate that the sales person exists
            User salesPerson = userRepo.findById(salesPersonId)
                    .orElseThrow(() -> new EntityNotFoundException(
                            massagesUtil.languageProcess("global.entity.notFound.message", null)
                    ));

            // Set default dates if not provided
            if (startDate == null) {
                startDate = LocalDate.now().withDayOfMonth(1);
            }
            if (endDate == null) {
                endDate = LocalDate.now();
            }

            // Fetch expenses for the date range
            List<Expense> expenses = expenseRepo.findByUserIdAndDateRange(salesPersonId, startDate, endDate);

            // Generate CSV
            return generateExpenseCSV(salesPerson, expenses, startDate, endDate);

        } catch (Exception e) {
            log.error("Error generating expense report: {}", e.getMessage(), e);
            throw new RuntimeException("Error generating expense report", e);
        }
    }

    /**
     * Generates the CSV content from the expense list.
     *
     * @param salesPerson the sales person entity
     * @param expenses    the list of expenses
     * @param startDate   the report start date
     * @param endDate     the report end date
     * @return byte array containing the CSV data
     */
    private byte[] generateExpenseCSV(User salesPerson, List<Expense> expenses, LocalDate startDate, LocalDate endDate) {
        try (ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
             OutputStreamWriter writer = new OutputStreamWriter(byteArrayOutputStream);
             CSVPrinter csvPrinter = new CSVPrinter(writer, CSVFormat.DEFAULT.withHeader())) {

            // Write headers
            csvPrinter.printRecord(
                    "EXPENSE REPORT",
                    "",
                    "",
                    ""
            );
            csvPrinter.printRecord(
                    "Sales Person: " + salesPerson.getFirstName() + " " + (salesPerson.getLastName() != null ? salesPerson.getLastName() : ""),
                    "Email: " + salesPerson.getEmail(),
                    "",
                    ""
            );
            csvPrinter.printRecord(
                    "Report Period: " + startDate + " to " + endDate,
                    "Generated on: " + LocalDate.now(),
                    "",
                    ""
            );
            csvPrinter.printRecord(); // Empty row

            // Write column headers
            csvPrinter.printRecord(
                    "S.No.",
                    "Expense Date",
                    "Expense Type",
                    "Amount (₹)",
                    "Status",
                    "Remarks"
            );

            // Write data rows
            int serialNumber = 1;
            BigDecimal totalAmount = BigDecimal.ZERO;
            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd-MMM-yyyy");

            for (Expense expense : expenses) {
                csvPrinter.printRecord(
                        serialNumber++,
                        expense.getExpenseDate().format(dateFormatter),
                        expense.getExpenseType() != null ? expense.getExpenseType().name() : "N/A",
                        expense.getAmount() != null ? expense.getAmount().toString() : "0.00",
                        expense.getExpenseStatus() != null ? expense.getExpenseStatus().name() : "N/A",
                        expense.getRemarks() != null ? expense.getRemarks() : ""
                );
                if (expense.getAmount() != null) {
                    totalAmount = totalAmount.add(expense.getAmount());
                }
            }

            // Write summary row
            csvPrinter.printRecord(); // Empty row
            csvPrinter.printRecord(
                    "TOTAL",
                    "",
                    "",
                    totalAmount.toString(),
                    "",
                    ""
            );
            csvPrinter.printRecord(
                    "Total Expenses: " + expenses.size(),
                    "",
                    "",
                    ""
            );

            csvPrinter.flush();
            return byteArrayOutputStream.toByteArray();

        } catch (Exception e) {
            log.error("Error creating CSV printer: {}", e.getMessage(), e);
            throw new RuntimeException("Error generating CSV", e);
        }
    }
}