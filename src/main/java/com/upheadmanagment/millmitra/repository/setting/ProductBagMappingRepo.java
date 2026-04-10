/*
 * Copyright (c) Uphead Management 2026.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.setting;

import com.upheadmanagment.millmitra.entity.settings.ProductBagMapping;
import com.upheadmanagment.millmitra.entity.settings.Products;
import com.upheadmanagment.millmitra.repository.helper.ProductIdWithBagSize;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductBagMappingRepo extends JpaRepository<ProductBagMapping, Long> {
    Optional<ProductBagMapping> findByProductAndBagWeight(Products product, Double bagWeight);

    List<ProductBagMapping> findAllByInternalBrandFalseAndDeletedFalse();

    List<ProductBagMapping> findAllByInternalBrandTrueAndDeletedFalse();

    List<ProductBagMapping> findAllByProductAndDeletedFalse(Products product);

    List<ProductBagMapping> findAllByDeletedFalse();

    Optional<ProductBagMapping> findByIdAndDeletedFalse(Long productId);

    @Query(value = "SELECT DISTINCT p FROM ProductBagMapping p WHERE p.id IN :ids AND p.deleted = false")
    List<ProductBagMapping> findAllByIdsAndDeletedFalse(List<Long> ids);

    @Query("""
                SELECT new com.upheadmanagment.millmitra.repository.helper.ProductIdWithBagSize(pbm.id, pbm.bagWeight)
                FROM ProductBagMapping pbm
                WHERE LOWER(pbm.product.productName) LIKE LOWER(CONCAT('%', :productNamePart, '%'))
            """)
    List<ProductIdWithBagSize> findProductBagMappingIdsByProductNameContaining(
            @Param("productNamePart") String productNamePart
    );

    List<ProductBagMapping> findAllByIdIn(Collection<Long> ids);

    /**
     * Finds a ProductBagMapping for the given product where bagWeight is NULL (loose / unweighted product).
     */
    Optional<ProductBagMapping> findByProductAndBagWeightIsNull(Products product);

    /**
     * Checks whether another ProductBagMapping (different id) already carries the same subCategoriseName.
     * Used to prevent duplicate SKU name collisions during update.
     */
    boolean existsBySubCategoriseNameAndIdNotAndDeletedFalse(String subCategoriseName, Long id);
}
