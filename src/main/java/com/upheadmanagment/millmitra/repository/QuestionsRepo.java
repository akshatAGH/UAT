package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.Questions;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QuestionsRepo extends JpaRepository<Questions,Long> {
}
