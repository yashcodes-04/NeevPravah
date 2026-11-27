package com.neevpravah.credit.controller;

import com.neevpravah.auth.model.User;
import com.neevpravah.auth.repository.UserRepository;
import com.neevpravah.auth.security.FirebasePrincipal;
import com.neevpravah.credit.dto.DocumentResponse;
import com.neevpravah.credit.model.Document;
import com.neevpravah.credit.repository.DocumentRepository;
import com.neevpravah.credit.service.DocumentVerificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentVerificationService verificationService;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;

    public DocumentController(
            DocumentVerificationService verificationService,
            DocumentRepository documentRepository,
            UserRepository userRepository
    ) {
        this.verificationService = verificationService;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
    }

    /**
     * Upload financial document (FD receipt, bank statement, or nominee KYC)
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponse> uploadDocument(
            @AuthenticationPrincipal FirebasePrincipal principal,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "documentType", defaultValue = "FD_RECEIPT") String documentType,
            @RequestParam Map<String, String> allParams
    ) {
        Document doc = verificationService.uploadAndProcess(principal.uid(), file, documentType, allParams);
        return ResponseEntity.ok(toResponse(doc));
    }

    /**
     * Get list of user's uploaded documents with verification status
     */
    @GetMapping
    public ResponseEntity<List<DocumentResponse>> getMyDocuments(
            @AuthenticationPrincipal FirebasePrincipal principal
    ) {
        User user = userRepository.findByFirebaseUid(principal.uid())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));

        List<DocumentResponse> list = documentRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toResponse)
                .toList();

        return ResponseEntity.ok(list);
    }

    private DocumentResponse toResponse(Document doc) {
        return new DocumentResponse(
                doc.getId(),
                doc.getDocumentType(),
                doc.getFileName(),
                doc.getFileUrl(),
                doc.getVerificationStatus(),
                doc.getRejectionReason(),
                doc.getExtractedMetadata(),
                doc.getCreatedAt()
        );
    }
}
