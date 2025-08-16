package org.web;

import io.muserver.CookieBuilder;
import io.muserver.MuHandler;
import io.muserver.MuRequest;
import io.muserver.MuResponse;

import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class SessionHandler {
    private final static String SESSION = "SESSION";
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public void login(MuRequest muRequest, MuResponse muResponse, Map<String, String> stringStringMap) throws IOException {
        final String username = muRequest.form().get("username");
        final String cookie = DataUtils.random(256);
        final String hash = DataUtils.sha256(cookie);
        final Instant expiredAt = Instant.now().plus(2, ChronoUnit.HOURS);
        final Session session = new Session(username, cookie, hash, expiredAt);

        sessions.put(hash, session);
        muResponse.addCookie(CookieBuilder.newSecureCookie()
                .withName(SESSION)
                .withPath("/")
                .withMaxAgeInSeconds(2 * 60 * 60) // 2 hours
                .withValue(cookie)
                .build());
        muResponse.status(302);
        muResponse.headers().set("Location", "/web/index.html");
    }

    public void logout(MuRequest muRequest, MuResponse muResponse, Map<String, String> stringStringMap) {
        final Optional<String> cookieOptional = muRequest.cookie(SESSION);
        if (cookieOptional.isPresent()) {
            final String hash = DataUtils.sha256(cookieOptional.get());
            sessions.remove(hash);
            muResponse.addCookie(CookieBuilder.newSecureCookie()
                    .withName(SESSION)
                    .withPath("/")
                    .withMaxAgeInSeconds(0) // Expire the cookie
                    .withValue(cookieOptional.get())
                    .build());
        }
        muResponse.status(302);
        muResponse.headers().set("Location", "/web/index.html");
    }

    public void validate(MuRequest muRequest, MuResponse muResponse, Map<String, String> stringStringMap) {
        final Object session = muRequest.attribute("session");
        if (session == null) {
            muResponse.status(401);
            muResponse.write("Session is invalid or expired");
            return;
        }

        muResponse.status(200);
        muResponse.write(((Session) session).toJSON().toString());
    }

    public boolean auth(MuRequest muRequest, MuResponse muResponse) {
        final Optional<String> cookieOptional = muRequest.cookie(SESSION);
        if (cookieOptional.isEmpty()) {
            muResponse.status(401);
            muResponse.write("Session is invalid or expired");
            return true;
        }

        final String hash = DataUtils.sha256(cookieOptional.get());
        final Session session = sessions.get(hash);
        if (session == null || session.expiredAt().isBefore(Instant.now())) {
            muResponse.status(401);
            muResponse.write("Session is invalid or expired");
            return true;
        }

        muRequest.attribute("session", session);
        return false;
    }

    public MuHandler redirect() {
        return (muRequest, muResponse) -> {
            final Object session = muRequest.attribute("session");

            if (muRequest.relativePath().equals("/")) {
                String redirectTo = (session == null) ? "/web/login.html" : "/web/index.html";
                muResponse.status(302);
                muResponse.headers().set("Location", redirectTo);
                return true;
            }
            return false;
        };
    }
}
