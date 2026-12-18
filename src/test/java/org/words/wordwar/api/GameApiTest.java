package org.words.wordwar.api;

import jakarta.websocket.ContainerProvider;
import jakarta.websocket.WebSocketContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.words.wordwar.game.Game;
import org.words.wordwar.repository.GameRepository;
import org.words.wordwar.service.GameService;
import org.words.wordwar.tiles.LetterTile;
import org.words.wordwar.tiles.TileFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The API as the front end uses it: real HTTP and WebSocket requests to a running server, with its database.
 * Each test makes its own two users, so tests don't affect each other.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GameApiTest {

    private static final String WEB_ORIGIN = "http://localhost:8081";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private GameRepository gameRepository;
    @Autowired
    private GameService gameService;
    @Autowired
    private TransactionTemplate transaction;

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = new JsonMapper();

    private String alice, bob, aliceToken, bobToken, gameId;

    @BeforeEach
    void startGame() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        alice = "alice-" + suffix;
        bob = "bob-" + suffix;
        aliceToken = signUp(alice);
        bobToken = signUp(bob);
        gameId = createGame();
    }

    // ---------- Helpers ----------

    private record Response(int status, JsonNode body) {}

    private Response send(String method, String path, String token, String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) request.header("Authorization", "Bearer " + token);
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        return new Response(response.statusCode(), response.body().isEmpty() ? null : json.readTree(response.body()));
    }

    private Response get(String path, String token) throws Exception {
        return send("GET", path, token, null);
    }

    private Response post(String path, String token, String body) throws Exception {
        return send("POST", path, token, body);
    }

    private String signUp(String username) throws Exception {
        String body = "{\"username\":\"" + username + "\"}";
        assertEquals(201, post("/api/users", null, body).status());
        return post("/api/auth/login", null, body).body().get("token").asString();
    }

    /** alice starts a game against bob, so alice moves first. */
    private String createGame() throws Exception {
        Response response = post("/api/games", aliceToken, "{\"opponent\":\"" + bob + "\"}");
        assertEquals(201, response.status());
        return response.body().get("gameId").asString();
    }

    private String game() {
        return "/api/games/" + gameId;
    }

    /** Replaces alice's dealt hand, so a test knows what can be played. */
    private void giveAlice(String letters) {
        transaction.executeWithoutResult(status -> {
            List<LetterTile> hand = gameRepository.findById(UUID.fromString(gameId)).orElseThrow().getP1().getHand();
            hand.clear();
            for (char letter : letters.toCharArray()) {
                try {
                    hand.add(TileFactory.createLetterTile(letter));
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        });
    }

    private void assertRecord(String token, int wins, int losses, int draws) throws Exception {
        JsonNode user = get("/api/users/me", token).body();
        assertEquals(List.of(wins, losses, draws),
                List.of(user.get("wins").asInt(), user.get("losses").asInt(), user.get("draws").asInt()));
    }

    // ---------- Playing ----------

    @Test
    void newGame_stateHasEverythingTheUiShows() throws Exception {
        JsonNode state = get(game(), bobToken).body();

        assertEquals("IN_PROGRESS", state.get("status").asString());
        assertEquals(alice, state.get("currentPlayer").asString());
        assertEquals(86, state.get("tilesInBag").asInt());
        assertEquals(7, state.get("player1").get("tileCount").asInt());
        assertTrue(state.get("lastTurn").isNull());
        assertTrue(state.get("finalTurnsLeft").isNull());
        assertTrue(state.get("winner").isNull());
        assertEquals(15, state.get("board").size());
    }

    @Test
    void move_isSavedAndShownToTheOpponent() throws Exception {
        giveAlice("#AT");

        Response move = post(game() + "/moves", aliceToken, """
                {"placements":[{"handIndex":0,"row":7,"col":6,"blankLetter":"C"},
                               {"handIndex":1,"row":7,"col":7},
                               {"handIndex":2,"row":7,"col":8}]}""");
        assertEquals(200, move.status());

        JsonNode state = get(game(), bobToken).body();
        assertEquals(bob, state.get("currentPlayer").asString());
        assertEquals(4, state.get("player1").get("score").asInt()); // (C0 + A1 + T1) x 2
        JsonNode blank = state.get("board").get(7).get(6);
        assertEquals("C", blank.get("letter").asString());
        assertEquals(0, blank.get("points").asInt());
        JsonNode lastTurn = state.get("lastTurn");
        assertEquals(alice, lastTurn.get("player").asString());
        assertEquals("MOVE", lastTurn.get("type").asString());
        assertEquals("CAT", lastTurn.get("words").get(0).asString());
        assertEquals(4, lastTurn.get("points").asInt());
        assertEquals(7, get(game() + "/hand", aliceToken).body().get("tiles").size());
    }

    @Test
    void invalidMove_givesTheReasonAndChangesNothing() throws Exception {
        giveAlice("CXT");

        Response move = post(game() + "/moves", aliceToken, """
                {"placements":[{"handIndex":0,"row":7,"col":6},{"handIndex":1,"row":7,"col":7}]}""");

        assertEquals(400, move.status());
        assertEquals("CX is not a word", move.body().get("error").asString());
        JsonNode state = get(game(), aliceToken).body();
        assertEquals(alice, state.get("currentPlayer").asString());
        assertTrue(state.get("board").get(7).get(6).get("letter").isNull());
        assertEquals(3, state.get("player1").get("tileCount").asInt());
    }

    @Test
    void malformedRequests_getJsonErrors() throws Exception {
        assertEquals(400, post(game() + "/moves", aliceToken, "{}").status());
        assertEquals(400, post(game() + "/moves", aliceToken, "{\"placements\":[null]}").status());
        assertEquals(400, post(game() + "/exchange", aliceToken, "{\"handIndexes\":[null]}").status());
        assertEquals(400, post(game() + "/moves", aliceToken, "not json").status());

        // send() parses every body, so an HTML error page would fail here
        Response unknownPath = get("/api/nope", aliceToken);
        assertEquals(404, unknownPath.status());
        assertNotNull(unknownPath.body().get("error"));
        assertEquals(405, send("DELETE", "/api/games", aliceToken, null).status());
    }

    // ---------- Ending ----------

    @Test
    void threePasses_finishGameAsADraw() throws Exception {
        post(game() + "/pass", aliceToken, null);
        // Read back from the database, not from the pass's own response
        assertEquals(1, get(game(), bobToken).body().get("consecutivePasses").asInt());
        post(game() + "/pass", bobToken, null);
        JsonNode last = post(game() + "/pass", aliceToken, null).body();

        assertEquals("FINISHED", last.get("status").asString());
        assertEquals("THREE_PASSES", last.get("endReason").asString());
        assertTrue(last.get("winner").isNull());
        assertTrue(last.get("currentPlayer").isNull());

        assertEquals(404, get(game(), bobToken).status());
        JsonNode history = get(game() + "/history", bobToken).body();
        assertTrue(history.get("winner").isNull());
        assertEquals("THREE_PASSES", history.get("endReason").asString());
        assertRecord(aliceToken, 0, 0, 1);
        assertRecord(bobToken, 0, 0, 1);
    }

    @Test
    void finalTurns_surviveSavingAndEndTheGame() throws Exception {
        // Empty the bag, then let alice's turn notice it
        transaction.executeWithoutResult(status -> {
            Game game = gameRepository.findById(UUID.fromString(gameId)).orElseThrow();
            while (!game.getLetterBag().isEmpty()) {
                game.getP1().getHand().clear();
                game.getLetterBag().drawTiles(game.getP1());
            }
        });
        giveAlice("CAT");
        post(game() + "/moves", aliceToken, """
                {"placements":[{"handIndex":0,"row":7,"col":6},{"handIndex":1,"row":7,"col":7},{"handIndex":2,"row":7,"col":8}]}""");
        assertEquals(2, get(game(), bobToken).body().get("finalTurnsLeft").asInt());
        post(game() + "/pass", bobToken, null);

        JsonNode last = post(game() + "/pass", aliceToken, null).body();

        assertEquals("BAG_EMPTY", last.get("endReason").asString());
        assertEquals(alice, last.get("winner").asString());
        assertRecord(aliceToken, 1, 0, 0);
        assertRecord(bobToken, 0, 1, 0);
        JsonNode history = get(game() + "/history", bobToken).body();
        assertEquals(".".repeat(6) + "CAT" + ".".repeat(6), history.get("board").get(7).asString());
    }

    @Test
    void resign_onOpponentsTurn_opponentWins() throws Exception {
        JsonNode last = post(game() + "/resign", bobToken, null).body();

        assertEquals("RESIGNED", last.get("endReason").asString());
        assertEquals(alice, last.get("winner").asString());
        assertRecord(aliceToken, 1, 0, 0);
        assertRecord(bobToken, 0, 1, 0);
        assertEquals(404, post(game() + "/pass", aliceToken, null).status());
    }

    @Test
    void deletingAUser_givesTheOpponentTheWin() throws Exception {
        assertEquals(204, send("DELETE", "/api/users/" + bob, bobToken, null).status());

        JsonNode history = get(game() + "/history", aliceToken).body();
        assertEquals(alice, history.get("winner").asString());
        assertEquals("ACCOUNT_DELETED", history.get("endReason").asString());
        assertRecord(aliceToken, 1, 0, 0);
    }

    // ---------- Lists ----------

    @Test
    void gameLists_showActiveAndFinishedGamesToBothPlayers() throws Exception {
        JsonNode active = get("/api/games", bobToken).body();
        assertEquals(1, active.size());
        assertEquals(gameId, active.get(0).get("gameId").asString());
        assertEquals(alice, active.get(0).get("opponent").asString());
        assertFalse(active.get(0).get("yourTurn").asBoolean());
        assertTrue(get("/api/games", aliceToken).body().get(0).get("yourTurn").asBoolean());
        assertEquals(0, get("/api/games/history", bobToken).body().size());

        String firstGame = gameId;
        post(game() + "/resign", bobToken, null);
        gameId = createGame();
        post(game() + "/resign", aliceToken, null);

        assertEquals(0, get("/api/games", bobToken).body().size());
        JsonNode finished = get("/api/games/history", bobToken).body();
        assertEquals(2, finished.size());
        assertEquals(gameId, finished.get(0).get("gameId").asString());
        assertEquals(firstGame, finished.get(1).get("gameId").asString());
    }

    // ---------- Access ----------

    @Test
    void outsiders_cannotSeeOrEndTheGame() throws Exception {
        String carolToken = signUp("carol-" + UUID.randomUUID());

        assertEquals(401, get(game(), null).status());
        assertEquals(403, get(game(), carolToken).status());
        assertEquals(403, get(game() + "/hand", carolToken).status());
        assertEquals(403, post(game() + "/resign", carolToken, null).status());
        assertEquals(403, post(game() + "/pass", bobToken, null).status()); // not bob's turn
        assertEquals(0, get("/api/games", carolToken).body().size());
    }

    @Test
    void cors_allowsOnlyTheConfiguredOrigin() throws Exception {
        assertEquals(WEB_ORIGIN, preflight(WEB_ORIGIN).headers().firstValue("Access-Control-Allow-Origin").orElse(null));
        assertEquals(403, preflight("http://evil.example").statusCode());
    }

    private HttpResponse<String> preflight(String origin) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + game()))
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "authorization")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    // ---------- Simultaneous changes ----------

    @Test
    void staleCopyOfAGame_cannotOverwriteANewerOne() throws Exception {
        Game stale = transaction.execute(status -> {
            Game game = gameRepository.findById(UUID.fromString(gameId)).orElseThrow();
            // Loaded now, since it's changed after the transaction is over
            game.getP1().getHand().size();
            game.getLetterBag().getTileCount();
            game.getBoard().isEmpty();
            return game;
        });
        post(game() + "/pass", aliceToken, null);

        stale.addP1Points(50);

        assertThrows(OptimisticLockingFailureException.class, () -> gameRepository.save(stale));
        assertEquals(0, get(game(), aliceToken).body().get("player1").get("score").asInt());
    }

    // ---------- WebSocket ----------

    @Test
    void webSocket_pushesSavedStateAndTheFinalResult() throws Exception {
        BlockingQueue<JsonNode> pushes = new LinkedBlockingQueue<>();
        StompSession session = connect(bobToken);
        session.subscribe("/topic/games/" + gameId, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return String.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                pushes.add(json.readTree((String) payload));
            }
        });
        Thread.sleep(300); // SUBSCRIBE has no reply, so give the server a moment to register it

        // A change that isn't saved is never announced: pushes wait for the transaction to commit
        transaction.executeWithoutResult(status -> {
            gameService.pass(UUID.fromString(gameId), alice);
            status.setRollbackOnly();
        });
        assertNull(pushes.poll(500, TimeUnit.MILLISECONDS), "pushed a change that was rolled back");

        post(game() + "/pass", aliceToken, null);
        JsonNode afterPass = pushes.poll(5, TimeUnit.SECONDS);
        assertNotNull(afterPass, "no push after a pass");
        assertEquals(bob, afterPass.get("currentPlayer").asString());

        post(game() + "/resign", aliceToken, null);
        JsonNode result = pushes.poll(5, TimeUnit.SECONDS);
        assertNotNull(result, "no push after resigning");
        assertEquals("FINISHED", result.get("status").asString());
        assertEquals(bob, result.get("winner").asString());
        session.disconnect();
    }

    private StompSession connect(String token) throws Exception {
        // A state is about 12 KB of JSON, and this Java client closes the connection over 8 KB by default
        WebSocketContainer container = ContainerProvider.getWebSocketContainer();
        container.setDefaultMaxTextMessageBufferSize(64 * 1024);
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient(container));
        client.setMessageConverter(new StringMessageConverter() {
            @Override
            protected boolean supportsMimeType(org.springframework.messaging.MessageHeaders headers) {
                return true; // the server sends JSON, which the test parses itself
            }
        });
        WebSocketHttpHeaders handshake = new WebSocketHttpHeaders();
        handshake.setOrigin(WEB_ORIGIN);
        StompHeaders login = new StompHeaders();
        login.add("Authorization", "Bearer " + token);
        return client.connectAsync("ws://localhost:" + port + "/ws", handshake, login, new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);
    }
}
