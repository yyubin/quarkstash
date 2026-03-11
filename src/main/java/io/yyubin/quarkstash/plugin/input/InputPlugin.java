package io.yyubin.quarkstash.plugin.input;

import io.smallrye.mutiny.Multi;
import io.yyubin.quarkstash.event.Event;
import io.yyubin.quarkstash.plugin.Plugin;

public interface InputPlugin extends Plugin {

    Multi<Event> stream();
}
