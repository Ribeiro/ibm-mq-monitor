package com.example.integration;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;

/**
 * Base class que provê um container IBM MQ compartilhado para todos os testes
 * de integração via Testcontainers + Docker.
 *
 * <p><b>Por que GenericContainer?</b><br>
 * O Testcontainers <em>não possui</em> um módulo dedicado {@code ibm-mq}.
 * Usamos {@link GenericContainer} diretamente com a imagem oficial da IBM
 * ({@code icr.io/ibm-messaging/mq}), configurando manualmente as variáveis de
 * ambiente e a estratégia de wait necessárias.
 *
 * <h2>Credenciais padrão da imagem IBM MQ Developer</h2>
 * <ul>
 *   <li>Queue Manager : {@code QM1}</li>
 *   <li>Channel       : {@code DEV.APP.SVRCONN}</li>
 *   <li>Usuário       : {@code app}</li>
 *   <li>Senha         : {@code passw0rd}</li>
 *   <li>Fila inbound  : {@code DEV.QUEUE.1}</li>
 * </ul>
 *
 * <p>O container é {@code static} para ser iniciado <em>uma única vez</em>
 * por classe de teste, mantendo a suíte rápida.
 */
public abstract class AbstractIbmMqIntegrationTest {

    // -------------------------------------------------------------------------
    // Constantes
    // -------------------------------------------------------------------------

    protected static final String QUEUE_MANAGER = "QM1";
    protected static final String CHANNEL       = "DEV.APP.SVRCONN";
    protected static final String MQ_USER       = "app";
    protected static final String MQ_PASSWORD   = "passw0rd";
    protected static final String INBOUND_QUEUE = "DEV.QUEUE.1";
    protected static final int    MQ_PORT       = 1414;

    /**
     * Imagem oficial IBM MQ Developer (aceite de licença via env var {@code LICENSE=accept}).
     * Versão fixada para builds reproduzíveis — atualize conforme necessário.
     */
    private static final String IBM_MQ_IMAGE = "icr.io/ibm-messaging/mq:9.3.4.0-r2";

    // -------------------------------------------------------------------------
    // Container compartilhado
    // -------------------------------------------------------------------------

    @Container
    @SuppressWarnings("resource")
    protected static final GenericContainer<?> MQ_CONTAINER =
            new GenericContainer<>(DockerImageName.parse(IBM_MQ_IMAGE))
                    // Aceite obrigatório da licença IBM
                    .withEnv("LICENSE",       "accept")
                    // Nome do Queue Manager iniciado automaticamente
                    .withEnv("MQ_QMGR_NAME",  QUEUE_MANAGER)
                    // Porta do listener JMS/TCP
                    .withExposedPorts(MQ_PORT)
                    // Aguarda até o QM estar ativo (log: "AMQ5026I: The listener 'SYSTEM.DEFAULT.LISTENER.TCP' has started.")
                    .waitingFor(
                            Wait.forLogMessage(".*AMQ5026I.*", 1)
                                    .withStartupTimeout(Duration.ofMinutes(3))
                    );

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Porta TCP mapeada dinamicamente pelo Docker para o listener MQ. */
    protected static int mappedPort() {
        return MQ_CONTAINER.getMappedPort(MQ_PORT);
    }

    /** Host do container (geralmente {@code localhost} ou o IP do Docker daemon). */
    protected static String mappedHost() {
        return MQ_CONTAINER.getHost();
    }
}
