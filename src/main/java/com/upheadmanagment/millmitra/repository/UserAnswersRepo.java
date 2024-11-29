package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.UserAnswers;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserAnswersRepo extends JpaRepository<UserAnswers,Long> {
}
