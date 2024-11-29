package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.QuestionsTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface QuestionsTemplateRepo extends JpaRepository<QuestionsTemplate,Long> {
}
