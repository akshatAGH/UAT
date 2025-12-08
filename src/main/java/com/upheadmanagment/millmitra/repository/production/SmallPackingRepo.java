/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.production;

import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.production.SmallPacking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SmallPackingRepo extends JpaRepository<SmallPacking, Long> {
    Optional<SmallPacking> findByIdAndDeletedFalse(Long id);

    List<SmallPacking> findByProductOrderByCreatedAtDesc(ProductBagMapping product);

    Optional<SmallPacking> findByProductAndShiftIdAndDeletedFalse(ProductBagMapping product, String shiftId);

    List<SmallPacking> findAllByShiftIdAndDeletedFalse(String shiftId);
}
