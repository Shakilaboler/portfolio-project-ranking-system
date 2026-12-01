package com.kenzie.appserver.controller.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Set;

/**
 * A game as returned by the REST API. The JSON names match what the web pages read.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record VideoGameResponse(
        @JsonProperty("name") String name,
        @JsonProperty("Consoles") Set<String> consoles,
        @JsonProperty("Description") String description,
        @JsonProperty("UpwardVote") int upwardVote,
        @JsonProperty("DownwardVote") int downwardVote,
        @JsonProperty("TotalVote") int totalVote,
        @JsonProperty("image") String image) {

    /** Net score used by the leaderboards: up votes minus down votes. */
    public int score() {
        return upwardVote - downwardVote;
    }
}
