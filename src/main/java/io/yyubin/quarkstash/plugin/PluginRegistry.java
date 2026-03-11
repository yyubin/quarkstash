package io.yyubin.quarkstash.plugin;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class PluginRegistry {

    private final Map<Class<?>, Map<String, PluginFactory<?>>> factoriesByClass;

    public PluginRegistry(Instance<PluginFactory<?>> factories) {
        Objects.requireNonNull(factories, "factories must not be null");

        this.factoriesByClass = new ConcurrentHashMap<>();
        for (PluginFactory<?> factory : factories) {
            register(factory);
        }
    }

    PluginRegistry(List<PluginFactory<?>> factories) {
        Objects.requireNonNull(factories, "factories must not be null");
        this.factoriesByClass = new ConcurrentHashMap<>();
        for (PluginFactory<?> factory : factories) {
            register(factory);
        }
    }

    public <T extends Plugin> Optional<PluginFactory<T>> findFactory(Class<T> pluginClass, String type) {
        Objects.requireNonNull(pluginClass, "pluginClass must not be null");
        Objects.requireNonNull(type, "type must not be null");
        Map<String, PluginFactory<?>> factories = factoriesByClass.get(pluginClass);
        if (factories == null) {
            return Optional.empty();
        }
        @SuppressWarnings("unchecked")
        PluginFactory<T> factory = (PluginFactory<T>) factories.get(type);
        return Optional.ofNullable(factory);
    }

    public <T extends Plugin> PluginFactory<T> getRequiredFactory(Class<T> pluginClass, String type) {
        return findFactory(pluginClass, type)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No plugin factory registered for class=%s, type=%s".formatted(pluginClass.getSimpleName(), type)
                ));
    }

    void register(PluginFactory<?> factory) {
        Objects.requireNonNull(factory, "factory must not be null");
        factoriesByClass
                .computeIfAbsent(factory.pluginClass(), ignored -> new ConcurrentHashMap<>())
                .put(factory.type(), factory);
    }
}
