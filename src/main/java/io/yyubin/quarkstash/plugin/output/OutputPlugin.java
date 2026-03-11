package io.yyubin.quarkstash.plugin.output;

import io.smallrye.mutiny.Uni;
import io.yyubin.quarkstash.event.Event;
import io.yyubin.quarkstash.plugin.Plugin;

public interface OutputPlugin extends Plugin {

    Uni<Void> write(Event event);
}
