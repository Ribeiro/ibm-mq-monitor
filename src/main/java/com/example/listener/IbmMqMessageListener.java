package com.example.listener;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;
import jakarta.jms.TextMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Processa mensagens JMS recebidas da fila inbound do IBM MQ.
 * Estenda esta classe e sobrescreva {@link #processMessage(String)}
 * para implementar a lógica de negócio específica.
 */
@Slf4j
@Component
public class IbmMqMessageListener implements MessageListener {

    @Override
    public void onMessage(Message message) {
        try {
            if (message instanceof TextMessage textMessage) {
                String body = textMessage.getText();
                log.info("Mensagem recebida [ID={}]: {}", message.getJMSMessageID(), body);
                processMessage(body);
            } else {
                log.warn("Tipo de mensagem não suportado: {}", message.getClass().getSimpleName());
            }
        } catch (JMSException e) {
            log.error("Erro ao ler mensagem JMS: {}", e.getMessage(), e);
        } catch (Exception e) {
            log.error("Erro inesperado ao processar mensagem: {}", e.getMessage(), e);
        }
    }

    /**
     * Ponto de entrada para a lógica de negócio.
     * Sobrescreva este método na sua subclasse ou bean concreto.
     *
     * @param body corpo texto da mensagem recebida
     */
    protected void processMessage(String body) {
        log.debug("Mensagem processada: {}", body);
    }
}
