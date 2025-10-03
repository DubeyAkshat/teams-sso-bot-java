package com.unifyapps.teamsbot;

import com.microsoft.bot.builder.BotFrameworkAdapter;
import com.microsoft.bot.builder.ConversationState;
import io.quarkus.runtime.Startup;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.lang.reflect.Field;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

@ApplicationScoped
@Startup
public class BotLifecycle {
    private static final Logger LOG = Logger.getLogger(BotLifecycle.class);

    @Inject
    TeamsBot bot;

    @Inject
    ConversationState conversationState;

    @Inject
    BotFrameworkAdapter adapter;

    void onStart(@Observes StartupEvent ev) {
        // Ensure Bot SDK Serialization mapper sees JavaTime module under correct CL
        ClassLoader original = Thread.currentThread().getContextClassLoader();
        try {
            Thread.currentThread().setContextClassLoader(this.getClass().getClassLoader());
            Class<?> ser = Class.forName("com.microsoft.bot.schema.Serialization", true, this.getClass().getClassLoader());
            try {
                Field f = ser.getDeclaredField("objectMapper");
                f.setAccessible(true);
                Object om = f.get(null);
                if (om instanceof ObjectMapper mapper) {
                    mapper.registerModule(new JavaTimeModule());
                    mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
                    LOG.info("Registered JavaTimeModule on Bot schema Serialization mapper");
                }
            } catch (Exception ignore) {
                LOG.warn("Could not tweak Bot schema Serialization mapper; proceeding");
            }
        } catch (ClassNotFoundException e) {
            LOG.warn("Bot schema Serialization class not found at startup");
        } finally {
            Thread.currentThread().setContextClassLoader(original);
        }
        bot.initialize(conversationState);
        bot.setAdapter(adapter);
        LOG.info("Bot initialized with adapter and conversation state");
    }
}
