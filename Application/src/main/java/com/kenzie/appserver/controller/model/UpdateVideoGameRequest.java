package com.kenzie.appserver.controller.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Set;
import javax.validation.constraints.PositiveOrZero;

/**
 * Body of PUT /games/{name}. Every field is optional. A missing field keeps its
 * stored value. The game name always comes from the URL.
 */
public record UpdateVideoGameRequest(
        @JsonProperty("Description") String description,
        @JsonProperty("Consoles") Set<String> consoles,
        @JsonProperty("UpwardVote") @PositiveOrZero(message = "UpwardVote cannot be negative") Integer upwardVote,
        @JsonProperty("DownwardVote") @PositiveOrZero(message = "DownwardVote cannot be negative") Integer downwardVote,
        @JsonProperty("image") String image) {
}
