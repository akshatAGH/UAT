/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.Products;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductBagMappingRepo extends JpaRepository<ProductBagMapping, Long> {
    Optional<ProductBagMapping> findByProductAndBagWeight(Products product, double bagWeight);

    Optional<ProductBagMapping> findByProductAndBagWeightAndInternalBrandFalseAndDeletedFalse(Products product, double bagWeight);

    Optional<ProductBagMapping> findByProductAndBagWeightAndInternalBrandTrueAndDeletedFalse(Products product, double bagWeight);

    List<ProductBagMapping> findAllByInternalBrandFalseAndDeletedFalse();

    List<ProductBagMapping> findAllByInternalBrandTrueAndDeletedFalse();

    ProductBagMapping findByIdAndInternalBrandTrueAndDeletedFalse(Long id);

    Optional<ProductBagMapping> findByProductIdAndBagWeight(Long aLong, Double aDouble);

    Optional<ProductBagMapping> findByCreatedAtBetweenAndProduct_IdAndDeletedFalse(LocalDateTime localDateTime, LocalDateTime now, Long id);

    List<ProductBagMapping> findAllByProductAndDeletedFalse(Products product);

    List<ProductBagMapping> findAllByDeletedFalse();

    Optional<ProductBagMapping> findByIdAndDeletedFalse(Long productId);

    boolean existsByIdAndDeletedFalse(Long id);
}
