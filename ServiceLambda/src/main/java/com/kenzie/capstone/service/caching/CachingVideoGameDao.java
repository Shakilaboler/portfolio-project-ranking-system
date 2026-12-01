package com.kenzie.capstone.service.caching;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.kenzie.capstone.service.dao.NonCachingVideoGameDao;
import com.kenzie.capstone.service.dao.VideoGameDao;
import com.kenzie.capstone.service.model.VideoGameRecord;

import java.util.List;
import java.util.Optional;
import javax.inject.Inject;

/**
 * Read-through cache in front of {@link NonCachingVideoGameDao}.
 * Every write goes to DynamoDB first. The cache entry is then refreshed or removed,
 * so a reader never sees a value that the table does not have.
 */
public class CachingVideoGameDao implements VideoGameDao {
    static final int VIDEOGAME_READ_TTL = 24 * 60 * 60;
    private static final String VIDEO_GAME_KEY = "VideoGameRecord::%s";

    private final CacheClient cacheClient;
    private final NonCachingVideoGameDao delegate;
    private final Gson gson = new Gson();

    @Inject
    public CachingVideoGameDao(CacheClient cacheClient, NonCachingVideoGameDao delegate) {
        this.cacheClient = cacheClient;
        this.delegate = delegate;
    }

    static String cacheKey(String name) {
        return String.format(VIDEO_GAME_KEY, name);
    }

    @Override
    public VideoGameRecord addVideoGame(VideoGameRecord record) {
        VideoGameRecord saved = delegate.addVideoGame(record);
        addToCache(saved);
        return saved;
    }

    @Override
    public boolean deleteVideoGame(VideoGameRecord record) {
        boolean deleted = delegate.deleteVideoGame(record);
        cacheClient.invalidate(cacheKey(record.getName()));
        return deleted;
    }

    @Override
    public VideoGameRecord findByName(String name) {
        Optional<VideoGameRecord> cached = cacheClient.getValue(cacheKey(name)).flatMap(this::fromJson);
        if (cached.isPresent()) {
            return cached.get();
        }
        VideoGameRecord record = delegate.findByName(name);
        if (record != null) {
            addToCache(record);
        }
        return record;
    }

    @Override
    public List<VideoGameRecord> getAllGames() {
        return delegate.getAllGames();
    }

    @Override
    public VideoGameRecord updateVideoGame(VideoGameRecord record) {
        VideoGameRecord saved = delegate.updateVideoGame(record);
        addToCache(saved);
        return saved;
    }

    private void addToCache(VideoGameRecord record) {
        cacheClient.setValue(cacheKey(record.getName()), VIDEOGAME_READ_TTL, gson.toJson(record));
    }

    private Optional<VideoGameRecord> fromJson(String json) {
        try {
            return Optional.ofNullable(gson.fromJson(json, VideoGameRecord.class));
        } catch (JsonParseException e) {
            // A bad cache entry should never break a read. Fall back to the table.
            return Optional.empty();
        }
    }
}
