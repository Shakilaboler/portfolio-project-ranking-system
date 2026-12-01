package com.kenzie.appserver.controller.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Set;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.PositiveOrZero;

/**
 * Body of POST /games. The JSON names match what the web pages send.
 * The total vote count is not accepted from the caller. It is always up plus down.
 */
public record CreateVideoGameRequest(
        @JsonProperty("name") @NotBlank(message = "name is required") String name,
        @JsonProperty("Description") @NotBlank(message = "Description is required") String description,
        @JsonProperty("Consoles") @NotEmpty(message = "Consoles must list at least one console") Set<String> consoles,
        @JsonProperty("UpwardVote") @PositiveOrZero(message = "UpwardVote cannot be negative") int upwardVote,
        @JsonProperty("DownwardVote") @PositiveOrZero(message = "DownwardVote cannot be negative") int downwardVote,
        @JsonProperty("image") String image) {
}
