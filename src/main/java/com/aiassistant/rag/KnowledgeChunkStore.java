package com.aiassistant.rag;

import com.pgvector.PGvector;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Manages kb_chunks directly through JdbcTemplate because JPA does not natively
 * support the pgvector column type.
 */
@Repository
public class KnowledgeChunkStore {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeChunkStore.class);

    private final JdbcTemplate jdbc;
    private final int dimensions;
    private boolean vectorAvailable = true;

    public KnowledgeChunkStore(JdbcTemplate jdbc,
                               @Value("${embedding.provider.dimensions}") int dimensions) {
        this.jdbc = jdbc;
        this.dimensions = dimensions;
    }

    @PostConstruct
    public void initSchema() {
        if (isH2Database()) {
            vectorAvailable = false;
            log.warn("H2 database detected; pgvector schema initialization skipped, RAG vector search is disabled.");
            return;
        }

        try {
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS vector");
            jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS kb_chunks (
                        id          BIGSERIAL PRIMARY KEY,
                        document_id BIGINT NOT NULL,
                        user_id     BIGINT NOT NULL,
                        seq         INTEGER NOT NULL,
                        content     TEXT NOT NULL,
                        embedding   vector(%d),
                        created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """.formatted(dimensions));
            jdbc.execute("CREATE INDEX IF NOT EXISTS idx_kb_chunks_doc ON kb_chunks(document_id)");
            jdbc.execute("CREATE INDEX IF NOT EXISTS idx_kb_chunks_user ON kb_chunks(user_id)");
            log.info("kb_chunks schema initialized (vector dim={})", dimensions);
        } catch (Exception e) {
            log.error("Failed to initialize kb_chunks schema: {}", e.getMessage(), e);
            throw e;
        }

        try {
            jdbc.execute("""
                    CREATE INDEX IF NOT EXISTS idx_kb_chunks_embedding
                    ON kb_chunks USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100)
                    """);
        } catch (Exception e) {
            log.warn("Skipped IVFFlat index creation; it can be created manually after data is inserted: {}", e.getMessage());
        }
    }

    @Transactional
    public void insertChunks(Long documentId, Long userId, List<String> contents, List<float[]> embeddings) {
        if (!vectorAvailable) {
            throw new IllegalStateException("Current database does not support pgvector; knowledge indexing is unavailable.");
        }
        if (contents.size() != embeddings.size()) {
            throw new IllegalArgumentException("contents and embeddings size mismatch");
        }
        // [性能] 使用 batch update 减少数据库往返
        jdbc.batchUpdate(
                "INSERT INTO kb_chunks(document_id, user_id, seq, content, embedding) VALUES (?, ?, ?, ?, ?)",
                new org.springframework.jdbc.core.BatchPreparedStatementSetter() {
                    @Override
                    public void setValues(java.sql.PreparedStatement ps, int i) throws java.sql.SQLException {
                        ps.setLong(1, documentId);
                        ps.setLong(2, userId);
                        ps.setInt(3, i);
                        ps.setString(4, contents.get(i));
                        ps.setObject(5, new PGvector(embeddings.get(i)));
                    }
                    @Override
                    public int getBatchSize() { return contents.size(); }
                });
    }

    public int deleteByDocumentId(Long documentId) {
        if (!vectorAvailable) return 0;
        return jdbc.update("DELETE FROM kb_chunks WHERE document_id = ?", documentId);
    }

    public List<Hit> searchTopK(Long userId, float[] queryEmbedding, int topK) {
        if (!vectorAvailable) return List.of();
        PGvector v = new PGvector(queryEmbedding);
        return jdbc.query(
                """
                SELECT c.id, c.document_id, d.filename, c.seq, c.content,
                       1 - (c.embedding <=> ?) AS score
                FROM kb_chunks c
                JOIN kb_documents d ON d.id = c.document_id
                WHERE c.user_id = ?
                ORDER BY c.embedding <=> ?
                LIMIT ?
                """,
                (rs, rowNum) -> new Hit(
                        rs.getLong("id"),
                        rs.getLong("document_id"),
                        rs.getString("filename"),
                        rs.getInt("seq"),
                        rs.getString("content"),
                        rs.getDouble("score")
                ),
                v, userId, v, topK);
    }

    public int countByUser(Long userId) {
        if (!vectorAvailable) return 0;
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM kb_chunks WHERE user_id = ?", Integer.class, userId);
        return n == null ? 0 : n;
    }

    private boolean isH2Database() {
        try {
            DataSource dataSource = Objects.requireNonNull(jdbc.getDataSource(), "JdbcTemplate has no DataSource");
            try (Connection connection = dataSource.getConnection()) {
                String productName = connection.getMetaData().getDatabaseProductName();
                return productName != null && productName.toLowerCase(Locale.ROOT).contains("h2");
            }
        } catch (Exception e) {
            log.warn("Unable to detect database type, assuming pgvector is available: {}", e.getMessage());
            return false;
        }
    }

    public record Hit(Long id, Long documentId, String filename, int seq, String content, double score) {}
}
