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