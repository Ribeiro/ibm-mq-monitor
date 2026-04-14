package com.example.integration;

import com.example.config.IbmMqProperties;
import com.example.listener.IbmMqMessageListener;
import jakarta.jms.ConnectionFactory;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.listener.DefaultMessageListenerContainer;
import org.springframework.lang.NonNull;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("IbmMq — Integration Tests (Testcontainers)")
class IbmMqListenerIntegrationTest extends AbstractIbmMqIntegrationTest {

    // -------------------------------------------------------------------------
    // @TestConfiguration é static — precisa qualificar métodos da superclasse
    // da outer class explicitamente: IbmMqListenerIntegrationTest.mappedHost()
    // -------------------------------------------------------------------------
    @TestConfiguration
    static class TestMqConfig {

        @Bean
        @Primary
        IbmMqProperties ibmMqProperties() {
            IbmMqProperties p = new IbmMqProperties();
            // Qualifica com o nome da outer class para acessar métodos herdados
            p.setHost(IbmMqListenerIntegrationTest.mappedHost());
            p.setHosts(List.of(IbmMqListenerIntegrationTest.mappedHost()));
            p.setPort(IbmMqListenerIntegrationTest.mappedPort());
            p.setChannel(IbmMqListenerIntegrationTest.CHANNEL);
            p.setQueueManager(IbmMqListenerIntegrationTest.QUEUE_MANAGER);
            p.setUser(IbmMqListenerIntegrationTest.MQ_USER);
            p.setPassword(IbmMqListenerIntegrationTest.MQ_PASSWORD);
            p.setMonitorIntervalSeconds(60);
            IbmMqProperties.Queue q = new IbmMqProperties.Queue();
            q.setInbound(IbmMqListenerIntegrationTest.INBOUND_QUEUE);
            p.setQueue(q);
            return p;
        }

        @Bean
        JmsTemplate testJmsTemplate(@NonNull ConnectionFactory connectionFactory) {
            JmsTemplate t = new JmsTemplate(connectionFactory);
            t.setDefaultDestinationName(IbmMqListenerIntegrationTest.INBOUND_QUEUE);
            return t;
        }
    }

    // -------------------------------------------------------------------------
    // Spy listener — captura mensagens recebidas para assertivas
    // -------------------------------------------------------------------------
    private static final List<String> RECEIVED =
            Collections.synchronizedList(new ArrayList<>());

    @TestConfiguration
    static class SpyListenerConfig {
        @Bean
        @Primary
        IbmMqMessageListener spyListener() {
            return new IbmMqMessageListener() {
                @Override
                protected void processMessage(String body) {
                    RECEIVED.add(body);
                }
            };
        }
    }

    // -------------------------------------------------------------------------
    // Fixtures
    // -------------------------------------------------------------------------
    @Autowired
    private JmsTemplate testJmsTemplate;

    @Autowired
    private DefaultMessageListenerContainer listenerContainer;

    @BeforeEach
    void clearMessages() {
        RECEIVED.clear();
    }

    // -------------------------------------------------------------------------
    // Testes
    // -------------------------------------------------------------------------
    @Test
    @Order(1)
    @DisplayName("Listener container deve estar em execução após o start do contexto")
    void listenerContainerShouldBeRunning() {
        assertThat(listenerContainer.isRunning()).isTrue();
    }

    @Test
    @Order(2)
    @DisplayName("Deve receber uma única mensagem enviada à fila")
    void shouldReceiveSingleMessage() {
        testJmsTemplate.convertAndSend("Hello from Integration Test");

        Awaitility.await()
                .atMost(10, TimeUnit.SECONDS)
                .pollInterval(200, TimeUnit.MILLISECONDS)
                .untilAsserted(() ->
                        assertThat(RECEIVED).containsExactly("Hello from Integration Test"));
    }

    @Test
    @Order(3)
    @DisplayName("Deve receber múltiplas mensagens")
    void shouldReceiveMultipleMessages() {
        List<String> payloads = List.of("MSG-001", "MSG-002", "MSG-003");
        payloads.forEach(testJmsTemplate::convertAndSend);

        Awaitility.await()
                .atMost(15, TimeUnit.SECONDS)
                .pollInterval(300, TimeUnit.MILLISECONDS)
                .untilAsserted(() ->
                        assertThat(RECEIVED).containsExactlyInAnyOrderElementsOf(payloads));
    }

    @Test
    @Order(4)
    @DisplayName("Deve processar mensagens com caracteres especiais")
    void shouldHandleSpecialCharacters() {
        String payload = "Mensagem com acentuação: çãõê — €100";
        testJmsTemplate.convertAndSend(payload);

        Awaitility.await()
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> assertThat(RECEIVED).contains(payload));
    }

    @Test
    @Order(5)
    @DisplayName("Listener deve continuar funcionando após fila esvaziar")
    void shouldContinueAfterQueueEmpty() {
        testJmsTemplate.convertAndSend("FIRST");
        Awaitility.await().atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> assertThat(RECEIVED).contains("FIRST"));

        testJmsTemplate.convertAndSend("SECOND");

        Awaitility.await()
                .pollDelay(500, TimeUnit.MILLISECONDS)
                .atMost(10, TimeUnit.SECONDS)
                .untilAsserted(() -> assertThat(RECEIVED).containsExactlyInAnyOrder("FIRST", "SECOND"));
    }
}
