package com.sid.gl.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Pièce jointe d'une demande de crédit.
 * Le fichier binaire est stocké sur MinIO/S3 ; seules les métadonnées sont en base.
 * Le champ {@link #content} (transient) porte les bytes chargés pour les vérifications.
 */
@Entity
@Table(name = "documents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "credit_application_id", nullable = false)
    private CreditApplication creditApplication;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private DocumentType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private DocumentStatus status = DocumentStatus.UPLOADED;

    @Column(nullable = false, length = 255)
    private String fileName;

    /** Bucket MinIO/S3 (ex. credit-documents). */
    @Column(length = 100)
    private String bucket;

    /** Clé objet MinIO/S3 (ex. applications/42/CIN/uuid-cin.pdf). */
    @Column(length = 500)
    private String objectKey;

    /** Chemin logique legacy / affichage (souvent égal à objectKey). */
    @Column(length = 500)
    private String storagePath;

    @Column(length = 100)
    private String mimeType;

    /** Taille du fichier en octets. */
    private Long sizeBytes;

    /** Empreinte SHA-256 du contenu pour intégrité / anti-fraude. */
    @Column(length = 64)
    private String checksumSha256;

    @Column(nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    private LocalDateTime validatedAt;

    @Column(length = 500)
    private String rejectionComment;

    /**
     * Contenu binaire chargé depuis MinIO pour les contrôles métier.
     * Non persisté en base — uniquement en mémoire pendant upload / vérification.
     */
    @Transient
    private byte[] content;

    @PrePersist
    void onCreate() {
        if (uploadedAt == null) {
            uploadedAt = LocalDateTime.now();
        }
        if (status == null) {
            status = DocumentStatus.UPLOADED;
        }
        if (storagePath == null && objectKey != null) {
            storagePath = objectKey;
        }
    }

    public boolean hasStorageLocation() {
        return bucket != null && !bucket.isBlank()
                && objectKey != null && !objectKey.isBlank();
    }
}
