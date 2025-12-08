package com.upheadmanagment.millmitra.entity.settings.purchase;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.purchase.ReceiptType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "receipt_information")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptInformation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private ReceiptType receiptType;
    private String companyName;
    private String dispatchFrom;
    private String corpOffice;
    private String fssaiNumber;
    private String gstinUin;
    private String stateName;
    private String stateCode;
    private String email;
    private String paymentSequence;
}