package com.example.config;

import com.example.listener.IbmMqMessageListener;
import com.example.monitor.MessageListenerMonitor;
import jakarta.jms.ConnectionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.springframework.jms.listener.DefaultMessageListenerContainer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@DisplayName("IntegrationConfig — Unit Tests")
@MockitoSettings(strictness = Strictness.LENIENT)
class IntegrationConfigTest {

    @Mock
    private IbmMqProperties props;

    @Mock
    private IbmMqMessageListener listener;

    @Mock
    private MessageListenerMonitor monitor;

    @InjectMocks
    private IntegrationConfig config;

    @BeforeEach
    void setUp() {
        IbmMqProperties.Queue queue = new IbmMqProperties.Queue();
        queue.setInbound("TEST.QUEUE");

        when(props.getHosts()).thenReturn(List.of("127.0.0.1", "127.0.0.2"));
        when(props.getPort()).thenReturn(1414);
        when(props.getChannel()).thenReturn("DEV.APP.SVRCONN");
        when(props.getQueueManager()).thenReturn("QM1");
        when(props.getUser()).thenReturn("app");
        when(props.getPassword()).thenReturn("passw0rd");
        when(props.getQueue()).thenReturn(queue);
    }

    // -------------------------------------------------------------------------
    // ibmMqListenerContainer()
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("ibmMqListenerContainer()")
    class ListenerContainerBean {

        @Test
        @DisplayName("should create a non-null DefaultMessageListenerContainer")
        void shouldCreateContainer() {
            ConnectionFactory cf = mock(ConnectionFactory.class);

            DefaultMessageListenerContainer container =
                    config.ibmMqListenerContainer(cf, listener, monitor);

            assertThat(container).isNotNull();
        }

        @Test
        @DisplayName("should register the container with the monitor")
        void shouldRegisterContainerWithMonitor() {
            ConnectionFactory cf = mock(ConnectionFactory.class);

            DefaultMessageListenerContainer container =
                    config.ibmMqListenerContainer(cf, listener, monitor);

            verify(monitor).setListenerContainer(container);
        }

        @Test
        @DisplayName("should configure the correct destination queue")
        void shouldConfigureCorrectQueue() {
            ConnectionFactory cf = mock(ConnectionFactory.class);

            DefaultMessageListenerContainer container =
                    config.ibmMqListenerContainer(cf, listener, monitor);

            assertThat(container.getDestinationName()).isEqualTo("TEST.QUEUE");
        }

        @Test
        @DisplayName("should configure the provided ConnectionFactory")
        void shouldSetConnectionFactory() {
            ConnectionFactory cf = mock(ConnectionFactory.class);

            DefaultMessageListenerContainer container =
                    config.ibmMqListenerContainer(cf, listener, monitor);

            assertThat(container.getConnectionFactory()).isSameAs(cf);
        }

        @Test
        @DisplayName("should set auto-startup to true")
        void shouldEnableAutoStartup() {
            ConnectionFactory cf = mock(ConnectionFactory.class);

            DefaultMessageListenerContainer container =
                    config.ibmMqListenerContainer(cf, listener, monitor);

            assertThat(container.isAutoStartup()).isTrue();
        }
    }

    // -------------------------------------------------------------------------
    // buildConnectionFactory()
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("buildConnectionFactory()")
    class BuildConnectionFactory {

        @Test
        @DisplayName("should throw RuntimeException when host is null")
        void shouldThrowOnNullHost() {
            assertThatThrownBy(() -> config.buildConnectionFactory(null))
                    .isInstanceOf(Exception.class);
        }
    }
}
