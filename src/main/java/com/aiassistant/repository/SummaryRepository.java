package com.aiassistant.repository;

import com.aiassistant.entity.SummaryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SummaryRepository extends JpaRepository<SummaryEntity, Long> {
    Optional<SummaryEntity> findByUserIdAndTopic(Long userId, String topic);
    List<SummaryEntity> findByUserId(Long userId);
}
