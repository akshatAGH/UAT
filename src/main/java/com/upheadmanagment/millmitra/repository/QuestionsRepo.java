package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Questions;
import com.upheadmanagment.millmitra.entity.QuestionsAnswers;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionsRepo extends JpaRepository<Questions,Long> {
    List<Questions> findAllByParentElementIdAndQuestionsTemplateId(Long parentElementId, Long questionsTemplateId);
}
