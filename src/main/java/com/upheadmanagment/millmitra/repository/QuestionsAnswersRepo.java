package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.QuestionsAnswers;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionsAnswersRepo extends JpaRepository<QuestionsAnswers,Long> {
    List<QuestionsAnswers> findAllByQuestionId(Long questionId);

}
