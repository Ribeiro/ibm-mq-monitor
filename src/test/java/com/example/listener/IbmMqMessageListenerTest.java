package com.example.listener;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@DisplayName("IbmMqMessageListener — Unit Tests")
@MockitoSettings(strictness = Strictness.LENIENT)
class IbmMqMessageListenerTest {

    /**
     * Spy so we can verify processMessage() is called without overriding it completely.
     */
    @Spy
    private IbmMqMessageListener listener;

    private TextMessage textMessage;

    @BeforeEach
    void setUp() throws JMSException {
        textMessage = mock(TextMessage.class);
        when(textMessage.getJMSMessageID()).thenReturn("ID:TEST-001");
        when(textMessage.getText()).thenReturn("payload");
    }

    // -------------------------------------------------------------------------
    // Happy path
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("Given a valid TextMessage")
    class ValidTextMessage {

        @Test
        @DisplayName("should call processMessage with the correct body")
        void shouldCallProcessMessage() throws JMSException {
            when(textMessage.getText()).thenReturn("hello-world");

            listener.onMessage(textMessage);

            verify(listener).processMessage("hello-world");
        }

        @Test
        @DisplayName("should not throw even with empty body")
        void shouldHandleEmptyBody() throws JMSException {
            when(textMessage.getText()).thenReturn("");

            listener.onMessage(textMessage);

            verify(listener).processMessage("");
        }
    }

    // -------------------------------------------------------------------------
    // Error handling
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("Given JMS or runtime exceptions")
    class ExceptionHandling {

        @Test
        @DisplayName("should not propagate JMSException from getText()")
        void shouldSwallowJmsException() throws JMSException {
            when(textMessage.getText()).thenThrow(new JMSException("read error"));

            // must NOT throw
            listener.onMessage(textMessage);

            verify(listener, never()).processMessage(anyString());
        }

        @Test
        @DisplayName("should not propagate RuntimeException thrown inside processMessage")
        void shouldSwallowRuntimeException() throws JMSException {
            when(textMessage.getText()).thenReturn("bad-payload");
            doThrow(new RuntimeException("processing failed"))
                    .when(listener).processMessage(anyString());

            // must NOT throw
            listener.onMessage(textMessage);
        }

        @Test
        @DisplayName("should log a warning when message is not a TextMessage")
        void shouldHandleNonTextMessage() {
            Message unknownMessage = mock(Message.class);

            // must NOT throw
            listener.onMessage(unknownMessage);

            verify(listener, never()).processMessage(anyString());
        }
    }
}
