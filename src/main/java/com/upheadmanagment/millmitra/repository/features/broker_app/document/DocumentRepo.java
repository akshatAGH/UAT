package com.upheadmanagment.millmitra.repository.features.broker_app.document;

import com.upheadmanagment.millmitra.entity.features.broker_app.document.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * DocumentRepo - Repository for Document entity.
 *
 * @author AKSHAT GARG
 * @since 06-01-26
 */
@Repository
public interface DocumentRepo extends JpaRepository<Document, Long> {

    List<Document> findAllByDeletedFalse();

    Optional<Document> findByIdAndDeletedFalse(Long id);
}