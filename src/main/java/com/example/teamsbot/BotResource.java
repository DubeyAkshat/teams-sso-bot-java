package com.example.teamsbot;

import com.microsoft.bot.builder.*;
import com.microsoft.bot.connector.authentication.CredentialProvider;
import com.microsoft.bot.connector.authentication.SimpleCredentialProvider;
import com.microsoft.bot.schema.Activity;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.util.concurrent.CompletableFuture;

@Path("/api/messages")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class BotResource {

    private static final Logger LOG = Logger.getLogger(BotResource.class);

    @Inject
    TeamsBot bot;

    @ConfigProperty(name = "bot.app-id")
    String appId;

    @ConfigProperty(name = "bot.app-password")
    String appPassword;

    @ConfigProperty(name = "bot.connection-name")
    String connectionName;

    private BotFrameworkAdapter adapter;
    private ConversationState conversationState;

    @jakarta.annotation.PostConstruct
    void init() {
        LOG.info("Initializing Bot Framework adapter");

        CredentialProvider credentials = new SimpleCredentialProvider(appId, appPassword);
        adapter = new BotFrameworkAdapter(credentials);

        MemoryStorage storage = new MemoryStorage();
        adapter.use(new TeamsSSOTokenExchangeMiddleware(storage, connectionName));

        adapter.setOnTurnError((context, exception) -> {
            LOG.error("Turn error", exception);
            return context.sendActivity("An error occurred").thenApply(r -> null);
        });

        conversationState = new ConversationState(storage);

        // Initialize bot with conversation state
        bot.initialize(conversationState);
        bot.setAdapter(adapter);

        LOG.info("Bot adapter initialized");
    }

    @POST
    public CompletableFuture<Response> processActivity(Activity activity) {
        LOG.infof("Received activity: %s from %s",
                activity.getType(),
                activity.getFrom() != null ? activity.getFrom().getName() : "unknown");

        return adapter.processActivity(
                        "", // Auth header handled internally
                        activity,
                        turnContext -> bot.onTurn(turnContext)
                                .thenCompose(v -> conversationState.saveChanges(turnContext))
                ).thenApply(invokeResponse -> Response.ok().build())
                .exceptionally(ex -> {
                    LOG.error("Error processing activity", ex);
                    return Response.serverError().entity(ex.getMessage()).build();
                });
    }
}