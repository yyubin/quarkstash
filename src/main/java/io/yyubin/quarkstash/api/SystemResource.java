package io.yyubin.quarkstash.api;

import io.yyubin.quarkstash.config.QuarkstashConfig;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/api/v1/system")
@Produces(MediaType.APPLICATION_JSON)
public class SystemResource {

    private final QuarkstashConfig config;

    public SystemResource(QuarkstashConfig config) {
        this.config = config;
    }

    @GET
    public SystemStatusResponse status() {
        return new SystemStatusResponse(
                config.name(),
                config.version(),
                "baseline-ready",
                config.runtime().profile()
        );
    }

    public record SystemStatusResponse(
            String name,
            String version,
            String status,
            String profile
    ) {
    }
}
