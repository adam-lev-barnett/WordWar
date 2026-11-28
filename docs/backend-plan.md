# WordWar back-end plan

What's left to build on the back end, in the order it can be built. Each phase lists the classes it touches. Rules come from `CLAUDE.md`.

## Where things stand

| Done | Not done |
|---|---|
| Move placement, word walking, dictionary check, scoring (`GameBoard.placeMove`, `TurnProcessorImpl.processTurn`) | `Game` doesn't call the turn processor yet |
| First-move and connection rules, `commitMove` / rollback | No turn order, rack updates, exchange, pass, blanks or end of game |
| Spring scaffold: `GameController`, `GameService`, `WebSocketConfig`, `ApiExceptionHandler`, DTOs (all `TODO` bodies) | `createGame`, `submitMove` and the state response aren't filled in |
| H2 embedded database, so the app starts | Nothing is saved to it yet |

## Decisions made

- **The real score is `Game.p1Score` / `p2Score`.** Remove `Player.score`.
- **Player 1 (the game's creator) moves first.**
- **Joining starts simple:** the creator names an opponent and the game starts right away. The creator's own name comes from who sent the request (the `X-Player` header for now, the logged-in user later), not from the request body. Invites and a lobby come later (Phase 7).
- **The rest of the back end includes:** saving games in the database, real login (Spring Security), and resign/forfeit. Turn time limits are out of scope.
- **Moves arrive over REST, and state goes out over WebSocket** (`/topic/games/{gameId}`). The player is identified by the `X-Player` header until login exists.
- **An invalid submission doesn't use up the turn.** The tiles go back to the rack and the player tries again (the board has already been rolled back).
- **Resigning is an automatic loss** for the player who resigns and a win for the opponent, whatever the scores.
- **A blank in a failed move goes back to being a blank** (`' '`) when it returns to the rack.
- **Games are saved as JPA entities.**

---

## Phase 0: Fix existing bugs

These block a playable game.

- [ ] **`LetterBag.drawTiles` always throws.** It checks `tiles.isEmpty()`, but `fillBag` always empties `tiles`. It should check `bag`. Drawing from an empty bag should draw nothing instead of throwing ("draw back up to 7, or as many as remain").
- [ ] **`LetterBag` isn't shuffled at the start.** `fillBag` says "Shuffle letters before adding to bag" but doesn't, so the first draws come out in `HashMap` key order.
- [ ] **`Game.addP1Points` / `addP2Points`** add the current score to itself instead of `points`.
- [ ] **Remove `Player.score`**, now that `Game` owns the scores.
- [ ] **`ScoreCalculator`'s old `calculateScore` methods and `validateBingo`** are unused since scoring moved to `TurnProcessorImpl`. Keep or remove; only the `BINGO_*` constants are used.

## Phase 1: A turn in `Game`

Replaces the empty `Game.placeTiles(List<LetterTile>, int, int)`.

- [ ] `Game` holds a `TurnProcessor` (`TurnProcessorImpl` for standard rules), passed in when the game is created.
- [ ] Track whose turn it is. Player 1 starts.
- [ ] **Deal the opening racks:** 7 tiles each when the game is created.
- [ ] **`Game.submitMove(player, placements)`:**
  1. Reject the move if it isn't this player's turn.
  2. **Rack check:** each placement's `rackIndex` must point to a tile in this player's hand, and no index may be used twice. Build the `Submission` from the **server's** `LetterTile`s at `BoardPosition(row, col)`.
  3. `turnProcessor.processTurn(board, submission)`. An `InvalidMoveException` goes back to the caller unchanged.
  4. Add `TurnResult.points` to the player's score.
  5. Remove the played tiles from the hand, then draw back up to 7.
  6. Switch to the other player.
- [ ] Return what the API layer needs (the `TurnResult`, plus whether the game ended).

## Phase 2: The other turn actions

- [ ] **Pass:** scores 0 and switches players.
- [ ] **Exchange:** return any number of rack tiles (chosen by `rackIndex`) to the bag and draw the same number. Only allowed when the bag has at least 7 tiles. Scores 0. Uses `LetterBag.returnTile` (which reshuffles).
- [ ] **Blanks:**
  - A placement of a blank carries the letter the player chose (`MoveRequest.Placement`).
  - The server sets that letter on the blank before validating.
  - The blank keeps that letter for the rest of the game and scores 0.
  - If the move is invalid, the blank goes back to the rack as a blank again (`' '`).
- [ ] **Scoreless-turn counter:** count passes, exchanges and 0-point moves in a row, and reset it on any move that scores. Phase 3 uses it.

## Phase 3: End of game

- [ ] **End conditions** (checked after every turn):
  - the bag is empty and a player has used all their tiles; or
  - six scoreless turns in a row.
- [ ] **Final scoring:**
  - Each player subtracts the value of the tiles left on their rack.
  - A player who went out adds the other player's remaining tile values.
- [ ] **Result:** the higher score wins, and equal scores are a draw. Update each `User`'s `GameRecord` (`addWin` / `addLoss` / `addDraw`).
- [ ] **Resign / forfeit:** a player can give up on any turn. The game ends right away as an automatic loss for them and a win for the opponent, whatever the scores (`addLoss` / `addWin`).
- [ ] **Game status** (in progress / finished, the winner). Reject actions on a finished game.

## Phase 4: The API (fill in the scaffold)

- [ ] **`POST /api/games`**:
  - The creator comes from `X-Player`, and the request body names only the opponent. Change `CreateGameRequest` from `player1`/`player2` to just `opponent`.
  - Creates the `Game`, deals the racks and returns the `gameId`.
- [ ] **`GameStateResponse`:** board tiles and effects, both names and scores, whose turn it is, the number of tiles left in the bag, and the game status. **No racks**, because this goes to both players.
- [ ] **`GET /api/games/{gameId}/rack`**: the requesting player's own rack (the only way to see it).
- [ ] **`POST /api/games/{gameId}/moves`**: calls `Game.submitMove`, then `broadcast`s the new state.
- [ ] **`POST /api/games/{gameId}/exchange`**, **`/pass`** and **`/resign`**, each followed by a broadcast.
- [ ] **One request at a time per game:** two requests for the same game can arrive on different threads, so changes to a `Game` should be synchronized per game.
- [ ] **Errors:**
  - Acting out of turn → 409.
  - An unknown player for this game → 403.
  - An invalid move → 400 (already in place).
- [ ] **WebSocket allowed origins**, once the front end has its own origin.

## Phase 5: Real login (Spring Security)

- [ ] Add `spring-boot-starter-security`. Users register and log in, and passwords are stored hashed (`PasswordEncoder`).
- [ ] **Make `User` a working entity:**
  - JPA only scans `org.words.wordwar`, so either move `User` under it or add an entity scan for `user`.
  - Fix `Set<Game> activeGames`, which isn't a mapped relationship. That depends on Phase 6.
- [ ] Replace the `X-Player` header with the logged-in user everywhere. Secure the WebSocket connection too, so only the game's players can subscribe to its topic.

## Phase 6: Save games in the database

- [ ] **Map the game as JPA entities:** `Game`, `Player` (with its rack), `GameBoard` and its squares, the `LetterBag`, and the tiles. Like `User`, they need to be under `org.words.wordwar` or covered by an entity scan.
- [ ] Replace `GameService`'s in-memory map with a Spring Data repository.
- [ ] **H2 in-memory loses everything on restart.** For games to survive a restart, switch to a file-based H2 database or a real database (e.g. PostgreSQL).
- [ ] Link games to users (`User.activeGames`), so a player can list their games.

## Phase 7: More ways to join a game

- [ ] **Invite and accept:** a player invites another by username, and the game starts when the invited player accepts.
- [ ] **Open lobby / matchmaking:** players join a queue or a list of open games and get paired.

## Phase 8: Special effects

Blocked until the rules are decided (see `CLAUDE.md`, "Special effects: pending"):
- when an effect fires (before or after scoring; every tile on an effect square, or only the first);
- whether a square is used up after it fires;
- what happens to words broken by `REMOVE_WORD` or `SHUFFLE_WORD`;
- how "another player" rules work with two players;
- how effects interact with bingo, blanks and the end of the game.

When they're decided, effects that pause the turn for a player's choice (which word to remove, for example) will need a pending-choice state in `Game` and an endpoint to submit the choice. If an effect can empty the whole board, it also needs to reset `GameBoard`'s `empty` flag.

## Ongoing

- [ ] **A real word list** in `src/main/resources/mechanics/dictionary/wordList.txt`. Until then, `Dictionary` uses 25 test words.
- [ ] **The remaining `TODO` tests** in `TurnProcessorImplTest`: letter bonus before word bonus, multiple word bonuses and bingo. They need words longer than 4 letters.
- [ ] **Tests for each phase:** `Game` turn flow, the end of the game, and `GameService` / `GameController` (e.g. `@WebMvcTest`).

