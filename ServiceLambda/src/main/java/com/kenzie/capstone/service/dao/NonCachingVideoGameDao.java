package com.kenzie.capstone.service.dao;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBDeleteExpression;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapper;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBSaveExpression;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBScanExpression;
import com.amazonaws.services.dynamodbv2.model.AttributeValue;
import com.amazonaws.services.dynamodbv2.model.ConditionalCheckFailedException;
import com.amazonaws.services.dynamodbv2.model.ExpectedAttributeValue;
import com.kenzie.capstone.service.exceptions.DuplicateGameException;
import com.kenzie.capstone.service.exceptions.GameNotFoundException;
import com.kenzie.capstone.service.model.VideoGameRecord;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.Map;

/**
 * Reads and writes video games straight to DynamoDB.
 */
public class NonCachingVideoGameDao implements VideoGameDao {
    private static final Logger LOG = LogManager.getLogger(NonCachingVideoGameDao.class);
    private static final String HASH_KEY = "name";

    private final DynamoDBMapper mapper;

    public NonCachingVideoGameDao(DynamoDBMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public VideoGameRecord addVideoGame(VideoGameRecord record) {
        try {
            mapper.save(record, new DynamoDBSaveExpression()
                    .withExpected(Map.of(HASH_KEY, new ExpectedAttributeValue().withExists(false))));
        } catch (ConditionalCheckFailedException e) {
            throw new DuplicateGameException(record.getName());
        }
        return record;
    }

    @Override
    public boolean deleteVideoGame(VideoGameRecord record) {
        try {
            mapper.delete(record, new DynamoDBDeleteExpression()
                    .withExpected(Map.of(HASH_KEY, mustExist(record))));
            return true;
        } catch (ConditionalCheckFailedException e) {
            LOG.info("Delete skipped, game {} was already gone", record.getName());
            return false;
        }
    }

    @Override
    public VideoGameRecord findByName(String name) {
        return mapper.load(VideoGameRecord.class, name);
    }

    @Override
    public List<VideoGameRecord> getAllGames() {
        return mapper.scan(VideoGameRecord.class, new DynamoDBScanExpression());
    }

    @Override
    public VideoGameRecord updateVideoGame(VideoGameRecord record) {
        try {
            mapper.save(record, new DynamoDBSaveExpression()
                    .withExpected(Map.of(HASH_KEY, mustExist(record))));
        } catch (ConditionalCheckFailedException e) {
            throw new GameNotFoundException(record.getName());
        }
        return record;
    }

    private static ExpectedAttributeValue mustExist(VideoGameRecord record) {
        return new ExpectedAttributeValue()
                .withValue(new AttributeValue(record.getName()))
                .withExists(true);
    }
}
