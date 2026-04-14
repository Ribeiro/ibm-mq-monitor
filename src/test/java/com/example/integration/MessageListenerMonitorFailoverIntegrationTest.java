package com.example.integration;

import com.example.config.IbmMqProperties;
import com.example.monitor.MessageListenerMonitor;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jms.listener.DefaultMessageListenerContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Valida o comportamento de failover: o monitor detecta que o primeiro
 * host está inacessível e reconecta o listener container ao próximo host.
 *
 * <p>Estratégia:
 * <ul>
 *   <li>Host 0: endereço inválido (127.0.0.2)</li>
 *   <li>Host 1: broker IBM MQ real no Testcontainers</li>
 * </ul>
 */
@Testcontainers
@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("MessageListenerMonitor — Failover Integration Tests")
class MessageListenerMonitorFailoverIntegrationTest extends AbstractIbmMqIntegrationTest {

    @TestConfiguration
    static class FailoverTestConfig {

        @Bean
        @Primary
        IbmMqProperties ibmMqProperties() {
            IbmMqProperties p = new IbmMqProperties();
            // Host 0 → deliberadamente inacessível; Host 1 → container real
            p.setHost("127.0.0.2");
            p.setHosts(List.of("127.0.0.2",
                    MessageListenerMonitorFailoverIntegrationTest.mappedHost()));
            p.setPort(MessageListenerMonitorFailoverIntegrationTest.mappedPort());
            p.setChannel(MessageListenerMonitorFailoverIntegrationTest.CHANNEL);
            p.setQueueManager(MessageListenerMonitorFailoverIntegrationTest.QUEUE_MANAGER);
            p.setUser(MessageListenerMonitorFailoverIntegrationTest.MQ_USER);
            p.setPassword(MessageListenerMonitorFailoverIntegrationTest.MQ_PASSWORD);
            p.setMonitorIntervalSeconds(3); // intervalo curto para o teste não demorar
            IbmMqProperties.Queue q = new IbmMqProperties.Queue();
            q.setInbound(MessageListenerMonitorFailoverIntegrationTest.INBOUND_QUEUE);
            p.setQueue(q);
            return p;
        }
    }

    @Autowired
    private MessageListenerMonitor monitor;

    @Autowired
    private DefaultMessageListenerContainer listenerContainer;

    @Test
    @Order(1)
    @DisplayName("Monitor deve existir sem lançar exceção ao iniciar")
    void monitorShouldBeCreatedWithoutError() {
        assertThat(monitor).isNotNull();
    }

    @Test
    @Order(2)
    @DisplayName("Container deve se recuperar e ficar Running após o failover")
    void containerShouldRecoverAfterFailover() {
        monitor.startMonitoring();

        Awaitility.await()
                .atMost(20, TimeUnit.SECONDS)
                .pollInterval(1, TimeUnit.SECONDS)
                .untilAsserted(() ->
                        assertThat(listenerContainer.isRunning())
                                .as("Listener container deve estar em execução após failover")
                                .isTrue());
    }

    @Test
    @Order(3)
    @DisplayName("Após failover, container deve permanecer Running")
    void containerShouldStayRunningAfterFailover() {
        monitor.startMonitoring();

        Awaitility.await()
                .atMost(15, TimeUnit.SECONDS)
                .untilAsserted(() -> assertThat(listenerContainer.isRunning()).isTrue());

        assertThat(listenerContainer.isRunning()).isTrue();
    }
}
