package com.aiassistant.repository;

import com.aiassistant.entity.ChatSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChatSessionRepository extends JpaRepository<ChatSessionEntity, String> {
    List<ChatSessionEntity> findByUserIdOrderByUpdatedAtDesc(Long userId);
    Optional<ChatSessionEntity> findByIdAndUserId(String id, Long userId);
    void deleteByIdAndUserId(String id, Long userId);
}
