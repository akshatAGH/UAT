/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Products;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductsRepo extends JpaRepository<Products, Long> {
    List<Products> findAllByDeletedFalse();

    List<Products> findAllByInternalBrandTrueAndDeletedFalse();

    List<Products> findAllByInternalBrandFalseAndDeletedFalse();

    Optional<Products> findByIdAndDeletedFalse(Long id);

    Optional<Products> findByIdAndInternalBrandTrueAndDeletedFalse(Long id);

    Optional<Products> findByProductNameIgnoreCaseAndDeletedTrue(String productName);
}
