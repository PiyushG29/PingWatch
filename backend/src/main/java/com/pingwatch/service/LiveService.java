package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.scheduling.annotation.Scheduled;
import java.util.*;
import java.util.concurrent.*;

@Service
public class LiveService {
    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<SseEmitter>> clients = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<SseEmitter, Long> users = new ConcurrentHashMap<>();
    private final AccessService access;

    public LiveService(AccessService access) { this.access = access; }

    public SseEmitter open(long p, long u) {
        // One open connection is kept for each project dashboard.
        access.role(p, u);
        var list = clients.computeIfAbsent(p, k -> new CopyOnWriteArrayList<>());
        var emitter = new SseEmitter(0L);
        users.put(emitter, u);
        list.add(emitter);
        Runnable remove = () -> { list.remove(emitter); users.remove(emitter); };
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        return emitter;
    }

    public void send(long p, String event, Object data) {
        var list = clients.get(p);
        if (list == null) return;
        for (var e : list) {
            if (!allowed(p, e, list)) continue;
            try { e.send(SseEmitter.event().name(event).data(data)); }
            catch (Exception ex) { list.remove(e); users.remove(e); }
        }
    }

    private boolean allowed(long p, SseEmitter e, CopyOnWriteArrayList<SseEmitter> list) {
        Long user = users.get(e);
        try {
            if (user == null) throw ApiError.missing();
            access.role(p, user);
            return true;
        } catch (ApiError ex) {
            list.remove(e);
            users.remove(e);
            e.complete();
            return false;
        }
    }

    @Scheduled(fixedDelay = 25000)
    public void heartbeat() {
        // A small comment keeps idle browser connections alive.
        clients.forEach((p, list) -> {
            for (var e : list) {
                if (!allowed(p, e, list)) continue;
                try { e.send(SseEmitter.event().comment("ping")); }
                catch (Exception ex) { list.remove(e); users.remove(e); }
            }
        });
    }
}
