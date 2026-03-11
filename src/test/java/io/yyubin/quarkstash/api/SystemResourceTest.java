package io.yyubin.quarkstash.api;

import io.yyubin.quarkstash.config.QuarkstashConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SystemResourceTest {

    @Test
    void returnsBaselineSystemStatus() {
        QuarkstashConfig config = new QuarkstashConfig() {
            @Override
            public String name() {
                return "quarkstash";
            }

            @Override
            public String version() {
                return "0.1.0";
            }

            @Override
            public RuntimeConfig runtime() {
                return () -> "local";
            }
        };

        SystemResource.SystemStatusResponse response = new SystemResource(config).status();

        assertEquals("quarkstash", response.name());
        assertEquals("0.1.0", response.version());
        assertEquals("baseline-ready", response.status());
        assertEquals("local", response.profile());
    }
}
