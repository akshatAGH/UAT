/*
 * Copyright (c) Uphead Management 2024.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Questions;
import com.upheadmanagment.millmitra.entity.QuestionsAnswers;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionsRepo extends JpaRepository<Questions,Long> {
    List<Questions> findAllByParentElementIdAndQuestionsTemplateId(Long parentElementId, Long questionsTemplateId);

    Optional<Questions> findAllByParentElementIdAndQuestionsTemplateIdAndDeletedFalse(Long id, Long id1);
}
