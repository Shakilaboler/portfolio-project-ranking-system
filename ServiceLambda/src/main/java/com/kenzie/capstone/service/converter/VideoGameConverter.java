package com.kenzie.capstone.service.converter;

import com.kenzie.capstone.service.model.VideoGameRecord;
import com.kenzie.capstone.service.model.VideoGameRequest;
import com.kenzie.capstone.service.model.VideoGameResponse;

/**
 * Maps between the API request and response types and the DynamoDB record.
 */
public final class VideoGameConverter {

    private VideoGameConverter() {
    }

    public static VideoGameRecord fromRequestToRecord(VideoGameRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        VideoGameRecord record = new VideoGameRecord();
        record.setName(request.getName());
        record.setConsoles(request.getConsoles());
        record.setDescription(request.getDescription());
        record.setUpwardVote(request.getUpwardVote());
        record.setDownwardVote(request.getDownwardVote());
        record.setTotalVote(request.getTotalVote());
        record.setImage(request.getImage());
        return record;
    }

    public static VideoGameResponse fromRecordToResponse(VideoGameRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("record must not be null");
        }
        VideoGameResponse response = new VideoGameResponse();
        response.setConsoles(record.getConsoles());
        response.setDescription(record.getDescription());
        response.setName(record.getName());
        response.setTotalVote(record.getTotalVote());
        response.setUpwardVote(record.getUpwardVote());
        response.setDownwardVote(record.getDownwardVote());
        response.setImage(record.getImage());
        return response;
    }
}
