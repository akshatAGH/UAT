package com.upheadmanagment.millmitra.entity.features.broker_app.order;

import com.upheadmanagment.millmitra.entity.BaseEntity;
import com.upheadmanagment.millmitra.enums.features.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.Id;

import java.math.BigDecimal;
import java.time.LocalDate;

@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
@Entity
@Table
public class Payment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long orderId;
    private Long invoiceId;
    private LocalDate paymentDate;
    private BigDecimal paymentAmount;
    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus;
}
