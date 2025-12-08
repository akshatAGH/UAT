/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.sales;

import com.upheadmanagment.millmitra.entity.sauda.sales.DirectSaudaProductLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DirectSaudaProductLogRepo extends JpaRepository<DirectSaudaProductLog, Long> {
    Optional<DirectSaudaProductLog> findByDirectSaudaProductId(Long directSaudaProductId);
}
