package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.QuestionsAnswers;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QuestionsAnswersRepo extends JpaRepository<QuestionsAnswers,Long> {

}
