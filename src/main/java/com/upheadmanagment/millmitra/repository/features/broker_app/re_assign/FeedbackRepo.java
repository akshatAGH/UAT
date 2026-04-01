package com.upheadmanagment.millmitra.repository.features.broker_app.re_assign;

import com.upheadmanagment.millmitra.entity.features.broker_app.re_assign.Feedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FeedbackRepo extends JpaRepository<Feedback, Long> {
    Optional<Feedback> findByIdAndDeletedFalse(Long id);

    Optional<Feedback> findByVisit_IdAndDeletedFalse(Long visitId);

    Page<Feedback> findAllByDeletedFalse(Pageable pageable);
}
