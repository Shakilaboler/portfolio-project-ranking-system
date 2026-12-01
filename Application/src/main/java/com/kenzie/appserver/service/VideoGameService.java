package com.kenzie.appserver.service;

import com.kenzie.appserver.controller.model.CreateVideoGameRequest;
import com.kenzie.appserver.controller.model.UpdateVideoGameRequest;
import com.kenzie.appserver.controller.model.VideoGameResponse;
import com.kenzie.capstone.service.client.VideoGameServiceClient;
import com.kenzie.capstone.service.model.VideoGameRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Ranking and voting logic for the web app. Game data is stored by the Lambda service,
 * which this class reaches through {@link VideoGameServiceClient}.
 */
@Service
public class VideoGameService {
    static final int TOP_LEADERBOARD_SIZE = 5;
    static final int SUGGESTION_POOL_SIZE = 15;

    private final VideoGameServiceClient videoGameServiceClient;
    private final Random random;

    public VideoGameService(VideoGameServiceClient videoGameServiceClient, Random random) {
        this.videoGameServiceClient = videoGameServiceClient;
        this.random = random;
    }

    public Optional<VideoGameResponse> findByName(String name) {
        return videoGameServiceClient.getVideoGame(name).map(VideoGameService::toResponse);
    }

    /** All games, A to Z. */
    public List<VideoGameResponse> listAllVideoGames() {
        return GameRanking.byName(fetchAll());
    }

    public VideoGameResponse addNewVideoGame(CreateVideoGameRequest game) {
        VideoGameRequest request = new VideoGameRequest();
        request.setName(game.name().trim());
        request.setDescription(game.description());
        request.setConsoles(game.consoles());
        request.setImage(game.image());
        request.setUpwardVote(game.upwardVote());
        request.setDownwardVote(game.downwardVote());
        request.setTotalVote(game.upwardVote() + game.downwardVote());
        return toResponse(videoGameServiceClient.addVideoGame(request));
    }

    /**
     * Applies the changes in {@code update} to the game. Missing fields keep their stored value.
     * Empty when the game does not exist.
     */
    public Optional<VideoGameResponse> updateVideoGame(String name, UpdateVideoGameRequest update) {
        return videoGameServiceClient.getVideoGame(name).flatMap(current -> applyUpdate(current, update));
    }

    public Optional<VideoGameResponse> addUpvote(String name) {
        return vote(name, 1, 0);
    }

    public Optional<VideoGameResponse> addDownvote(String name) {
        return vote(name, 0, 1);
    }

    private Optional<VideoGameResponse> vote(String name, int up, int down) {
        return videoGameServiceClient.getVideoGame(name).flatMap(current -> applyUpdate(current,
                new UpdateVideoGameRequest(null, null,
                        current.getUpwardVote() + up, current.getDownwardVote() + down, null)));
    }

    private Optional<VideoGameResponse> applyUpdate(com.kenzie.capstone.service.model.VideoGameResponse current,
                                                    UpdateVideoGameRequest update) {
        int up = update.upwardVote() != null ? update.upwardVote() : current.getUpwardVote();
        int down = update.downwardVote() != null ? update.downwardVote() : current.getDownwardVote();

        VideoGameRequest request = new VideoGameRequest();
        request.setName(current.getName());
        request.setDescription(update.description() != null ? update.description() : current.getDescription());
        request.setConsoles(update.consoles() != null ? update.consoles() : current.getConsoles());
        request.setImage(update.image() != null ? update.image() : current.getImage());
        request.setUpwardVote(up);
        request.setDownwardVote(down);
        request.setTotalVote(up + down);
        return videoGameServiceClient.updateVideoGame(current.getName(), request).map(VideoGameService::toResponse);
    }

    /** True when the game was deleted, false when it did not exist. */
    public boolean deleteVideoGame(String name) {
        return videoGameServiceClient.deleteVideoGame(name);
    }

    public List<VideoGameResponse> top5RatingLeaderboard() {
        return GameRanking.top(fetchAll(), TOP_LEADERBOARD_SIZE);
    }

    public List<VideoGameResponse> allGamesHighestToLowest() {
        return GameRanking.highestToLowest(fetchAll());
    }

    public List<VideoGameResponse> allGamesLowestToHighest() {
        return GameRanking.lowestToHighest(fetchAll());
    }

    /**
     * A random pick from the top {@value #SUGGESTION_POOL_SIZE} ranked games, or from all games
     * when there are fewer. Empty when there are no games.
     */
    public Optional<VideoGameResponse> gamingSuggestion() {
        List<VideoGameResponse> pool = GameRanking.top(fetchAll(), SUGGESTION_POOL_SIZE);
        if (pool.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(pool.get(random.nextInt(pool.size())));
    }

    private List<VideoGameResponse> fetchAll() {
        return videoGameServiceClient.getAllVideoGames().stream()
                .map(VideoGameService::toResponse)
                .toList();
    }

    static VideoGameResponse toResponse(com.kenzie.capstone.service.model.VideoGameResponse game) {
        return new VideoGameResponse(
                game.getName(),
                game.getConsoles(),
                game.getDescription(),
                game.getUpwardVote(),
                game.getDownwardVote(),
                game.getUpwardVote() + game.getDownwardVote(),
                game.getImage());
    }
}
