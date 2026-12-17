package com.aiassistant.controller;

import com.aiassistant.entity.KnowledgeDocument;
import com.aiassistant.rag.KnowledgeService;
import com.aiassistant.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/kb")
public class KnowledgeController {
    private final KnowledgeService knowledge;
    private final CurrentUser currentUser;

    public KnowledgeController(KnowledgeService knowledge, CurrentUser currentUser) {
        this.knowledge = knowledge;
        this.currentUser = currentUser;
    }

    @PostMapping("/upload")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file) {
        try {
            KnowledgeDocument doc = knowledge.uploadAndIndex(currentUser.requireId(), file);
            return ResponseEntity.ok(toDto(doc));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "上传失败: " + e.getMessage()));
        }
    }

    @GetMapping("/documents")
    public List<Map<String, Object>> list() {
        return knowledge.listDocuments(currentUser.requireId()).stream().map(this::toDto).toList();
    }

    @DeleteMapping("/documents/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        boolean ok = knowledge.deleteDocument(currentUser.requireId(), id);
        return ok ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }

    @GetMapping("/search")
    public List<Map<String, Object>> search(@RequestParam String q,
                                            @RequestParam(defaultValue = "5") int k) {
        return knowledge.retrieve(currentUser.requireId(), q, k).stream().map(h -> Map.<String, Object>of(
                "documentId", h.documentId(),
                "filename", h.filename(),
                "seq", h.seq(),
                "content", h.content(),
                "score", Math.round(h.score() * 1000) / 1000.0
        )).toList();
    }

    private Map<String, Object> toDto(KnowledgeDocument d) {
        return Map.of(
                "id", d.getId(),
                "filename", d.getFilename(),
                "fileType", d.getFileType(),
                "fileSize", d.getFileSize(),
                "chunkCount", d.getChunkCount(),
                "status", d.getStatus(),
                "errorMessage", d.getErrorMessage() == null ? "" : d.getErrorMessage(),
                "createdAt", d.getCreatedAt().toString()
        );
    }
}
