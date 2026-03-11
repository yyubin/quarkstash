package io.yyubin.quarkstash.plugin.filter;

import io.yyubin.quarkstash.event.Event;
import io.yyubin.quarkstash.plugin.Plugin;

import java.util.List;

public interface FilterPlugin extends Plugin {

    List<Event> apply(Event event);
}
