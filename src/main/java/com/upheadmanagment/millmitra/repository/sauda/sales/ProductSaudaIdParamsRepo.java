/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.sauda.sales;

import com.upheadmanagment.millmitra.entity.settings.sales.ProductSaudaIdParams;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductSaudaIdParamsRepo extends JpaRepository<ProductSaudaIdParams, Long> {
    List<ProductSaudaIdParams> findAllByDeletedFalse();
}
