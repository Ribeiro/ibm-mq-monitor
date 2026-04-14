package com.example.monitor;

import com.example.config.IntegrationConfig;
import com.example.config.IbmMqProperties;
import jakarta.annotation.PreDestroy;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jms.listener.DefaultMessageListenerContainer;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Periodically probes the active IBM MQ host and performs transparent failover
 * to the next available host in the configured list when a connectivity issue
 * is detected.
 *
 * <p>Thread-safety note: {@code currentHostIndex} is managed via {@link AtomicInteger}
 * to guard against concurrent probe/switch races.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageListenerMonitor {

    private final IbmMqProperties props;
    private final IntegrationConfig integrationConfig;

    @Setter
    @lombok.Getter
    private DefaultMessageListenerContainer listenerContainer;

    private final AtomicInteger currentHostIndex = new AtomicInteger(0);

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "mq-connection-monitor");
                t.setDaemon(true);
                return t;
            });

    private ScheduledFuture<?> scheduledTask;

    /**
     * Starts the periodic health-check after the application context is fully loaded.
     * Called automatically by Spring after {@link IntegrationConfig} sets the container.
     */
    public void startMonitoring() {
        long interval = props.getMonitorIntervalSeconds();
        log.info("Starting IBM MQ connection monitor — interval: {}s, hosts: {}",
                interval, props.getHosts());

        scheduledTask = scheduler.scheduleAtFixedRate(
                this::probeCurrentHost, interval, interval, TimeUnit.SECONDS);
    }

    // -------------------------------------------------------------------------
    // Internal
    // -------------------------------------------------------------------------

    private void probeCurrentHost() {
        String host = activeHost();
        log.debug("Probing IBM MQ host: {}", host);
        try {
            testConnection(host);
            log.debug("Host {} is reachable.", host);
        } catch (Exception e) {
            log.warn("IBM MQ host {} is unreachable: {}. Initiating failover.", host, e.getMessage());
            failover();
        }
    }

    private void testConnection(String host) throws JMSException {
        // Lightweight probe: create a context and close it immediately.
        ConnectionFactory probe = integrationConfig.buildConnectionFactory(host);
        probe.createConnection().close();
    }

    private void failover() {
        List<String> hosts = props.getHosts();
        int next = currentHostIndex.updateAndGet(i -> (i + 1) % hosts.size());
        String nextHost = hosts.get(next);
        log.info("Failing over to IBM MQ host [{}]: {}", next, nextHost);

        if (listenerContainer == null) {
            log.error("ListenerContainer is null — cannot perform failover.");
            return;
        }

        try {
            ConnectionFactory newFactory = integrationConfig.buildConnectionFactory(nextHost);
            listenerContainer.stop();
            listenerContainer.setConnectionFactory(newFactory);
            listenerContainer.start();
            log.info("Failover complete. Now connected to: {}", nextHost);
        } catch (JMSException e) {
            log.error("Failover to host {} failed: {}", nextHost, e.getMessage(), e);
        }
    }

    private String activeHost() {
        return props.getHosts().get(currentHostIndex.get());
    }

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down IBM MQ connection monitor.");
        if (scheduledTask != null) {
            scheduledTask.cancel(false);
        }
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
