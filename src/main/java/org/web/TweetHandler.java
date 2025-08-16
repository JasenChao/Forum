package org.web;

import io.muserver.MuRequest;
import io.muserver.MuResponse;
import io.muserver.SsePublisher;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public class TweetHandler {
    private final List<Tweet> tweets = new CopyOnWriteArrayList<>();
    private final List<SsePublisher> ssePublishers = new CopyOnWriteArrayList<>();

    public void createTweet(MuRequest muRequest, MuResponse muResponse, Map<String, String> stringStringMap) throws IOException {
        final Session session = (Session) muRequest.attribute("session");
        final String username = session.username();
        final String message = muRequest.readBodyAsString();
        final Tweet tweet = new Tweet(username, message, Instant.now());

        tweets.add(tweet);

        for (SsePublisher ssePublisher : ssePublishers) {
            try {
                ssePublisher.send(tweet.toJson().toString());
            } catch (IOException e) {
                try {
                    ssePublisher.close();
                } catch (Exception ignored) {

                }
            }
        }

        muResponse.status(201);
        muResponse.write(tweet.toJson().toString());
    }

    public void getAllTweets(MuRequest muRequest, MuResponse muResponse, Map<String, String> stringStringMap) {
        final List<JSONObject> list = tweets.stream().map(Tweet::toJson).toList();
        final JSONArray jsonArray = new JSONArray(list);

        muResponse.status(200);
        muResponse.write(jsonArray.toString());
    }

    public void sse(MuRequest muRequest, MuResponse muResponse, Map<String, String> stringStringMap) {
        final SsePublisher ssePublisher = SsePublisher.start(muRequest, muResponse);
        ssePublishers.add(ssePublisher);
        muRequest.handleAsync().addResponseCompleteHandler(info -> ssePublishers.remove(ssePublisher));
    }
}
