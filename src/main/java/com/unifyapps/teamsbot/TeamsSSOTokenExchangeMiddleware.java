package com.unifyapps.teamsbot;

import com.microsoft.bot.builder.*;
import com.microsoft.bot.schema.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jboss.logging.Logger;

import java.util.concurrent.CompletableFuture;

public class TeamsSSOTokenExchangeMiddleware implements Middleware {

    private static final Logger LOG = Logger.getLogger(TeamsSSOTokenExchangeMiddleware.class);
    private static final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    private final Storage storage;
    private final String connectionName;

    public TeamsSSOTokenExchangeMiddleware(Storage storage, String connectionName) {
        this.storage = storage;
        this.connectionName = connectionName;
        LOG.infof("Teams SSO middleware initialized: %s", connectionName);
    }

    @Override
    public CompletableFuture<Void> onTurn(TurnContext turnContext, NextDelegate next) {
        Activity activity = turnContext.getActivity();

        if (ActivityTypes.INVOKE.equals(activity.getType()) &&
                "signin/tokenExchange".equals(activity.getName())) {

            LOG.info("Teams SSO token exchange detected");

            try {
                JsonNode value = mapper.valueToTree(activity.getValue());
                String token = value.get("token").asText();
                String id = value.get("id").asText();

                LOG.infof("Token exchange request ID: %s", id);

                // Send success response
                InvokeResponse response = new InvokeResponse(200,
                        mapper.createObjectNode()
                                .put("id", id)
                                .put("connectionName", connectionName)
                );

                Activity responseActivity = new Activity(ActivityTypes.INVOKE_RESPONSE);
                responseActivity.setValue(response);

                return turnContext.sendActivity(responseActivity).thenApply(r -> null);

            } catch (Exception e) {
                LOG.error("Error in token exchange", e);

                InvokeResponse response = new InvokeResponse(500, null);
                Activity responseActivity = new Activity(ActivityTypes.INVOKE_RESPONSE);
                responseActivity.setValue(response);

                return turnContext.sendActivity(responseActivity).thenApply(r -> null);
            }
        }

        return next.next();
    }
}
