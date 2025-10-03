package com.example.teamsbot;

import com.example.teamsbot.models.TokenResult;  // Changed from com.unifyapps
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.jboss.logging.Logger;

import java.util.Map;

@Path("/api/token")
@Produces(MediaType.APPLICATION_JSON)
public class TokenResource {

    private static final Logger LOG = Logger.getLogger(TokenResource.class);

    @Inject
    TeamsBot bot;

    @GET
    @Path("/{userId}")
    public TokenResult getToken(@PathParam("userId") String userId) {
        LOG.infof("Token request for user: %s", userId);

        try {
            return bot.getTokenForUser(userId).join();
        } catch (Exception e) {
            LOG.error("Error getting token", e);
            return TokenResult.failure("Error", e.getMessage());
        }
    }

    @GET
    @Path("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "healthy",
                "userCount", bot.getAllUserContexts().size()
        );
    }
}