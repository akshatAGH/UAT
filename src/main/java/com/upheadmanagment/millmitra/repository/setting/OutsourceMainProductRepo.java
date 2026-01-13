/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.setting;

import com.upheadmanagment.millmitra.entity.settings.OutsourceMainProduct;
import com.upheadmanagment.millmitra.entity.settings.Products;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OutsourceMainProductRepo extends JpaRepository<OutsourceMainProduct, Long> {
    Optional<OutsourceMainProduct> findByProductAndBagWeight(Products product, double bagWeight);

    List<OutsourceMainProduct> findAllByDeletedFalse();

    Optional<OutsourceMainProduct> findByIdAndDeletedFalse(Long id);

    List<OutsourceMainProduct> findAllByProductAndDeletedFalse(Products product);
}
