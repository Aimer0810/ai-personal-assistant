package com.aiassistant.rag;

import com.aiassistant.entity.KnowledgeDocument;
import com.aiassistant.repository.KnowledgeDocumentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class KnowledgeService {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);

    private final KnowledgeDocumentRepository documents;
    private final KnowledgeChunkStore chunks;
    private final TextExtractor extractor;
    private final DocumentSplitter splitter;
    private final EmbeddingService embedding;
    private final long maxUploadBytes;
    private final int topK;

    public KnowledgeService(KnowledgeDocumentRepository documents,
                            KnowledgeChunkStore chunks,
                            TextExtractor extractor,
                            DocumentSplitter splitter,
                            EmbeddingService embedding,
                            @Value("${knowledge.max-upload-mb:20}") int maxMb,
                            @Value("${knowledge.retrieve-top-k:5}") int topK) {
        this.documents = documents;
        this.chunks = chunks;
        this.extractor = extractor;
        this.splitter = splitter;
        this.embedding = embedding;
        this.maxUploadBytes = maxMb * 1024L * 1024L;
        this.topK = topK;
    }

    /** 同步创建文档记录，异步索引（避免长时间阻塞 HTTP） */
    public KnowledgeDocument uploadAndIndex(Long userId, MultipartFile file) throws Exception {
        if (!embedding.isEnabled()) {
            throw new IllegalStateException("Embedding 服务未配置，无法构建知识库");
        }
        if (file.isEmpty()) throw new IllegalArgumentException("文件为空");
        if (file.getSize() > maxUploadBytes) {
            throw new IllegalArgumentException("文件超过 " + (maxUploadBytes / 1024 / 1024) + "MB 限制");
        }
        String filename = file.getOriginalFilename();
        String type = TextExtractor.inferType(filename);
        if (!List.of("txt", "md", "markdown", "pdf").contains(type)) {
            throw new IllegalArgumentException("仅支持 txt / md / pdf 格式");
        }

        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setUserId(userId);
        doc.setFilename(filename);
        doc.setFileType(type);
        doc.setFileSize(file.getSize());
        doc.setStatus("processing");
        documents.save(doc);

        byte[] bytes = file.getBytes();
        indexAsync(doc.getId(), userId, type, bytes);
        return doc;
    }

    @Async
    public void indexAsync(Long documentId, Long userId, String type, byte[] bytes) {
        try {
            String text = extractor.extract(type, bytes);
            List<String> parts = splitter.split(text);
            if (parts.isEmpty()) {
                markFailed(documentId, "文档没有可索引的文本");
                return;
            }
            log.info("开始为 document={} 生成 {} 个 chunk 的 embedding", documentId, parts.size());
            List<float[]> vectors = embedding.embedBatch(parts);
            chunks.insertChunks(documentId, userId, parts, vectors);
            markReady(documentId, parts.size());
            log.info("document={} 索引完成 ({} chunks)", documentId, parts.size());
        } catch (Exception e) {
            log.error("索引失败 document={}: {}", documentId, e.getMessage(), e);
            markFailed(documentId, e.getMessage());
        }
    }

    @Transactional
    public void markReady(Long documentId, int chunkCount) {
        documents.findById(documentId).ifPresent(d -> {
            d.setStatus("ready");
            d.setChunkCount(chunkCount);
            documents.save(d);
        });
    }

    @Transactional
    public void markFailed(Long documentId, String msg) {
        documents.findById(documentId).ifPresent(d -> {
            d.setStatus("failed");
            d.setErrorMessage(msg == null ? "未知错误" : msg.substring(0, Math.min(msg.length(), 1000)));
            documents.save(d);
        });
    }

    public List<KnowledgeDocument> listDocuments(Long userId) {
        return documents.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public boolean deleteDocument(Long userId, Long documentId) {
        return documents.findByIdAndUserId(documentId, userId).map(d -> {
            chunks.deleteByDocumentId(documentId);
            documents.delete(d);
            return true;
        }).orElse(false);
    }

    /** 用户问句 → 检索 top-k */
    public List<KnowledgeChunkStore.Hit> retrieve(Long userId, String query, int k) {
        if (!embedding.isEnabled()) return List.of();
        if (query == null || query.isBlank()) return List.of();
        try {
            float[] qv = embedding.embedOne(query);
            return chunks.searchTopK(userId, qv, k > 0 ? k : topK);
        } catch (Exception e) {
            log.warn("知识库检索失败 userId={}: {}", userId, e.getMessage());
            return List.of();
        }
    }

    public int defaultTopK() { return topK; }
}
