package com.neevpravah.credit.repository;

import com.neevpravah.credit.model.FixedDepositRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface FixedDepositRepository extends JpaRepository<FixedDepositRecord, UUID> {
    List<FixedDepositRecord> findByUserId(UUID userId);
    List<FixedDepositRecord> findByUserIdAndActiveTrue(UUID userId);
}
