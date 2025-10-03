package com.unifyapps.teamsbot;

import com.microsoft.bot.builder.BotFrameworkAdapter;
import com.microsoft.bot.schema.Activity;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

@Path("/api/messages")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class MessagesResource {
    private static final Logger LOG = Logger.getLogger(MessagesResource.class);

    @Inject
    BotFrameworkAdapter adapter;

    @Inject
    TeamsBot bot;

    @POST
    public Response receive(@HeaderParam("Authorization") String authHeader, Activity activity) {
        try {
            LOG.info("Received activity of type: " + (activity == null ? "null" : activity.getType()));
            String header = authHeader == null ? "" : authHeader;
            ClassLoader original = Thread.currentThread().getContextClassLoader();
            try {
                Thread.currentThread().setContextClassLoader(this.getClass().getClassLoader());
                adapter.processActivity(header, activity, turnContext -> bot.onTurn(turnContext)).join();
            } finally {
                Thread.currentThread().setContextClassLoader(original);
            }
            return Response.ok().build();
        } catch (Exception e) {
            LOG.error("Error processing activity", e);
            return Response.serverError().entity("Failed to process activity").build();
        }
    }
}
