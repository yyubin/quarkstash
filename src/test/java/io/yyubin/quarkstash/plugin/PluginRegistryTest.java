package io.yyubin.quarkstash.plugin;

import io.smallrye.mutiny.Multi;
import io.yyubin.quarkstash.event.Event;
import io.yyubin.quarkstash.plugin.input.InputPlugin;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PluginRegistryTest {

    @Test
    void resolvesFactoryByPluginClassAndType() {
        TestInputPluginFactory factory = new TestInputPluginFactory();
        PluginRegistry registry = new PluginRegistry(List.of(factory));

        PluginFactory<InputPlugin> resolved = registry.getRequiredFactory(InputPlugin.class, "test-input");

        assertSame(factory, resolved);
        assertEquals("test-input", resolved.type());
    }

    @Test
    void throwsForMissingFactory() {
        PluginRegistry registry = new PluginRegistry(List.of());

        assertThrows(IllegalArgumentException.class, () -> registry.getRequiredFactory(InputPlugin.class, "missing"));
    }

    private static final class TestInputPluginFactory implements PluginFactory<InputPlugin> {

        @Override
        public String type() {
            return "test-input";
        }

        @Override
        public Class<InputPlugin> pluginClass() {
            return InputPlugin.class;
        }

        @Override
        public InputPlugin create(Map<String, Object> config) {
            return new InputPlugin() {
                @Override
                public String type() {
                    return "test-input";
                }

                @Override
                public Multi<Event> stream() {
                    return Multi.createFrom().empty();
                }
            };
        }
    }
}
