package com.example.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Propriedades tipadas e validadas para o IBM MQ.
 * Vinculadas ao prefixo {@code ibm.mq} do {@code application.yml}.
 *
 * <p>O starter {@code mq-jms-spring-boot-starter} lê {@code ibm.mq.host},
 * {@code ibm.mq.port}, {@code ibm.mq.channel}, {@code ibm.mq.queue-manager},
 * {@code ibm.mq.user} e {@code ibm.mq.password} para auto-configurar a
 * {@link jakarta.jms.ConnectionFactory} primária.
 *
 * <p>As propriedades adicionais ({@code hosts}, {@code monitor-interval-seconds},
 * {@code queue}) são exclusivas da nossa implementação de failover.
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "ibm.mq")
public class IbmMqProperties {

    /** Host principal — usado pelo starter para auto-configuração. */
    @NotBlank
    private String host;

    @Min(value = 1, message = "Port must be a positive number.")
    private int port = 1414;

    @NotBlank
    private String channel;

    @NotBlank
    private String queueManager;

    private String user;

    private String password;

    /**
     * Lista de hosts para failover round-robin.
     * O primeiro elemento deve coincidir com {@link #host}.
     */
    @NotEmpty(message = "At least one IBM MQ host must be configured.")
    private List<String> hosts;

    /** Intervalo em segundos entre cada verificação de conectividade. */
    private int monitorIntervalSeconds = 10;

    @Valid
    private Queue queue = new Queue();

    @Getter
    @Setter
    public static class Queue {
        @NotBlank(message = "A fila de entrada não pode estar em branco")
        private String inbound = "DEV.QUEUE.1";
    }
}
