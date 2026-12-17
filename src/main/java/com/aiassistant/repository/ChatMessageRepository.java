package com.aiassistant.repository;

import com.aiassistant.entity.ChatMessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessageEntity, Long> {
    List<ChatMessageEntity> findBySessionIdOrderBySeqAsc(String sessionId);

    @Transactional
    void deleteBySessionId(String sessionId);
}
