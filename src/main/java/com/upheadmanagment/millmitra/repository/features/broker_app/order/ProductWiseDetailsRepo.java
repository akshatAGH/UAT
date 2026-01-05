/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.features.broker_app.order;

import com.upheadmanagment.millmitra.entity.features.broker_app.order.ProductWiseDetails;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * ProductWiseDetailsRepo
 *
 * @author SUNIT MAL
 * @since 05-01-26
 */
public interface ProductWiseDetailsRepo extends JpaRepository<ProductWiseDetails, Long> {
}
