package io.yyubin.quarkstash.plugin;

import java.util.Map;

public interface PluginFactory<T extends Plugin> {

    String type();

    Class<T> pluginClass();

    T create(Map<String, Object> config);
}
