package com.aiassistant.controller;

import com.aiassistant.push.PushScheduler;
import com.aiassistant.push.SubscriptionService;
import com.aiassistant.push.SubscriptionService.Subscription;
import com.aiassistant.security.CurrentUser;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SubscribeController {
    private final SubscriptionService subscriptionService;
    private final PushScheduler pushScheduler;
    private final CurrentUser currentUser;

    public SubscribeController(SubscriptionService subscriptionService, PushScheduler pushScheduler,
                               CurrentUser currentUser) {
        this.subscriptionService = subscriptionService;
        this.pushScheduler = pushScheduler;
        this.currentUser = currentUser;
    }

    @GetMapping("/subscriptions")
    public List<Subscription> listSubscriptions() {
        return subscriptionService.listByUser(currentUser.requireId());
    }

    @PostMapping("/subscribe")
    public Subscription subscribe(@RequestBody Map<String, String> body) {
        String topic = body.get("topic");
        String cron = body.getOrDefault("cron", "0 0 8 * * *");
        String sessionId = body.getOrDefault("sessionId", "default");
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("topic is required");
        }
        return subscriptionService.subscribe(currentUser.requireId(), topic, cron, sessionId);
    }

    @DeleteMapping("/subscribe/{id}")
    public void unsubscribe(@PathVariable String id) {
        subscriptionService.unsubscribe(id, currentUser.requireId());
    }

    @PutMapping("/subscribe/{id}/toggle")
    public void toggle(@PathVariable String id, @RequestBody Map<String, Boolean> body) {
        subscriptionService.toggle(id, currentUser.requireId(), body.getOrDefault("enabled", true));
    }

    @GetMapping("/summaries")
    public Map<String, Object> getSummaries() {
        return subscriptionService.getAllSummaries(currentUser.requireId());
    }

    @PostMapping("/push/now")
    public String pushNow() {
        pushScheduler.pushUpdatesAsync();
        return "ok";
    }
}
