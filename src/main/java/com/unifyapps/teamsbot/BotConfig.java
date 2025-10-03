package com.unifyapps.teamsbot;

import com.microsoft.bot.builder.AutoSaveStateMiddleware;
import com.microsoft.bot.builder.BotFrameworkAdapter;
import com.microsoft.bot.builder.ConversationState;
import com.microsoft.bot.builder.MemoryStorage;
import com.microsoft.bot.builder.Storage;
import com.microsoft.bot.connector.authentication.SimpleCredentialProvider;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class BotConfig {

    @ConfigProperty(name = "bot.app-id")
    String appId;

    @ConfigProperty(name = "bot.app-password")
    String appPassword;

    @ConfigProperty(name = "bot.connection-name")
    String connectionName;

    @Produces
    @jakarta.inject.Singleton
    public Storage storage() {
        return new MemoryStorage();
    }

    @Produces
    @jakarta.inject.Singleton
    public ConversationState conversationState(Storage storage) {
        return new ConversationState(storage);
    }

    @Produces
    @jakarta.inject.Singleton
    public BotFrameworkAdapter adapter(Storage storage, ConversationState conversationState) {
        SimpleCredentialProvider credentials = new SimpleCredentialProvider(appId, appPassword);
        BotFrameworkAdapter adapter = new BotFrameworkAdapter(credentials);
        // Add middleware
        adapter.use(new TeamsSSOTokenExchangeMiddleware(storage, connectionName));
        // We will save state manually in the bot to avoid mapper issues.
        return adapter;
    }
}
