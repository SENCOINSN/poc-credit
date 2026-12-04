package com.sid.gl.storage;

import com.sid.gl.entities.DocumentType;

/**
 * Contenu binaire d'un document prêt pour les contrôles / vérifications métier.
 */
public record DocumentContent(
        Long documentId,
        Long creditApplicationId,
        DocumentType type,
        String fileName,
        String mimeType,
        String checksumSha256,
        byte[] bytes
) {
    public int size() {
        return bytes == null ? 0 : bytes.length;
    }
}
