/*
 * Copyright (c) Uphead Management 2025.  All rights reserved.
 * No part of this code may be reproduced, distributed, or transmitted in any form or by any means,
 * including photocopying, recording, or other electronic or mechanical methods.
 */

package com.upheadmanagment.millmitra.repository.inward;

import com.upheadmanagment.millmitra.entity.settings.dynamic_form.UserAnswers;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserAnswersRepo extends JpaRepository<UserAnswers, Long> {
    List<UserAnswers> findAllByAnswerMappingId(Long answerMappingId);

    List<UserAnswers> findAllByAnswerMappingIdAndElementId(Long answerMappingId, Long elementId);

    List<UserAnswers> findAllByQuestionIdIn(List<Long> questionIds);
}
