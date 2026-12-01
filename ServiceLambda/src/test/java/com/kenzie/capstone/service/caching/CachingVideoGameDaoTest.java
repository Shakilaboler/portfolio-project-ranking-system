package com.kenzie.capstone.service.caching;

import com.google.gson.Gson;
import com.kenzie.capstone.service.dao.NonCachingVideoGameDao;
import com.kenzie.capstone.service.exceptions.DuplicateGameException;
import com.kenzie.capstone.service.model.VideoGameRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CachingVideoGameDaoTest {
    private static final String KEY = "VideoGameRecord::Halo";

    private CacheClient cache;
    private NonCachingVideoGameDao table;
    private CachingVideoGameDao dao;

    @BeforeEach
    void setup() {
        cache = mock(CacheClient.class);
        table = mock(NonCachingVideoGameDao.class);
        dao = new CachingVideoGameDao(cache, table);
    }

    private static VideoGameRecord halo() {
        VideoGameRecord record = new VideoGameRecord();
        record.setName("Halo");
        record.setDescription("Shooter");
        record.setConsoles(Set.of("PC"));
        record.setUpwardVote(2);
        return record;
    }

    @Test
    void findByName_cacheHit_doesNotReadTable() {
        when(cache.getValue(KEY)).thenReturn(Optional.of(new Gson().toJson(halo())));

        assertEquals(halo(), dao.findByName("Halo"));
        verify(table, never()).findByName(anyString());
    }

    @Test
    void findByName_cacheMiss_readsTableAndFillsCache() {
        // The old code called Optional.get() on an empty cache result and crashed.
        when(cache.getValue(KEY)).thenReturn(Optional.empty());
        when(table.findByName("Halo")).thenReturn(halo());

        assertEquals(halo(), dao.findByName("Halo"));
        verify(cache).setValue(eq(KEY), eq(CachingVideoGameDao.VIDEOGAME_READ_TTL), anyString());
    }

    @Test
    void findByName_missingEverywhere_returnsNullAndCachesNothing() {
        when(cache.getValue(KEY)).thenReturn(Optional.empty());

        assertNull(dao.findByName("Halo"));
        verify(cache, never()).setValue(anyString(), anyInt(), anyString());
    }

    @Test
    void findByName_corruptCacheEntry_fallsBackToTable() {
        when(cache.getValue(KEY)).thenReturn(Optional.of("{broken"));
        when(table.findByName("Halo")).thenReturn(halo());

        assertEquals(halo(), dao.findByName("Halo"));
    }

    @Test
    void add_writesTableThenCache() {
        // The old code only wrote to the cache, so new games were never saved.
        VideoGameRecord record = halo();
        when(table.addVideoGame(record)).thenReturn(record);

        dao.addVideoGame(record);

        InOrder order = inOrder(table, cache);
        order.verify(table).addVideoGame(record);
        order.verify(cache).setValue(eq(KEY), anyInt(), anyString());
    }

    @Test
    void add_duplicate_doesNotTouchCache() {
        VideoGameRecord record = halo();
        when(table.addVideoGame(record)).thenThrow(new DuplicateGameException("Halo"));

        assertThrows(DuplicateGameException.class, () -> dao.addVideoGame(record));
        verify(cache, never()).setValue(anyString(), anyInt(), anyString());
    }

    @Test
    void update_writesTableThenRefreshesCacheUnderSameKey() {
        VideoGameRecord record = halo();
        when(table.updateVideoGame(record)).thenReturn(record);

        dao.updateVideoGame(record);

        verify(table).updateVideoGame(record);
        verify(cache).setValue(eq(KEY), anyInt(), anyString());
    }

    @Test
    void delete_deletesFromTableAndInvalidatesSameKeyUsedForReads() {
        // The old code invalidated "Halo" but stored entries under "VideoGameRecord::Halo".
        VideoGameRecord record = halo();
        when(table.deleteVideoGame(record)).thenReturn(true);

        assertEquals(true, dao.deleteVideoGame(record));
        verify(table).deleteVideoGame(record);
        verify(cache).invalidate(KEY);
    }
}
