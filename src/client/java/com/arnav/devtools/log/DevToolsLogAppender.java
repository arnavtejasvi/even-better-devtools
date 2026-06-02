package com.arnav.devtools.log;

import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.Core;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.core.config.plugins.Plugin;

@Plugin(name = "DevToolsAppender", category = Core.CATEGORY_NAME, elementType = Appender.ELEMENT_TYPE)
public final class DevToolsLogAppender extends AbstractAppender {

    public DevToolsLogAppender() {
        super("DevToolsBuffer", null, PatternLayout.createDefaultLayout(), true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
        LogBuffer.add(new LogBuffer.LogLine(
            event.getTimeMillis(),
            event.getLevel().name(),
            abbreviate(event.getLoggerName()),
            event.getMessage().getFormattedMessage()
        ));
    }

    private static String abbreviate(String loggerName) {
        int dot = loggerName.lastIndexOf('.');
        return dot < 0 ? loggerName : loggerName.substring(dot + 1);
    }
}
