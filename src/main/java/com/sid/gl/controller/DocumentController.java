package com.sid.gl.controller;

import com.sid.gl.LoanApiPath;
import com.sid.gl.dto.DocumentResponse;
import com.sid.gl.entities.Document;
import com.sid.gl.entities.DocumentType;
import com.sid.gl.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping
@Tag(name = "Documents", description = "Upload / consultation des justificatifs (MinIO) — clé = reference métier")
/*@SecurityRequirement(name = OpenApiConfig.OAUTH2_SCHEME)
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)*/
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @Operation(
            summary = "Uploader une liste de justificatifs",
            description = """
                    multipart/form-data :
                    - files : liste de fichiers (même ordre que types)
                    - types : liste de DocumentType (CIN, PASSPORT, …) alignée 1:1 avec files
                    Formats acceptés: pdf, png, jpeg, jpg
                    """
    )
    @PostMapping(value = LoanApiPath.DOCUMENTS, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<DocumentResponse>> uploadBatch(
            @Parameter(description = "Reference métier") @PathVariable String reference,
            @RequestParam("types") List<DocumentType> types,
            @RequestPart("files") List<MultipartFile> files
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentService.uploadBatch(reference, types, files));
    }

    @Operation(summary = "Lister les documents d'une demande")
    @GetMapping(LoanApiPath.DOCUMENTS)
    public ResponseEntity<List<DocumentResponse>> list(
            @PathVariable String reference
    ) {
        return ResponseEntity.ok(documentService.list(reference));
    }

    @Operation(summary = "Détail métadonnées d'un document")
    @GetMapping(LoanApiPath.DOCUMENT_BY_ID)
    public ResponseEntity<DocumentResponse> get(
            @PathVariable String reference,
            @PathVariable Long documentId
    ) {
        return ResponseEntity.ok(documentService.get(reference, documentId));
    }

    @Operation(summary = "Télécharger le contenu binaire d'un document")
    @GetMapping(LoanApiPath.DOCUMENT_DOWNLOAD)
    public ResponseEntity<byte[]> download(
            @PathVariable String reference,
            @PathVariable Long documentId
    ) {
        Document document = documentService.download(reference, documentId);
        MediaType mediaType = document.getMimeType() != null
                ? MediaType.parseMediaType(document.getMimeType())
                : MediaType.APPLICATION_OCTET_STREAM;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + document.getFileName() + "\"")
                .contentType(mediaType)
                .body(document.getContent());
    }

    @Operation(summary = "Supprimer un document")
    @DeleteMapping(LoanApiPath.DOCUMENT_BY_ID)
    public ResponseEntity<Void> delete(
            @PathVariable String reference,
            @PathVariable Long documentId
    ) {
        documentService.delete(reference, documentId);
        return ResponseEntity.noContent().build();
    }
}
