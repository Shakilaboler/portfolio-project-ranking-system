package com.kenzie.capstone.service.converter;

import com.kenzie.capstone.service.exceptions.InvalidGameException;
import com.kenzie.capstone.service.model.VideoGameRecord;
import com.kenzie.capstone.service.model.VideoGameRequest;
import com.kenzie.capstone.service.model.VideoGameResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConverterTest {
    private final JsonStringToVideoGameConverter jsonConverter = new JsonStringToVideoGameConverter();

    @Test
    void json_validBody_readsAllFields() {
        VideoGameRequest request = jsonConverter.convert("{\"name\":\"Halo\",\"description\":\"Shooter\","
                + "\"consoles\":[\"PC\",\"Xbox One\"],\"upwardVote\":3,\"downwardVote\":1,\"image\":\"img\"}");

        assertEquals("Halo", request.getName());
        assertEquals("Shooter", request.getDescription());
        assertEquals(Set.of("PC", "Xbox One"), request.getConsoles());
        assertEquals(3, request.getUpwardVote());
        assertEquals(1, request.getDownwardVote());
        assertEquals("img", request.getImage());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "null", "{not json", "[1,2]"})
    void json_badBody_isInvalidGame(String body) {
        assertThrows(InvalidGameException.class, () -> jsonConverter.convert(body));
    }

    @Test
    void recordRoundTrip_keepsEveryField() {
        VideoGameRequest request = new VideoGameRequest();
        request.setName("Halo");
        request.setDescription("Shooter");
        request.setConsoles(Set.of("PC"));
        request.setImage("img");
        request.setUpwardVote(3);
        request.setDownwardVote(1);
        request.setTotalVote(4);

        VideoGameRecord record = VideoGameConverter.fromRequestToRecord(request);
        VideoGameResponse response = VideoGameConverter.fromRecordToResponse(record);

        assertEquals("Halo", response.getName());
        assertEquals("Shooter", response.getDescription());
        assertEquals(Set.of("PC"), response.getConsoles());
        assertEquals("img", response.getImage());
        assertEquals(3, response.getUpwardVote());
        assertEquals(1, response.getDownwardVote());
        assertEquals(4, response.getTotalVote());
    }

    @Test
    void nullInputs_failFast() {
        assertThrows(IllegalArgumentException.class, () -> VideoGameConverter.fromRequestToRecord(null));
        assertThrows(IllegalArgumentException.class, () -> VideoGameConverter.fromRecordToResponse(null));
    }
}
