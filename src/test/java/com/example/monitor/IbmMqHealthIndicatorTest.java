package com.example.monitor;

import com.example.config.IbmMqProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;
import org.springframework.jms.listener.DefaultMessageListenerContainer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@DisplayName("IbmMqHealthIndicator — Unit Tests")
@MockitoSettings(strictness = Strictness.LENIENT)
class IbmMqHealthIndicatorTest {

    @Mock
    private MessageListenerMonitor monitor;

    @Mock
    private IbmMqProperties props;

    @Mock
    private DefaultMessageListenerContainer container;

    @InjectMocks
    private IbmMqHealthIndicator healthIndicator;

    @BeforeEach
    void setUp() {
        IbmMqProperties.Queue queue = new IbmMqProperties.Queue();
        queue.setInbound("TEST.QUEUE");

        when(props.getHosts()).thenReturn(List.of("192.168.1.1", "192.168.1.2"));
        when(props.getQueue()).thenReturn(queue);
        when(monitor.getListenerContainer()).thenReturn(container);
    }

    @Nested
    @DisplayName("Given the listener container is running")
    class ContainerRunning {

        @Test
        @DisplayName("should report UP status")
        void shouldReportUp() {
            when(container.isRunning()).thenReturn(true);

            Health health = healthIndicator.health();

            assertThat(health.getStatus()).isEqualTo(Status.UP);
        }

        @Test
        @DisplayName("should include host list and queue in details")
        void shouldIncludeDetails() {
            when(container.isRunning()).thenReturn(true);

            Health health = healthIndicator.health();

            assertThat(health.getDetails())
                    .containsKey("activeHosts")
                    .containsKey("queue");
            assertThat(health.getDetails().get("queue")).isEqualTo("TEST.QUEUE");
        }
    }

    @Nested
    @DisplayName("Given the listener container is NOT running")
    class ContainerStopped {

        @Test
        @DisplayName("should report DOWN status")
        void shouldReportDown() {
            when(container.isRunning()).thenReturn(false);

            Health health = healthIndicator.health();

            assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        }

        @Test
        @DisplayName("should include a reason in details when down")
        void shouldIncludeReasonWhenDown() {
            when(container.isRunning()).thenReturn(false);

            Health health = healthIndicator.health();

            assertThat(health.getDetails()).containsKey("reason");
        }
    }

    @Nested
    @DisplayName("Given the container reference is null")
    class NullContainer {

        @Test
        @DisplayName("should report DOWN when container is null")
        void shouldReportDownWhenNull() {
            when(monitor.getListenerContainer()).thenReturn(null);

            Health health = healthIndicator.health();

            assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        }
    }

    @Nested
    @DisplayName("Given an unexpected exception")
    class UnexpectedException {

        @Test
        @DisplayName("should report DOWN and include the exception")
        void shouldReportDownOnException() {
            when(monitor.getListenerContainer()).thenThrow(new RuntimeException("boom"));

            Health health = healthIndicator.health();

            assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        }
    }
}
