package com.feedbacker.feedback.objection.out.persistence;

import com.feedbacker.feedback.objection.domain.Objection;
import com.feedbacker.feedback.objection.domain.ObjectionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ObjectionRepository extends JpaRepository<Objection, UUID> {

    Optional<Objection> findByFeedbackId(UUID feedbackId);

    boolean existsByFeedbackId(UUID feedbackId);

    Page<Objection> findAllByStatus(ObjectionStatus status, Pageable pageable);
}
