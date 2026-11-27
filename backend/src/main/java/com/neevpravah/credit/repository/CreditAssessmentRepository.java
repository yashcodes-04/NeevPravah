package com.neevpravah.credit.repository;

import com.neevpravah.credit.model.CreditAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface CreditAssessmentRepository extends JpaRepository<CreditAssessment, UUID> {
    Optional<CreditAssessment> findFirstByUserIdOrderByCreatedAtDesc(UUID userId);
}
