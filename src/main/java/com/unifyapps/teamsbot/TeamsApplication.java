package com.unifyapps.teamsbot;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.annotations.QuarkusMain;
import org.jboss.logging.Logger;

@QuarkusMain
public class TeamsApplication {

    private static final Logger LOG = Logger.getLogger(TeamsApplication.class);

    public static void main(String... args) {
        LOG.info("Starting Teams SSO Bot...");
        Quarkus.run(args);
    }
}
