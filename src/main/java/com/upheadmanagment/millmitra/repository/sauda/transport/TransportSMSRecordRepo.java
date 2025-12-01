/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.transport;

import com.upheadmanagment.millmitra.entity.notification.TransportSMSRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransportSMSRecordRepo extends JpaRepository<TransportSMSRecord, Long> {
    Optional<TransportSMSRecord> findByTransportRequestId(Long transportRequestId);
}
