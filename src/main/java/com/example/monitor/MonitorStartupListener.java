package com.example.monitor;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Starts the {@link MessageListenerMonitor} only after the full application
 * context has been initialized, ensuring all beans — especially the
 * {@link org.springframework.jms.listener.DefaultMessageListenerContainer} —
 * are ready before the first probe fires.
 *
 * <p>Using {@link ApplicationReadyEvent} instead of {@code @PostConstruct}
 * prevents circular-dependency races between the monitor and the listener
 * container during context startup.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MonitorStartupListener {

    private final MessageListenerMonitor monitor;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("Application context fully started — initiating IBM MQ connection monitor.");
        monitor.startMonitoring();
    }
}
