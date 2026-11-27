package com.neevpravah.credit.repository;

import com.neevpravah.credit.model.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findByUserIdOrderByCreatedAtDesc(UUID userId);
    List<Document> findByUserIdAndDocumentType(UUID userId, String documentType);
}
