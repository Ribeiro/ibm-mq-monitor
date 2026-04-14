package com.example.config;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("IbmMqProperties — Validation Tests")
class IbmMqPropertiesTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private IbmMqProperties validProperties() {
        IbmMqProperties p = new IbmMqProperties();
        p.setHost("192.168.1.1");
        p.setHosts(List.of("192.168.1.1", "192.168.1.2"));
        p.setPort(1414);
        p.setChannel("DEV.APP.SVRCONN");
        p.setQueueManager("QM1");
        p.setUser("app");
        p.setPassword("passw0rd");
        p.setMonitorIntervalSeconds(10);
        IbmMqProperties.Queue q = new IbmMqProperties.Queue();
        q.setInbound("DEV.QUEUE.1");
        p.setQueue(q);
        return p;
    }

    @Nested
    @DisplayName("Given a fully valid configuration")
    class ValidConfig {
        @Test
        @DisplayName("should have no constraint violations")
        void shouldPassValidation() {
            assertThat(validator.validate(validProperties())).isEmpty();
        }
    }

    @Nested
    @DisplayName("Given a blank host")
    class BlankHost {
        @Test
        @DisplayName("should fail @NotBlank on host")
        void shouldFailOnBlankHost() {
            IbmMqProperties p = validProperties();
            p.setHost("  ");
            assertThat(validator.validate(p))
                    .anyMatch(v -> v.getPropertyPath().toString().equals("host"));
        }
    }

    @Nested
    @DisplayName("Given an empty hosts list")
    class EmptyHosts {
        @Test
        @DisplayName("should fail @NotEmpty on hosts")
        void shouldFailOnEmptyHosts() {
            IbmMqProperties p = validProperties();
            p.setHosts(List.of());
            assertThat(validator.validate(p))
                    .anyMatch(v -> v.getPropertyPath().toString().equals("hosts"));
        }

        @Test
        @DisplayName("should fail @NotEmpty when hosts is null")
        void shouldFailOnNullHosts() {
            IbmMqProperties p = validProperties();
            p.setHosts(null);
            assertThat(validator.validate(p)).isNotEmpty();
        }
    }

    @Nested
    @DisplayName("Given an invalid port")
    class InvalidPort {
        @Test
        @DisplayName("should fail @Min(1) when port is 0")
        void shouldFailOnZeroPort() {
            IbmMqProperties p = validProperties();
            p.setPort(0);
            assertThat(validator.validate(p))
                    .anyMatch(v -> v.getPropertyPath().toString().equals("port"));
        }

        @Test
        @DisplayName("should fail @Min(1) when port is negative")
        void shouldFailOnNegativePort() {
            IbmMqProperties p = validProperties();
            p.setPort(-1);
            assertThat(validator.validate(p)).isNotEmpty();
        }
    }

    @Nested
    @DisplayName("Given blank required fields")
    class BlankRequiredFields {
        @Test
        @DisplayName("should fail @NotBlank when channel is blank")
        void shouldFailOnBlankChannel() {
            IbmMqProperties p = validProperties();
            p.setChannel("   ");
            assertThat(validator.validate(p))
                    .anyMatch(v -> v.getPropertyPath().toString().equals("channel"));
        }

        @Test
        @DisplayName("should fail @NotBlank when queueManager is null")
        void shouldFailOnNullQueueManager() {
            IbmMqProperties p = validProperties();
            p.setQueueManager(null);
            assertThat(validator.validate(p))
                    .anyMatch(v -> v.getPropertyPath().toString().equals("queueManager"));
        }
    }

    @Nested
    @DisplayName("Queue inner class validation")
    class QueueValidation {
        @Test
        @DisplayName("should fail @NotBlank when inbound queue is blank")
        void shouldFailOnBlankInboundQueue() {
            IbmMqProperties p = validProperties();
            IbmMqProperties.Queue q = new IbmMqProperties.Queue();
            q.setInbound("  ");
            p.setQueue(q);
            assertThat(validator.validate(p)).isNotEmpty();
        }
    }
}
