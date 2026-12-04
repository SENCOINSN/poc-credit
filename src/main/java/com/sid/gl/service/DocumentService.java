package com.sid.gl.service;

import com.sid.gl.dto.DocumentResponse;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.Document;
import com.sid.gl.entities.DocumentType;
import com.sid.gl.repositories.DocumentRepository;
import com.sid.gl.security.ConnectedUserProvider;
import com.sid.gl.security.SecurityUtils;
import com.sid.gl.storage.DocumentStorageService;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpeg", "jpg");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg"
    );

    private final CreditApplicationLookup lookup;
    private final DocumentRepository documentRepository;
    private final DocumentStorageService documentStorageService;
    private final ConnectedUserProvider connectedUserProvider;

    public DocumentService(
            CreditApplicationLookup lookup,
            DocumentRepository documentRepository,
            DocumentStorageService documentStorageService,
            ConnectedUserProvider connectedUserProvider
    ) {
        this.lookup = lookup;
        this.documentRepository = documentRepository;
        this.documentStorageService = documentStorageService;
        this.connectedUserProvider = connectedUserProvider;
    }

    /**
     * Upload groupé : chaque fichier a un type à la même position dans {@code types}.
     */
    @Transactional
    public List<DocumentResponse> uploadBatch(
            String reference,
            List<DocumentType> types,
            List<MultipartFile> files
    ) {
        if (files == null || files.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Au moins un fichier est requis");
        }
        if (types == null || types.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "types documents requis");
        }
        if (types.size() != files.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le nombre de types (" + types.size() + ") doit égaler le nombre de fichiers (" + files.size() + ")"
            );
        }

        CreditApplication application = requireAccessibleApplication(reference);
        // Brouillon : upload partiel autorisé. Sinon, couverture des types obligatoires
        // = docs déjà stockés + types de ce batch (sans écraser les anciens).
        if (application.getStatus() != CreditStatus.DRAFT) {
            validateRequiredCoverage(application, types);
        }

        List<DocumentResponse> saved = new ArrayList<>(files.size());
        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            DocumentType type = types.get(i);
            saved.add(storeOne(application, type, file));
        }
        return saved;
    }

    @Transactional
    public DocumentResponse upload(String reference, DocumentType type, MultipartFile file) {
        CreditApplication application = requireAccessibleApplication(reference);
        return storeOne(application, type, file);
    }

    private DocumentResponse storeOne(
            CreditApplication application,
            DocumentType type,
            MultipartFile file
    ) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fichier requis");
        }
        if (type == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "type document requis");
        }
        validateFileType(file);

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de lire le fichier");
        }

        String checksum = documentStorageService.checksumSha256(content);

        // Même contenu déjà présent sur ce dossier → ne pas re-uploader MinIO
        Optional<Document> sameContent = documentRepository
                .findFirstByCreditApplicationIdAndChecksumSha256(application.getId(), checksum);
        if (sameContent.isPresent() && documentStorageService.objectExists(sameContent.get())) {
            log.info(
                    "Document déjà sur MinIO (checksum), skip upload — ref={} type={} docId={}",
                    application.getReference(),
                    type,
                    sameContent.get().getId()
            );
            return DocumentResponse.from(sameContent.get());
        }

        // Même type déjà uploadé → conserver l'ancien, pas de nouvel objet MinIO
        Optional<Document> sameType = documentRepository
                .findFirstByCreditApplicationIdAndTypeOrderByUploadedAtDesc(application.getId(), type);
        if (sameType.isPresent() && documentStorageService.objectExists(sameType.get())) {
            log.info(
                    "Document type {} déjà présent, conservation — ref={} docId={}",
                    type,
                    application.getReference(),
                    sameType.get().getId()
            );
            return DocumentResponse.from(sameType.get());
        }

        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document";
        String contentType = normalizeContentType(file.getContentType(), fileName);

        Document document = documentStorageService.upload(
                application,
                type,
                fileName,
                contentType,
                content
        );
        document = documentRepository.save(document);
        return DocumentResponse.from(document);
    }

    /**
     * Accepte uniquement pdf, png, jpeg, jpg (extension + Content-Type).
     */
    private void validateFileType(MultipartFile file) {
        String extension = extractExtension(file.getOriginalFilename());
        if (extension == null || !ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Type de fichier non autorisé. Formats acceptés: pdf, png, jpeg, jpg"
            );
        }

        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()) {
            String normalized = contentType.toLowerCase(Locale.ROOT).trim();
            if ("image/jpg".equals(normalized)) {
                normalized = "image/jpeg";
            }
            if (!ALLOWED_CONTENT_TYPES.contains(normalized)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Content-Type non autorisé (" + contentType + "). Formats acceptés: pdf, png, jpeg, jpg"
                );
            }
        }
    }

    private String normalizeContentType(String contentType, String fileName) {
        if (contentType != null && !contentType.isBlank()) {
            String normalized = contentType.toLowerCase(Locale.ROOT).trim();
            if ("image/jpg".equals(normalized)) {
                return "image/jpeg";
            }
            return normalized;
        }
        String extension = extractExtension(fileName);
        if (extension == null) {
            return "application/octet-stream";
        }
        return switch (extension) {
            case "pdf" -> "application/pdf";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            default -> "application/octet-stream";
        };
    }

    private String extractExtension(String fileName) {
        if (fileName == null || fileName.isBlank() || !fileName.contains(".")) {
            return null;
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT).trim();
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> list(String reference) {
        CreditApplication application = requireAccessibleApplication(reference);
        return documentRepository.findByCreditApplicationId(application.getId()).stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse get(String reference, Long documentId) {
        Document document = requireDocument(reference, documentId);
        return DocumentResponse.from(document);
    }

    @Transactional(readOnly = true)
    public Document download(String reference, Long documentId) {
        Document document = requireDocument(reference, documentId);
        documentStorageService.downloadBytes(document);
        return document;
    }

    @Transactional
    public void delete(String reference, Long documentId) {
        Document document = requireDocument(reference, documentId);
        if (SecurityUtils.isClientOnly()) {
            assertClientOwns(document.getCreditApplication());
        }
        documentStorageService.deleteObject(document);
        documentRepository.delete(document);
    }

    private Document requireDocument(String reference, Long documentId) {
        CreditApplication application = requireAccessibleApplication(reference);
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document introuvable"));
        if (!application.getId().equals(document.getCreditApplication().getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document non lié à cette demande");
        }
        return document;
    }

    private CreditApplication requireAccessibleApplication(String reference) {
        CreditApplication application = lookup.requireByReferenceWithDetails(reference);

        if (SecurityUtils.isClientOnly()) {
            assertClientOwns(application);
        }
        return application;
    }

    private void assertClientOwns(CreditApplication application) {
        String email = connectedUserProvider.current()
                .map(u -> u.email())
                .orElse(null);
        if (email == null || application.getClient() == null
                || application.getClient().getEmail() == null
                || !email.equalsIgnoreCase(application.getClient().getEmail())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé à cette demande");
        }
    }

    /**
     * Couverture des types obligatoires = docs déjà en base + types de ce batch.
     * Permet un upload incrémental sans écraser les pièces déjà présentes.
     */
    private void validateRequiredCoverage(CreditApplication application, List<DocumentType> incomingTypes) {
        Set<DocumentType> covered = EnumSet.noneOf(DocumentType.class);
        documentRepository.findByCreditApplicationId(application.getId())
                .forEach(doc -> {
                    if (doc.getType() != null) {
                        covered.add(doc.getType());
                    }
                });
        if (incomingTypes != null) {
            incomingTypes.stream().filter(t -> t != null).forEach(covered::add);
        }

        Set<DocumentType> missing = new HashSet<>();
        for (DocumentType type : DocumentType.values()) {
            if (type.isRequired() && !covered.contains(type)) {
                missing.add(type);
            }
        }
        if (!missing.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Documents obligatoires manquants: " + missing
            );
        }
    }
}
