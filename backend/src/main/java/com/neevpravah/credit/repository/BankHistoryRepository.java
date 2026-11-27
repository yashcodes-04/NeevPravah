package com.neevpravah.credit.repository;

import com.neevpravah.credit.model.BankHistoryRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BankHistoryRepository extends JpaRepository<BankHistoryRecord, UUID> {
    List<BankHistoryRecord> findByUserId(UUID userId);
    Optional<BankHistoryRecord> findFirstByUserIdOrderByCreatedAtDesc(UUID userId);
}
