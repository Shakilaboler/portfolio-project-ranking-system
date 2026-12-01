package com.kenzie.capstone.service;

import com.kenzie.capstone.service.converter.VideoGameConverter;
import com.kenzie.capstone.service.dao.VideoGameDao;
import com.kenzie.capstone.service.exceptions.GameNotFoundException;
import com.kenzie.capstone.service.exceptions.InvalidGameException;
import com.kenzie.capstone.service.model.VideoGameRecord;
import com.kenzie.capstone.service.model.VideoGameRequest;
import com.kenzie.capstone.service.model.VideoGameResponse;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;

/**
 * Business rules for the video game Lambda functions.
 */
public class VideoGameService {
    private final VideoGameDao videoGameDao;

    @Inject
    public VideoGameService(VideoGameDao videoGameDao) {
        this.videoGameDao = videoGameDao;
    }

    public List<VideoGameResponse> getAllVideoGames() {
        return videoGameDao.getAllGames().stream()
                .map(VideoGameConverter::fromRecordToResponse)
                .toList();
    }

    public VideoGameResponse getVideoGame(String name) {
        String gameName = requireName(name);
        VideoGameRecord record = videoGameDao.findByName(gameName);
        if (record == null) {
            throw new GameNotFoundException(gameName);
        }
        return VideoGameConverter.fromRecordToResponse(record);
    }

    public VideoGameResponse addVideoGame(VideoGameRequest request) {
        if (request == null) {
            throw new InvalidGameException("Request must contain valid game information");
        }
        String gameName = requireName(request.getName());
        requireText(request.getDescription(), "Description");
        Set<String> consoles = requireConsoles(request.getConsoles());
        requireVotes(request.getUpwardVote(), request.getDownwardVote());

        VideoGameRecord record = VideoGameConverter.fromRequestToRecord(request);
        record.setName(gameName);
        record.setConsoles(consoles);
        record.setTotalVote(record.getUpwardVote() + record.getDownwardVote());
        videoGameDao.addVideoGame(record);
        return VideoGameConverter.fromRecordToResponse(record);
    }

    /**
     * Updates the game named {@code name}. Text fields left null in the request keep
     * their stored value. The total vote count is always up votes plus down votes.
     */
    public VideoGameResponse updateVideoGame(String name, VideoGameRequest request) {
        if (request == null) {
            throw new InvalidGameException("Request must contain information to update");
        }
        String gameName = requireName(name != null ? name : request.getName());
        VideoGameRecord existing = videoGameDao.findByName(gameName);
        if (existing == null) {
            throw new GameNotFoundException(gameName);
        }

        if (request.getDescription() != null) {
            existing.setDescription(requireText(request.getDescription(), "Description"));
        }
        if (request.getConsoles() != null) {
            existing.setConsoles(requireConsoles(request.getConsoles()));
        }
        if (request.getImage() != null) {
            existing.setImage(request.getImage());
        }
        requireVotes(request.getUpwardVote(), request.getDownwardVote());
        existing.setUpwardVote(request.getUpwardVote());
        existing.setDownwardVote(request.getDownwardVote());
        existing.setTotalVote(request.getUpwardVote() + request.getDownwardVote());

        return VideoGameConverter.fromRecordToResponse(videoGameDao.updateVideoGame(existing));
    }

    /** Update for callers that send the name inside the request body. */
    public VideoGameResponse updateVideoGame(VideoGameRequest request) {
        return updateVideoGame(request == null ? null : request.getName(), request);
    }

    public boolean deleteVideoGame(String name) {
        String gameName = requireName(name);
        VideoGameRecord record = videoGameDao.findByName(gameName);
        if (record == null) {
            throw new GameNotFoundException(gameName);
        }
        return videoGameDao.deleteVideoGame(record);
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidGameException("Request must contain a valid video game name");
        }
        return name.trim();
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidGameException(field + " must not be blank");
        }
        return value;
    }

    private static Set<String> requireConsoles(Set<String> consoles) {
        // DynamoDB rejects an empty string set, so check it here with a clear message.
        Set<String> cleaned = new HashSet<>();
        if (consoles != null) {
            for (String console : consoles) {
                if (console != null && !console.isBlank()) {
                    cleaned.add(console.trim());
                }
            }
        }
        if (cleaned.isEmpty()) {
            throw new InvalidGameException("A game must list at least one console");
        }
        return cleaned;
    }

    private static void requireVotes(int upwardVote, int downwardVote) {
        if (upwardVote < 0 || downwardVote < 0) {
            throw new InvalidGameException("Vote counts cannot be negative");
        }
    }
}
