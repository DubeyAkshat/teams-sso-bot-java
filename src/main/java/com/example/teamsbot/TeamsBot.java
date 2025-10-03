package com.unifyapps.teamsbot;

import com.microsoft.bot.builder.*;
import com.microsoft.bot.dialogs.*;
import com.microsoft.bot.dialogs.prompts.OAuthPrompt;
import com.microsoft.bot.dialogs.prompts.OAuthPromptSettings;
import com.microsoft.bot.schema.*;
import com.unifyapps.teamsbot.models.TokenResult;
import com.unifyapps.teamsbot.models.UserContext;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class TeamsBot extends ActivityHandler {

    private static final Logger LOG = Logger.getLogger(TeamsBot.class);

    @ConfigProperty(name = "bot.connection-name")
    String connectionName;

    private final Map<String, UserContext> userContextMap = new ConcurrentHashMap<>();
    private BotFrameworkAdapter adapter;
    private DialogSet dialogs;
    private StatePropertyAccessor<DialogState> dialogState;
    private ConversationState conversationState;

    public TeamsBot() {
        // Default constructor for CDI
    }

    public void initialize(ConversationState convState) {
        this.conversationState = convState;
        this.dialogState = convState.createProperty("DialogState");
        this.dialogs = new DialogSet(dialogState);

        OAuthPromptSettings oauthSettings = new OAuthPromptSettings();
        oauthSettings.setConnectionName(connectionName);
        oauthSettings.setText("Please sign in to continue");
        oauthSettings.setTitle("Sign In");

        dialogs.add(new OAuthPrompt("loginPrompt", oauthSettings));
        LOG.info("TeamsBot initialized");
    }

    public void setAdapter(BotFrameworkAdapter adapter) {
        this.adapter = adapter;
    }

    @Override
    protected CompletableFuture<Void> onMessageActivity(TurnContext turnContext) {
        LOG.infof("Message from: %s", turnContext.getActivity().getFrom().getName());

        storeUserContext(turnContext);
        return runDialog(turnContext);
    }

    @Override
    protected CompletableFuture<Void> onMembersAdded(
            List<ChannelAccount> membersAdded,
            TurnContext turnContext) {

        for (ChannelAccount member : membersAdded) {
            if (!member.getId().equals(turnContext.getActivity().getRecipient().getId())) {
                turnContext.sendActivity("Welcome! Type anything to sign in with SSO.");
            }
        }
        return CompletableFuture.completedFuture(null);
    }

    private CompletableFuture<Void> runDialog(TurnContext turnContext) {
        return DialogContext.createContext(dialogs, turnContext, dialogState)
                .thenCompose(dc -> {
                    return dc.continueDialog().thenCompose(result -> {
                        if (result.getStatus() == DialogTurnStatus.EMPTY) {
                            return dc.beginDialog("loginPrompt").thenApply(r -> null);
                        } else if (result.getStatus() == DialogTurnStatus.COMPLETE) {
                            TokenResponse token = (TokenResponse) result.getResult();
                            if (token != null) {
                                LOG.infof("Token obtained (length: %d)", token.getToken().length());
                                return turnContext.sendActivity(
                                        String.format("You're signed in! Token length: %d", token.getToken().length())
                                ).thenApply(r -> null);
                            }
                        }
                        return CompletableFuture.completedFuture(null);
                    });
                });
    }

    private void storeUserContext(TurnContext turnContext) {
        String userId = turnContext.getActivity().getFrom().getId();
        String userName = turnContext.getActivity().getFrom().getName();
        ConversationReference convRef = turnContext.getActivity().getConversationReference();

        userContextMap.put(userId, new UserContext(userId, userName, convRef));
        LOG.infof("Stored context for user: %s", userId);
    }

    public CompletableFuture<TokenResult> getTokenForUser(String userId) {
        UserContext context = userContextMap.get(userId);

        if (context == null) {
            return CompletableFuture.completedFuture(
                    TokenResult.failure("No context", "User needs to interact with bot first")
            );
        }

        CompletableFuture<TokenResult> future = new CompletableFuture<>();

        adapter.continueConversation(
                System.getenv("MICROSOFT_APP_ID"),
                context.getConversationReference(),
                turnContext -> {
                    return adapter.getUserToken(turnContext, connectionName, null)
                            .thenAccept(tokenResponse -> {
                                if (tokenResponse != null && tokenResponse.getToken() != null) {
                                    future.complete(TokenResult.success(tokenResponse.getToken()));
                                } else {
                                    future.complete(TokenResult.failure("No token", "User needs to sign in"));
                                }
                            })
                            .exceptionally(ex -> {
                                future.complete(TokenResult.failure("Error", ex.getMessage()));
                                return null;
                            });
                }
        );

        return future;
    }

    public Map<String, UserContext> getAllUserContexts() {
        return userContextMap;
    }
}