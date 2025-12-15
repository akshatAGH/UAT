/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.entity.notification;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table
@DynamicUpdate
public class WhatsAppApiLog {
    String type;
    @Column(columnDefinition = "LONGTEXT")
    String requestUrl;
    String requestMethod;
    @Column(columnDefinition = "LONGTEXT")
    String requestHeader;
    @Column(columnDefinition = "LONGTEXT")
    String requestBody;
    @Column(columnDefinition = "LONGTEXT")
    String responseHeader;
    @Column(columnDefinition = "LONGTEXT")
    String responseBody;
    String responseCode;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @CreationTimestamp
    private LocalDateTime createAt;
    @UpdateTimestamp
    private LocalDateTime updateAt;

}
