package com.upheadmanagment.millmitra.repository;

import com.upheadmanagment.millmitra.entity.ElementTemplate;
import com.upheadmanagment.millmitra.enums.ElementType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ElementTemplateRepo extends JpaRepository<ElementTemplate,Long> {
    boolean existsByFormNameAndVersionAndElementTypeAndGrainType(String formName, String version, ElementType elementType, String grainType);
}

