package com.example.monitor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("MonitorStartupListener — Unit Tests")
class MonitorStartupListenerTest {

    @Mock
    private MessageListenerMonitor monitor;

    @InjectMocks
    private MonitorStartupListener startupListener;

    @Test
    @DisplayName("Should call monitor.startMonitoring() exactly once when application is ready")
    void shouldStartMonitorOnApplicationReady() {
        startupListener.onApplicationReady();

        verify(monitor, times(1)).startMonitoring();
    }

    @Test
    @DisplayName("Should not call startMonitoring() before event is fired")
    void shouldNotStartMonitorBeforeEvent() {
        verifyNoInteractions(monitor);
    }
}
