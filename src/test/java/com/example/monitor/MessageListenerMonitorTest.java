package com.example.monitor;

import com.example.config.IntegrationConfig;
import com.example.config.IbmMqProperties;
import jakarta.jms.Connection;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jms.listener.DefaultMessageListenerContainer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MessageListenerMonitor — Unit Tests")
@MockitoSettings(strictness = Strictness.LENIENT)
class MessageListenerMonitorTest {

    @Mock
    private IbmMqProperties props;

    @Mock
    private IntegrationConfig integrationConfig;

    @Mock
    private DefaultMessageListenerContainer listenerContainer;

    @Mock
    private ConnectionFactory connectionFactory;

    @Mock
    private Connection connection;

    @InjectMocks
    private MessageListenerMonitor monitor;

    @BeforeEach
    void setUp() {
        IbmMqProperties.Queue queue = new IbmMqProperties.Queue();
        queue.setInbound("TEST.QUEUE");

        when(props.getHosts()).thenReturn(List.of("192.168.1.1", "192.168.1.2", "192.168.1.3"));
        when(props.getMonitorIntervalSeconds()).thenReturn(30);
        when(props.getQueue()).thenReturn(queue);

        monitor.setListenerContainer(listenerContainer);
    }

    // -------------------------------------------------------------------------
    // startMonitoring()
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("startMonitoring()")
    class StartMonitoring {

        @Test
        @DisplayName("should not throw when called")
        void shouldStartWithoutError() {
            monitor.startMonitoring();
            monitor.shutdown();  // clean up the scheduler
        }
    }

    // -------------------------------------------------------------------------
    // Failover behaviour (tested by invoking probeCurrentHost reflectively)
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("Failover logic")
    class Failover {

        /**
         * Simulates a probe failure by making buildConnectionFactory throw,
         * then checks the container was restarted with the next host.
         */
        @Test
        @DisplayName("should switch to next host when probe fails")
        void shouldSwitchToNextHostOnProbeFailure() throws Exception {
            // First call (probe) → throws to trigger failover
            // Second call (failover) → returns a valid factory
            when(integrationConfig.buildConnectionFactory(anyString()))
                    .thenThrow(new JMSException("unreachable"))   // probe
                    .thenReturn(connectionFactory);               // failover reconnect

            when(connectionFactory.createConnection()).thenReturn(connection);

            // Invoke private method via reflection
            invokePrivate("probeCurrentHost");

            verify(listenerContainer).stop();
            verify(listenerContainer).setConnectionFactory(connectionFactory);
            verify(listenerContainer).start();
        }

        @Test
        @DisplayName("should cycle through hosts in round-robin order")
        void shouldCycleHostsRoundRobin() throws Exception {
            // Always fail probe and succeed failover reconnect
            when(integrationConfig.buildConnectionFactory(anyString()))
                    .thenThrow(new JMSException("down"))
                    .thenReturn(connectionFactory)
                    .thenThrow(new JMSException("down"))
                    .thenReturn(connectionFactory)
                    .thenThrow(new JMSException("down"))
                    .thenReturn(connectionFactory);

            when(connectionFactory.createConnection()).thenReturn(connection);

            invokePrivate("probeCurrentHost"); // 0 → 1
            invokePrivate("probeCurrentHost"); // 1 → 2
            invokePrivate("probeCurrentHost"); // 2 → 0 (wrap around)

            // Container must have been stopped/started 3 times
            verify(listenerContainer, times(3)).stop();
            verify(listenerContainer, times(3)).start();
        }

        @Test
        @DisplayName("should do nothing if listenerContainer is null")
        void shouldHandleNullContainer() throws Exception {
            monitor.setListenerContainer(null);

            when(integrationConfig.buildConnectionFactory(anyString()))
                    .thenThrow(new JMSException("down"));

            // must NOT throw
            invokePrivate("probeCurrentHost");
        }

        @Test
        @DisplayName("should stay on current host when probe succeeds")
        void shouldNotFailoverWhenProbeSucceeds() throws Exception {
            when(integrationConfig.buildConnectionFactory(anyString()))
                    .thenReturn(connectionFactory);
            when(connectionFactory.createConnection()).thenReturn(connection);

            invokePrivate("probeCurrentHost");

            verify(listenerContainer, never()).stop();
            verify(listenerContainer, never()).start();
        }
    }

    // -------------------------------------------------------------------------
    // Shutdown
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("shutdown()")
    class Shutdown {

        @Test
        @DisplayName("should complete without error even if monitor was never started")
        void shouldShutdownCleanly() {
            monitor.shutdown();
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private void invokePrivate(String methodName) throws Exception {
        var method = MessageListenerMonitor.class.getDeclaredMethod(methodName);
        method.setAccessible(true);
        method.invoke(monitor);
    }

    // -------------------------------------------------------------------------
    // Getter / Setter
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("getListenerContainer() should return what was set")
    void getterReturnsSetValue() {
        assertThat(monitor.getListenerContainer()).isSameAs(listenerContainer);
    }
}
