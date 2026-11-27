package com.neevpravah.credit.repository;

import com.neevpravah.credit.model.NomineeProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface NomineeRepository extends JpaRepository<NomineeProfile, UUID> {
    List<NomineeProfile> findByUserId(UUID userId);
}
