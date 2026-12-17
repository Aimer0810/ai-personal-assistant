package com.aiassistant.repository;

import com.aiassistant.entity.SubscriptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository extends JpaRepository<SubscriptionEntity, String> {
    List<SubscriptionEntity> findByUserId(Long userId);
    List<SubscriptionEntity> findByEnabledTrue();
    Optional<SubscriptionEntity> findByIdAndUserId(String id, Long userId);
}
