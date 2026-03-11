package io.yyubin.quarkstash.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;

@ConfigMapping(prefix = "quarkstash")
public interface QuarkstashConfig {

    @WithDefault("quarkstash")
    String name();

    @WithDefault("0.1.0")
    String version();

    RuntimeConfig runtime();

    interface RuntimeConfig {
        @WithDefault("local")
        String profile();
    }
}
