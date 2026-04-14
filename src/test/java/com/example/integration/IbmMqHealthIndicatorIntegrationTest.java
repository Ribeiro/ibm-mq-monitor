package com.example.integration;

import com.example.config.IbmMqProperties;
import com.example.monitor.IbmMqHealthIndicator;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest
@DisplayName("IbmMqHealthIndicator — Integration Tests")
class IbmMqHealthIndicatorIntegrationTest extends AbstractIbmMqIntegrationTest {

    @TestConfiguration
    static class HealthTestConfig {

        @Bean
        @Primary
        IbmMqProperties ibmMqProperties() {
            IbmMqProperties p = new IbmMqProperties();
            // Qualifica com o nome da outer class para acessar métodos/constantes herdados
            p.setHost(IbmMqHealthIndicatorIntegrationTest.mappedHost());
            p.setHosts(List.of(IbmMqHealthIndicatorIntegrationTest.mappedHost()));
            p.setPort(IbmMqHealthIndicatorIntegrationTest.mappedPort());
            p.setChannel(IbmMqHealthIndicatorIntegrationTest.CHANNEL);
            p.setQueueManager(IbmMqHealthIndicatorIntegrationTest.QUEUE_MANAGER);
            p.setUser(IbmMqHealthIndicatorIntegrationTest.MQ_USER);
            p.setPassword(IbmMqHealthIndicatorIntegrationTest.MQ_PASSWORD);
            p.setMonitorIntervalSeconds(60);
            IbmMqProperties.Queue q = new IbmMqProperties.Queue();
            q.setInbound(IbmMqHealthIndicatorIntegrationTest.INBOUND_QUEUE);
            p.setQueue(q);
            return p;
        }
    }

    @Autowired
    private IbmMqHealthIndicator healthIndicator;

    @Test
    @DisplayName("Deve reportar UP quando conectado a um broker IBM MQ real")
    void shouldReportUpWhenConnected() {
        Health health = healthIndicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsKey("queue");
        assertThat(health.getDetails().get("queue")).isEqualTo(INBOUND_QUEUE);
    }

    @Test
    @DisplayName("Os detalhes devem listar os hosts configurados")
    void shouldExposeHostsInDetails() {
        Health health = healthIndicator.health();

        assertThat(health.getDetails()).containsKey("activeHosts");

        @SuppressWarnings("unchecked")
        List<String> hosts = (List<String>) health.getDetails().get("activeHosts");
        assertThat(hosts).contains(IbmMqHealthIndicatorIntegrationTest.mappedHost());
    }
}
