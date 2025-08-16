package org.web;

import io.muserver.Method;
import io.muserver.MuServer;
import io.muserver.MuServerBuilder;
import io.muserver.handlers.ResourceHandlerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.List;
import java.util.Map;

import static io.muserver.ContextHandlerBuilder.context;

//TIP To <b>Run</b> code, press <shortcut actionId="Run"/> or
// click the <icon src="AllIcons.Actions.Execute"/> icon in the gutter.
public class App {

    private static final Logger log = LoggerFactory.getLogger(App.class);

    private MuServer server;

    private final int port;

    private static final List<String> AUTH_WHITELIST = List.of(
            "/api/v1/sessions/login",
            "/api/v1/sessions/logout"
    );

    public App(int port) {
        this.port = port;
    }

    public void start() {
        TweetHandler tweetHandler = new TweetHandler();
        SessionHandler sessionHandler = new SessionHandler();

        this.server = MuServerBuilder.httpServer()
                .withHttpPort(port)
                .addHandler(context("web")
                        .addHandler(ResourceHandlerBuilder.fileOrClasspath("src/main/resources/web", "web")
                            .withDefaultFile("index.html")))
                .addHandler((muRequest, muResponse) -> {
                    if (AUTH_WHITELIST.contains(muRequest.relativePath())) {
                        return false; // Skip authentication for whitelisted paths
                    }
                    return sessionHandler.auth(muRequest, muResponse);
                })
                .addHandler(sessionHandler::redirect)
                .addHandler(Method.POST, "/api/v1/sessions/login", sessionHandler::login)
                .addHandler(Method.POST, "/api/v1/sessions/logout", sessionHandler::logout)
                .addHandler(Method.GET, "/api/v1/sessions/validate", sessionHandler::validate)
                .addHandler(Method.POST, "/api/v1/tweets", tweetHandler::createTweet)
                .addHandler(Method.GET, "/api/v1/tweets", tweetHandler::getAllTweets)
                .addHandler(Method.GET, "/api/v1/tweets/sse", tweetHandler::sse)
                .start();
    }

    public void stop() {
        if (this.server != null) {
            this.server.stop();
            log.info("Server stopped");
        }
    }

    public URI getUri() {
        return this.server.uri();
    }

    public static void main(String[] args) {
        final Map<String, String> settings = System.getenv();
        final int port = Integer.parseInt(settings.getOrDefault("PORT", "8080"));

        final App app = new App(port);
        app.start();
        Runtime.getRuntime().addShutdownHook(new Thread(app::stop));
        log.info("Server started at {}", app.getUri().toString());
    }
}