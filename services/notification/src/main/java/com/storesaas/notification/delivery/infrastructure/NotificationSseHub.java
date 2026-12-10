package com.storesaas.notification.delivery.infrastructure;

import com.storesaas.notification.inbox.api.NotificationDtos.NotificationDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class NotificationSseHub {

    private final Map<String, CopyOnWriteArrayList<SseEmitter>> emittersByTenant = new ConcurrentHashMap<>();
    private final long timeoutMillis;

    public NotificationSseHub(@Value("${notification.sse.timeout-millis:1800000}") long timeoutMillis) {
        this.timeoutMillis = timeoutMillis;
    }

    public SseEmitter subscribe(String businessId) {
        SseEmitter emitter = new SseEmitter(timeoutMillis);
        CopyOnWriteArrayList<SseEmitter> list = emittersByTenant.computeIfAbsent(businessId, _ -> new CopyOnWriteArrayList<>());
        list.add(emitter);

        Runnable cleanup = () -> list.remove(emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(_ -> cleanup.run());
        return emitter;
    }

    public void publish(String businessId, NotificationDto notification) {
        List<SseEmitter> list = emittersByTenant.get(businessId);
        if (list == null || list.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event()
                        .id(notification.id().toString())
                        .name("notification")
                        .data(notification));
            } catch (IOException | IllegalStateException ex) {
                list.remove(emitter);
            }
        }
    }

    public int activeSubscribers(String businessId) {
        List<SseEmitter> list = emittersByTenant.get(businessId);
        return list == null ? 0 : list.size();
    }
}
