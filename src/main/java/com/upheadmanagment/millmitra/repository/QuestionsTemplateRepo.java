package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.QuestionsTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionsTemplateRepo extends JpaRepository<QuestionsTemplate,Long> {
    boolean existsByTemplateNameAndElementTemplateId(String templateName, Long elementTemplateId);
    List<QuestionsTemplate> findAllByElementTemplateId(Long elementTemplateId);
}
