-- 启用 pgvector（用于向量相似度检索）
CREATE EXTENSION IF NOT EXISTS vector;

-- 启用 pg_trgm（中文模糊匹配兜底）
CREATE EXTENSION IF NOT EXISTS pg_trgm;
