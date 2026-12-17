package com.aiassistant.rag;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 简单的滑动窗口分块器：按字符数切分，块间保留 overlap。
 * 优先在段落/句子边界切分，避免切碎语义。
 */
@Component
public class DocumentSplitter {
    private final int chunkSize;
    private final int overlap;

    public DocumentSplitter(@Value("${knowledge.chunk-size:500}") int chunkSize,
                            @Value("${knowledge.chunk-overlap:60}") int overlap) {
        this.chunkSize = chunkSize;
        this.overlap = Math.max(0, Math.min(overlap, chunkSize / 2));
    }

    public List<String> split(String text) {
        List<String> chunks = new ArrayList<>();
        if (text == null) return chunks;
        // 规范化空白
        String normalized = text.replace("\r\n", "\n").replace("\r", "\n").trim();
        if (normalized.isEmpty()) return chunks;

        int len = normalized.length();
        int start = 0;
        while (start < len) {
            int end = Math.min(start + chunkSize, len);
            if (end < len) {
                // 尽量在标点/换行处切
                int best = findBoundary(normalized, start + chunkSize / 2, end);
                if (best > start) end = best;
            }
            String chunk = normalized.substring(start, end).trim();
            if (!chunk.isEmpty()) chunks.add(chunk);
            if (end >= len) break;
            start = Math.max(end - overlap, start + 1);
        }
        return chunks;
    }

    private int findBoundary(String s, int from, int to) {
        // 优先级：双换行 > 单换行 > 中文句号 > 英文句号 > 中文逗号
        char[] preferred = {'\n', '。', '！', '？', '.', '!', '?', '；', ';', '，', ','};
        for (char c : preferred) {
            int idx = s.lastIndexOf(c, to - 1);
            if (idx >= from) return idx + 1;
        }
        return to;
    }
}
