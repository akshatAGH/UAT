package com.upheadmanagment.millmitra.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "receipt_information")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptInformation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String receiptNumber;
    private String date;   // or LocalDate if you want
    private String customerName;
    private String millName;
    private String product;
    private Double quantity;
    private Double pricePerUnit;
    private Double totalAmount;
    private String paymentMode;
    private String receivedBy;
}
