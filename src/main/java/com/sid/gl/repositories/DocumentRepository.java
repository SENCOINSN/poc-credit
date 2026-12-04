package com.sid.gl.repositories;

import com.sid.gl.entities.Document;
import com.sid.gl.entities.DocumentStatus;
import com.sid.gl.entities.DocumentType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByCreditApplicationId(Long creditApplicationId);

    List<Document> findByCreditApplicationIdAndStatus(Long creditApplicationId, DocumentStatus status);

    List<Document> findByCreditApplicationIdAndType(Long creditApplicationId, DocumentType type);

    Optional<Document> findFirstByCreditApplicationIdAndTypeOrderByUploadedAtDesc(
            Long creditApplicationId,
            DocumentType type
    );

    Optional<Document> findFirstByCreditApplicationIdAndChecksumSha256(
            Long creditApplicationId,
            String checksumSha256
    );

    Optional<Document> findByObjectKey(String objectKey);

    Optional<Document> findByChecksumSha256(String checksumSha256);

    List<Document> findByStatus(DocumentStatus status);

    long countByCreditApplicationIdAndStatus(Long creditApplicationId, DocumentStatus status);
}
