package com.example.monitor;

import com.example.config.IbmMqProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.jms.listener.DefaultMessageListenerContainer;
import org.springframework.stereotype.Component;

/**
 * Exposes IBM MQ listener status via Spring Boot Actuator's /actuator/health endpoint.
 */
@Component("ibmMq")
@RequiredArgsConstructor
public class IbmMqHealthIndicator implements HealthIndicator {

    private final MessageListenerMonitor monitor;
    private final IbmMqProperties props;

    @Override
    public Health health() {
        try {
            DefaultMessageListenerContainer container = monitor.getListenerContainer();
            if (container != null && container.isRunning()) {
                return Health.up()
                        .withDetail("activeHosts", props.getHosts())
                        .withDetail("queue", props.getQueue().getInbound())
                        .build();
            }
            return Health.down()
                    .withDetail("reason", "Listener container is not running")
                    .build();
        } catch (Exception e) {
            return Health.down(e).build();
        }
    }
}
