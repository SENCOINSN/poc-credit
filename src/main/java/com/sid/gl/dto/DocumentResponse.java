package com.sid.gl.dto;

import com.sid.gl.entities.Document;
import com.sid.gl.entities.DocumentStatus;
import com.sid.gl.entities.DocumentType;
import java.time.LocalDateTime;

public record DocumentResponse(
        Long id,
        Long creditApplicationId,
        DocumentType type,
        DocumentStatus status,
        String fileName,
        String mimeType,
        Long sizeBytes,
        String checksumSha256,
        LocalDateTime uploadedAt,
        LocalDateTime validatedAt
) {
    public static DocumentResponse from(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getCreditApplication() != null ? document.getCreditApplication().getId() : null,
                document.getType(),
                document.getStatus(),
                document.getFileName(),
                document.getMimeType(),
                document.getSizeBytes(),
                document.getChecksumSha256(),
                document.getUploadedAt(),
                document.getValidatedAt()
        );
    }
}
