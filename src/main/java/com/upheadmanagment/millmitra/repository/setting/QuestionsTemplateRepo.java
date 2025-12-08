/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.setting;

import com.upheadmanagment.millmitra.entity.settings.dynamic_form.QuestionsTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionsTemplateRepo extends JpaRepository<QuestionsTemplate, Long> {
    boolean existsByTemplateNameAndElementTemplateId(String templateName, Long elementTemplateId);

    List<QuestionsTemplate> findAllByElementTemplateId(Long elementTemplateId);
}
