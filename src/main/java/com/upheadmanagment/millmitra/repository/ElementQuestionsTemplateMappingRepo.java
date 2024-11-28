package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ElementQuestionsTemplateMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ElementQuestionsTemplateMappingRepo extends JpaRepository<ElementQuestionsTemplateMapping,Long> {
}
