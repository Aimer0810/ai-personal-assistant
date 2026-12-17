package com.aiassistant.push;

import com.aiassistant.entity.SubscriptionEntity;
import com.aiassistant.entity.SummaryEntity;
import com.aiassistant.repository.SubscriptionRepository;
import com.aiassistant.repository.SummaryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class SubscriptionService {
    private static final Logger log = LoggerFactory.getLogger(SubscriptionService.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final SubscriptionRepository subscriptions;
    private final SummaryRepository summaries;

    public SubscriptionService(SubscriptionRepository subscriptions, SummaryRepository summaries) {
        this.subscriptions = subscriptions;
        this.summaries = summaries;
    }

    public List<Subscription> listByUser(Long userId) {
        return subscriptions.findByUserId(userId).stream().map(Subscription::from).toList();
    }

    /** 调度器使用：所有启用的订阅 */
    public List<SubscriptionEntity> listAllEnabled() {
        return subscriptions.findByEnabledTrue();
    }

    public Subscription subscribe(Long userId, String topic, String cron, String sessionId) {
        SubscriptionEntity e = new SubscriptionEntity();
        e.setId(UUID.randomUUID().toString().substring(0, 8));
        e.setUserId(userId);
        e.setTopic(topic);
        e.setCron(cron);
        e.setSessionId(sessionId);
        e.setEnabled(true);
        e.setCreatedAt(LocalDateTime.now());
        subscriptions.save(e);
        return Subscription.from(e);
    }

    @Transactional
    public void unsubscribe(String id, Long userId) {
        subscriptions.findByIdAndUserId(id, userId).ifPresent(subscriptions::delete);
    }

    @Transactional
    public void toggle(String id, Long userId, boolean enabled) {
        subscriptions.findByIdAndUserId(id, userId).ifPresent(s -> {
            s.setEnabled(enabled);
            subscriptions.save(s);
        });
    }

    @Transactional
    public void saveSummary(Long userId, String topic, String summary) {
        saveSummary(userId, topic, summary, null);
    }

    @Transactional
    public void saveSummary(Long userId, String topic, String summary, String articles) {
        SummaryEntity e = summaries.findByUserIdAndTopic(userId, topic).orElseGet(SummaryEntity::new);
        e.setUserId(userId);
        e.setTopic(topic);
        e.setSummary(summary);
        e.setArticles(articles);
        e.setUpdatedAt(LocalDateTime.now());
        summaries.save(e);
    }

    public Map<String, Object> getAllSummaries(Long userId) {
        Map<String, Object> result = new LinkedHashMap<>();
        // 仅返回该用户已订阅的主题摘要
        List<SubscriptionEntity> subs = subscriptions.findByUserId(userId);
        for (SubscriptionEntity sub : subs) {
            summaries.findByUserIdAndTopic(userId, sub.getTopic()).ifPresent(sum -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", sub.getId());
                item.put("topic", sum.getTopic());
                item.put("summary", sum.getSummary());
                item.put("time", sum.getUpdatedAt().format(TIME_FMT));
                item.put("articles", sum.getArticles());
                result.put(sum.getTopic(), item);
            });
        }
        return result;
    }

    /** API DTO */
    public static class Subscription {
        public String id;
        public String topic;
        public String cron;
        public String sessionId;
        public String createdAt;
        public boolean enabled;

        public static Subscription from(SubscriptionEntity e) {
            Subscription s = new Subscription();
            s.id = e.getId();
            s.topic = e.getTopic();
            s.cron = e.getCron();
            s.sessionId = e.getSessionId();
            s.createdAt = e.getCreatedAt() == null ? null : e.getCreatedAt().toString();
            s.enabled = e.isEnabled();
            return s;
        }
    }
}
