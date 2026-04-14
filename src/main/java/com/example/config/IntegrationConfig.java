package com.example.config;

import com.example.listener.IbmMqMessageListener;
import com.example.monitor.MessageListenerMonitor;
import com.ibm.mq.spring.boot.MQConfigurationProperties;
import com.ibm.mq.spring.boot.MQConnectionFactoryFactory;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.listener.DefaultMessageListenerContainer;

import java.util.Collections;

/**
 * Configura o JMS listener container e o conecta ao monitor de failover.
 *
 * <p><b>Sem imports do cliente IBM MQ:</b> esta classe usa apenas
 * {@link MQConnectionFactoryFactory} do starter para criar factories,
 * carregando {@code com.ibm.mq.jms.MQConnectionFactory} via
 * {@link Class#forName} em runtime — evitando dependência de compile-time
 * no JAR do cliente IBM.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class IntegrationConfig {

    private static final String MQ_CF_CLASS = "com.ibm.mq.jms.MQConnectionFactory";

    private final IbmMqProperties props;

    /**
     * Monta o listener container usando a {@link ConnectionFactory}
     * auto-configurada pelo IBM MQ starter.
     */
    @Bean
    public DefaultMessageListenerContainer ibmMqListenerContainer(
            ConnectionFactory connectionFactory,
            IbmMqMessageListener listener,
            MessageListenerMonitor monitor) {

        DefaultMessageListenerContainer container = new DefaultMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.setDestinationName(props.getQueue().getInbound());
        container.setMessageListener(listener);
        container.setAutoStartup(true);
        container.setRecoveryInterval(5_000L);
        container.setConcurrentConsumers(1);
        container.setMaxConcurrentConsumers(5);

        monitor.setListenerContainer(container);

        log.info("JMS Listener Container configurado — fila: {}", props.getQueue().getInbound());
        return container;
    }

    /**
     * Constrói uma {@link ConnectionFactory} para o host informado.
     * Chamado pelo {@link MessageListenerMonitor} durante o failover.
     *
     * @param host endereço IP ou hostname do broker IBM MQ alvo
     * @return ConnectionFactory apontando para o host
     * @throws JMSException se a factory não puder ser criada
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public ConnectionFactory buildConnectionFactory(String host) throws JMSException {
        MQConfigurationProperties mqProps = new MQConfigurationProperties();
        mqProps.setConnName(host + "(" + props.getPort() + ")");
        mqProps.setChannel(props.getChannel());
        mqProps.setQueueManager(props.getQueueManager());

        if (props.getUser() != null && !props.getUser().isBlank()) {
            mqProps.setUser(props.getUser());
            mqProps.setPassword(props.getPassword());
        }

        try {
            // Usa raw Class para contornar incompatibilidade de wildcard genérico:
            // createConnectionFactory(Class<T extends CF>) não aceita Class<? extends CF>.
            Class mqClass = Class.forName(MQ_CF_CLASS);
            ConnectionFactory factory = new MQConnectionFactoryFactory(mqProps, Collections.emptyList())
                    .createConnectionFactory(mqClass);

            log.debug("ConnectionFactory criada para host: {}:{}", host, props.getPort());
            return factory;

        } catch (ClassNotFoundException e) {
            throw new JMSException(
                    "IBM MQ client JAR ausente no classpath. " +
                    "Verifique 'com.ibm.mq:com.ibm.mq.jakarta.client'. Causa: " + e.getMessage());
        }
    }
}
