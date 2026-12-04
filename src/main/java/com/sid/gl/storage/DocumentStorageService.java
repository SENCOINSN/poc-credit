package com.sid.gl.storage;

import com.sid.gl.config.MinioProperties;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.Document;
import com.sid.gl.entities.DocumentStatus;
import com.sid.gl.entities.DocumentType;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.sync.ResponseTransformer;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

/**
 * Upload / download des pièces jointes d'une demande de crédit vers MinIO (S3).
 * Les bytes sont exploités en mémoire pour les vérifications (intégrité, contrôles métier).
 */
@Service
public class DocumentStorageService {

    private final S3Client s3Client;
    private final MinioProperties properties;

    public DocumentStorageService(S3Client s3Client, MinioProperties properties) {
        this.s3Client = s3Client;
        this.properties = properties;
    }

    /**
     * Stocke le fichier sur MinIO et renseigne les métadonnées + content transient du Document.
     */
    public Document upload(
            CreditApplication application,
            DocumentType type,
            String fileName,
            String mimeType,
            byte[] content
    ) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("Le contenu du fichier est vide");
        }
        ensureBucketExists();

        String objectKey = buildObjectKey(application.getId(), type, fileName);
        String checksum = sha256(content);

        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(properties.bucket())
                .key(objectKey)
                .contentType(mimeType)
                .contentLength((long) content.length)
                .build();

        s3Client.putObject(putRequest, RequestBody.fromBytes(content));

        Document document = Document.builder()
                .creditApplication(application)
                .type(type)
                .status(DocumentStatus.UPLOADED)
                .fileName(fileName)
                .bucket(properties.bucket())
                .objectKey(objectKey)
                .storagePath(objectKey)
                .mimeType(mimeType)
                .sizeBytes((long) content.length)
                .checksumSha256(checksum)
                .content(content)
                .build();

        application.getDocuments().add(document);
        return document;
    }

    /** Télécharge les bytes depuis MinIO et les attache au Document (transient). */
    public byte[] downloadBytes(Document document) {
        requireStorage(document);
        GetObjectRequest getRequest = GetObjectRequest.builder()
                .bucket(document.getBucket())
                .key(document.getObjectKey())
                .build();

        byte[] bytes = s3Client.getObject(getRequest, ResponseTransformer.toBytes()).asByteArray();
        document.setContent(bytes);
        return bytes;
    }

    /** Charge un document avec son contenu prêt pour les vérifications. */
    public DocumentContent loadForVerification(Document document) {
        byte[] bytes = downloadBytes(document);
        verifyChecksum(document, bytes);

        return new DocumentContent(
                document.getId(),
                document.getCreditApplication() != null ? document.getCreditApplication().getId() : null,
                document.getType(),
                document.getFileName(),
                document.getMimeType(),
                document.getChecksumSha256(),
                bytes
        );
    }

    /** Charge tous les documents d'une demande avec leur contenu binaire. */
    public List<DocumentContent> loadAllForVerification(CreditApplication application) {
        return application.getDocuments().stream()
                .filter(Document::hasStorageLocation)
                .map(this::loadForVerification)
                .toList();
    }

    public void deleteObject(Document document) {
        if (!document.hasStorageLocation()) {
            return;
        }
        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(document.getBucket())
                .key(document.getObjectKey())
                .build());
    }

    public void ensureBucketExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(properties.bucket()).build());
        } catch (NoSuchBucketException ex) {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(properties.bucket()).build());
        }
    }

    /** Upload générique (ex. PDF contrat) — retourne la clé objet. */
    public String putObject(String objectKey, String contentType, byte[] content) {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("Contenu vide");
        }
        ensureBucketExists();
        s3Client.putObject(
                PutObjectRequest.builder()
                        .bucket(properties.bucket())
                        .key(objectKey)
                        .contentType(contentType)
                        .contentLength((long) content.length)
                        .build(),
                RequestBody.fromBytes(content)
        );
        return objectKey;
    }

    public byte[] getObjectBytes(String bucket, String objectKey) {
        return s3Client.getObject(
                GetObjectRequest.builder().bucket(bucket).key(objectKey).build(),
                ResponseTransformer.toBytes()
        ).asByteArray();
    }

    public String bucket() {
        return properties.bucket();
    }

    /** Checksum SHA-256 hex du contenu (idempotence upload). */
    public String checksumSha256(byte[] content) {
        return sha256(content);
    }

    /** True si l'objet existe déjà sur MinIO. */
    public boolean objectExists(String bucket, String objectKey) {
        if (bucket == null || bucket.isBlank() || objectKey == null || objectKey.isBlank()) {
            return false;
        }
        try {
            s3Client.headObject(HeadObjectRequest.builder().bucket(bucket).key(objectKey).build());
            return true;
        } catch (NoSuchKeyException ex) {
            return false;
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                return false;
            }
            throw ex;
        }
    }

    public boolean objectExists(Document document) {
        return document != null
                && document.hasStorageLocation()
                && objectExists(document.getBucket(), document.getObjectKey());
    }

    public String buildContractObjectKey(Long applicationId, String fileName) {
        String safeName = fileName == null ? "contrat.pdf" : fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        String appPart = applicationId != null ? applicationId.toString() : "draft";
        return "applications/%s/CONTRACT/%s-%s".formatted(appPart, UUID.randomUUID(), safeName);
    }

    private void verifyChecksum(Document document, byte[] bytes) {
        if (document.getChecksumSha256() == null || document.getChecksumSha256().isBlank()) {
            return;
        }
        String actual = sha256(bytes);
        if (!document.getChecksumSha256().equalsIgnoreCase(actual)) {
            throw new IllegalStateException(
                    "Checksum invalide pour le document " + document.getId()
                            + " (attendu=" + document.getChecksumSha256()
                            + ", calculé=" + actual + ")"
            );
        }
    }

    private void requireStorage(Document document) {
        if (!document.hasStorageLocation()) {
            throw new IllegalStateException(
                    "Document sans localisation MinIO (bucket/objectKey manquants): id=" + document.getId()
            );
        }
    }

    private String buildObjectKey(Long applicationId, DocumentType type, String fileName) {
        String safeName = fileName == null ? "file" : fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        String appPart = applicationId != null ? applicationId.toString() : "draft";
        return "applications/%s/%s/%s-%s".formatted(
                appPart,
                type.name(),
                UUID.randomUUID(),
                safeName
        );
    }

    private String sha256(byte[] content) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 non disponible", e);
        }
    }

}
