package com.kenzie.capstone.service.client;

import com.kenzie.capstone.service.client.EndpointUtility.HttpResult;
import com.kenzie.capstone.service.model.VideoGameRequest;
import com.kenzie.capstone.service.model.VideoGameResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VideoGameServiceClientTest {
    private static final String HALO_JSON = "{\"name\":\"Halo Infinite\",\"description\":\"Shooter\","
            + "\"consoles\":[\"PC\"],\"upwardVote\":3,\"downwardVote\":1,\"totalVote\":4,\"image\":\"img\"}";

    private EndpointUtility http;
    private VideoGameServiceClient client;

    @BeforeEach
    void setup() {
        http = mock(EndpointUtility.class);
        client = new VideoGameServiceClient(http);
    }

    @Test
    void getVideoGame_encodesSpacesAsPercent20() {
        when(http.get("games/Halo%20Infinite")).thenReturn(new HttpResult(200, HALO_JSON));

        VideoGameResponse game = client.getVideoGame("Halo Infinite").orElseThrow();

        assertEquals("Halo Infinite", game.getName());
        assertEquals(Set.of("PC"), game.getConsoles());
        assertEquals(4, game.getTotalVote());
    }

    @Test
    void getVideoGame_404_isEmpty() {
        when(http.get(anyString())).thenReturn(new HttpResult(404, "{\"errorType\":\"game_not_found\"}"));

        assertTrue(client.getVideoGame("Nope").isEmpty());
    }

    @Test
    void getVideoGame_serverError_throwsWithStatus() {
        when(http.get(anyString())).thenReturn(new HttpResult(500, "boom"));

        ApiGatewayException e = assertThrows(ApiGatewayException.class, () -> client.getVideoGame("Halo"));
        assertEquals(500, e.getStatusCode());
    }

    @Test
    void getAll_readsList_andToleratesExtraFields() {
        when(http.get("games/all")).thenReturn(new HttpResult(200,
                "[" + HALO_JSON.replace("}", ",\"newField\":true}") + "]"));

        List<VideoGameResponse> games = client.getAllVideoGames();

        assertEquals(1, games.size());
        assertEquals("Halo Infinite", games.get(0).getName());
    }

    @Test
    void getAll_badJson_throwsApiGatewayException() {
        when(http.get("games/all")).thenReturn(new HttpResult(200, "not json"));

        assertThrows(ApiGatewayException.class, () -> client.getAllVideoGames());
    }

    @Test
    void delete_usesHttpDeleteOnNamePath() {
        // The old client sent a POST to the literal path "games/{name}".
        when(http.delete("games/Halo%20Infinite")).thenReturn(new HttpResult(200, "true"));

        assertTrue(client.deleteVideoGame("Halo Infinite"));
        verify(http).delete("games/Halo%20Infinite");
    }

    @Test
    void delete_404_isFalse() {
        when(http.delete(anyString())).thenReturn(new HttpResult(404, "{}"));

        assertFalse(client.deleteVideoGame("Nope"));
    }

    @Test
    void add_conflict_throwsWith409() {
        when(http.post(eq("games"), anyString())).thenReturn(new HttpResult(409, "{}"));

        ApiGatewayException e = assertThrows(ApiGatewayException.class,
                () -> client.addVideoGame(new VideoGameRequest()));
        assertEquals(409, e.getStatusCode());
    }

    @Test
    void update_postsToUpdateRouteWithJsonBody() {
        when(http.post(eq("games/upvote/Halo%20Infinite"), anyString())).thenReturn(new HttpResult(200, HALO_JSON));
        VideoGameRequest request = new VideoGameRequest();
        request.setName("Halo Infinite");
        request.setUpwardVote(3);

        Optional<VideoGameResponse> updated = client.updateVideoGame("Halo Infinite", request);

        ArgumentCaptor<String> body = ArgumentCaptor.forClass(String.class);
        verify(http).post(eq("games/upvote/Halo%20Infinite"), body.capture());
        assertTrue(body.getValue().contains("\"upwardVote\":3"));
        assertTrue(updated.isPresent());
    }

    @Test
    void encodePathSegment_handlesSpecialCharacters() {
        assertEquals("Halo%20Infinite", EndpointUtility.encodePathSegment("Halo Infinite"));
        assertEquals("C%2B%2B%20Game", EndpointUtility.encodePathSegment("C++ Game"));
        assertEquals("a%2Fb", EndpointUtility.encodePathSegment("a/b"));
    }

    @Test
    void resolveEnvVars_expandsBothForms() {
        Map<String, String> env = Map.of("USER", "shakila", "REPO", "ranker");

        assertEquals("shakila-ranker", EndpointUtility.resolveEnvVars(env, "$USER-${REPO}"));
    }

    @Test
    void resolveEnvVars_missingVariable_throws() {
        assertThrows(IllegalStateException.class, () -> EndpointUtility.resolveEnvVars(Map.of(), "$NOPE"));
    }

    @Test
    void computeEnvVar_readsExportLine_andKeepsEqualsInValue() {
        Map<String, String> vars = EndpointUtility.computeEnvVar(Map.of(), "export TOKEN=a=b");

        assertEquals("a=b", vars.get("TOKEN"));
    }

    @Test
    void httpResult_successRange() {
        assertTrue(new HttpResult(204, "").isSuccess());
        assertFalse(new HttpResult(301, "").isSuccess());
        assertFalse(new HttpResult(404, "").isSuccess());
    }
}
