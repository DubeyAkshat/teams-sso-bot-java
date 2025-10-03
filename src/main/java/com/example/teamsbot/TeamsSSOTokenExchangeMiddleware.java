package com.example.teamsbot;

import com.microsoft.bot.builder.*;
import com.microsoft.bot.schema.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.jboss.logging.Logger;

import java.util.concurrent.CompletableFuture;

public class TeamsSSOTokenExchangeMiddleware implements Middleware {

    private static final Logger LOG = Logger.getLogger(TeamsSSOTokenExchangeMiddleware.class);
    private static final ObjectMapper mapper = new ObjectMapper();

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

            LOG.info("=== Teams SSO token exchange detected ===");

            try {
                JsonNode value = mapper.valueToTree(activity.getValue());

                if (value == null || !value.has("token")) {
                    LOG.warn("Invalid token exchange request - missing token");
                    return sendErrorResponse(turnContext, 400);
                }

                String token = value.get("token").asText();
                String id = value.has("id") ? value.get("id").asText() : "";

                LOG.infof("Token exchange request ID: %s", id);

                // Create success response
                ObjectNode responseBody = mapper.createObjectNode();
                responseBody.put("id", id);
                responseBody.put("connectionName", connectionName);

                InvokeResponse response = new InvokeResponse(200, responseBody);

                Activity responseActivity = new Activity(ActivityTypes.INVOKE_RESPONSE);
                responseActivity.setValue(response);

                return turnContext.sendActivity(responseActivity).thenApply(r -> {
                    LOG.info("Token exchange response sent successfully");
                    return null;
                });

            } catch (Exception e) {
                LOG.error("Error in token exchange", e);
                return sendErrorResponse(turnContext, 500);
            }
        }

        // Not a token exchange, continue pipeline
        return next.next();
    }

    private CompletableFuture<Void> sendErrorResponse(TurnContext turnContext, int statusCode) {
        InvokeResponse response = new InvokeResponse(statusCode, null);
        Activity responseActivity = new Activity(ActivityTypes.INVOKE_RESPONSE);
        responseActivity.setValue(response);

        return turnContext.sendActivity(responseActivity).thenApply(r -> null);
    }
}