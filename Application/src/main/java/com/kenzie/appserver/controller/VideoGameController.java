package com.kenzie.appserver.controller;

import com.kenzie.appserver.controller.model.CreateVideoGameRequest;
import com.kenzie.appserver.controller.model.UpdateVideoGameRequest;
import com.kenzie.appserver.controller.model.VideoGameResponse;
import com.kenzie.appserver.service.VideoGameService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import javax.validation.Valid;

@RestController
@RequestMapping("/games")
public class VideoGameController {
    private final VideoGameService videoGameService;

    VideoGameController(VideoGameService videoGameService) {
        this.videoGameService = videoGameService;
    }

    @GetMapping("/{name}")
    public ResponseEntity<VideoGameResponse> getGameByName(@PathVariable String name) {
        return okOrNotFound(videoGameService.findByName(name));
    }

    @GetMapping("/all")
    public ResponseEntity<List<VideoGameResponse>> getAllGames() {
        return okOrNoContent(videoGameService.listAllVideoGames());
    }

    @PostMapping
    public ResponseEntity<VideoGameResponse> addGame(@Valid @RequestBody CreateVideoGameRequest request) {
        VideoGameResponse created = videoGameService.addNewVideoGame(request);
        URI location = UriComponentsBuilder.fromPath("/games/{name}")
                .buildAndExpand(created.name())
                .encode()
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{name}")
    public ResponseEntity<VideoGameResponse> updateVideoGame(@PathVariable String name,
                                                             @Valid @RequestBody UpdateVideoGameRequest request) {
        return okOrNotFound(videoGameService.updateVideoGame(name, request));
    }

    @PutMapping("/{name}/upvote")
    public ResponseEntity<VideoGameResponse> upvote(@PathVariable String name) {
        return okOrNotFound(videoGameService.addUpvote(name));
    }

    @PutMapping("/{name}/downvote")
    public ResponseEntity<VideoGameResponse> downvote(@PathVariable String name) {
        return okOrNotFound(videoGameService.addDownvote(name));
    }

    @DeleteMapping("/{name}")
    public ResponseEntity<Void> deleteGame(@PathVariable String name) {
        if (!videoGameService.deleteVideoGame(name)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/leaderboard/top5")
    public ResponseEntity<List<VideoGameResponse>> getTop5Leaderboard() {
        return okOrNoContent(videoGameService.top5RatingLeaderboard());
    }

    @GetMapping("/suggestion")
    public ResponseEntity<VideoGameResponse> getSuggestion() {
        return videoGameService.gamingSuggestion()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/leaderboard/lowToHigh")
    public ResponseEntity<List<VideoGameResponse>> getLowestToHighestLeaderboard() {
        return okOrNoContent(videoGameService.allGamesLowestToHighest());
    }

    @GetMapping("/leaderboard/highToLow")
    public ResponseEntity<List<VideoGameResponse>> getHighestToLowestLeaderboard() {
        return okOrNoContent(videoGameService.allGamesHighestToLowest());
    }

    private static <T> ResponseEntity<T> okOrNotFound(Optional<T> body) {
        return body.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    private static <T> ResponseEntity<List<T>> okOrNoContent(List<T> list) {
        return list.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(list);
    }
}
