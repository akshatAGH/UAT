/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.setting;

import com.upheadmanagment.millmitra.entity.settings.dynamic_form.ElementTemplate;
import com.upheadmanagment.millmitra.enums.purchase.form.ElementType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ElementTemplateRepo extends JpaRepository<ElementTemplate, Long> {
    boolean existsByFormNameAndVersionAndElementType(String formName, String version, ElementType elementType);

    List<ElementTemplate> findAllByActive(boolean active);

    List<ElementTemplate> findAllByElementTypeAndActiveTrue(ElementType elementType);

    List<ElementTemplate> findAllByElementTypeOrderByIdDesc(ElementType elementType);
}

