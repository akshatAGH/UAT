/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ElementTemplate;
import com.upheadmanagment.millmitra.enums.ElementType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ElementTemplateRepo extends JpaRepository<ElementTemplate,Long> {
    boolean existsByFormNameAndVersionAndElementType(String formName, String version, ElementType elementType);
    List<ElementTemplate> findAllByActiveAndDeletedFalse(boolean active);
    List<ElementTemplate> findAllByElementTypeAndActiveTrueAndDeletedFalse(ElementType elementType);
    List<ElementTemplate> findAllByElementTypeOrderByIdDesc(ElementType elementType);

    Optional<ElementTemplate> findByIdAndDeletedFalse(Long elementTemplateId);

    List<ElementTemplate> findAllByDeletedFalse();
}

