package com.pingwatch.service;

import com.pingwatch.dto.Views.ClaimedMonitor;
import com.pingwatch.repository.AuthSessionRepository;
import com.pingwatch.repository.CheckResultRepository;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class JobService {
    private static final Logger log = LoggerFactory.getLogger(JobService.class);
    private final ExecutorService pool = Executors.newFixedThreadPool(20);
    private final CheckResultRepository checkResults;
    private final AuthSessionRepository authSessions;
    private final CheckClient client;
    private final CheckService checks;
    private final ClaimService claim;

    public JobService(CheckResultRepository checkResults, AuthSessionRepository authSessions,
                      CheckClient client, CheckService checks, ClaimService claim) {
        this.checkResults = checkResults;
        this.authSessions = authSessions;
        this.client = client;
        this.checks = checks;
        this.claim = claim;
    }

    @Scheduled(fixedDelay = 5000)
    public void dispatch() {
        // Pick due monitors first, then run the network calls in the pool.
        for (ClaimedMonitor m : claim.take()) {
            pool.submit(() -> {
                try {
                    var r = client.check(m.url(), m.timeoutSeconds());
                    checks.record(m.id(), r);
                } catch (Exception e) {
                    log.warn("Check could not be saved for monitor {}", m.id(), e);
                }
            });
        }
    }

    @Scheduled(cron = "0 5 * * * *", zone = "UTC")
    public void hourly() {
        // Keep an hourly row before old check rows are removed.
        claim.summarize(null);
    }

    @Scheduled(cron = "0 30 2 * * *", zone = "UTC")
    @Transactional
    public void cleanup() {
        // Raw checks are kept for one month; old sessions are removed too.
        claim.summarize("old");
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime cutoff = now.minusDays(30).truncatedTo(ChronoUnit.HOURS);
        checkResults.deleteOlderThan(cutoff);
        authSessions.deleteExpiredOrRevoked(now, now.minusDays(1));
    }

    @PreDestroy
    public void stop() { pool.shutdownNow(); }
}
