# WordWar back-end plan

What's left to build on the back end, in the order it can be built. Each phase lists the classes it touches. Rules come from `CLAUDE.md`.

## Thoughts
- HashMap with BoardSquare or Position → FormedWord
- 

## Where things stand

| Done | Not done |
|---|---|
| Move placement, word walking, dictionary check, scoring (`GameBoard.placeMove`, `TurnProcessorImpl.processTurn`) | `Game` doesn't call the turn processor yet |
| First-move and connection rules, rollback | No turn order, hand updates, exchange, pass, blanks or end of game |
| Spring scaffold: `GameController`, `GameService`, `WebSocketConfig`, `ApiExceptionHandler`, DTOs (all `TODO` bodies) | `createGame`, `submitMove` and the state response aren't filled in |
| All packages under `org.words.wordwar`. JPA entities `Game`, `Player`, `LetterBag`, `User`; `GameRepository` and `UserRepository`; `GameService` loads games through the repository (H2 in-memory) | Nothing is saved yet, because `createGame` is still a `TODO` |

## Decisions made

- **The real score is `Game.p1Score` / `p2Score`.** `Player` has no score.
- **Player 1 (the game's creator) moves first.**
- **Joining starts simple:** the creator names an opponent and the game starts right away. The creator's own name comes from who sent the request (the logged-in user), not from the request body. Invites and a lobby come later (Phase 7).
- **The rest of the back end includes:** saving games in the database, real login (Google OAuth 2 or phone numbers; no passwords), and resign/forfeit. Turn time limits are out of scope.
- **Moves arrive over REST, and state goes out over WebSocket** (`/topic/games/{gameId}`). The player is the logged-in user (the JWT's subject).
- **An invalid submission doesn't use up the turn.** The tiles go back to the hand and the player tries again (the board has already been rolled back).
- **Resigning is an automatic loss** for the player who resigns and a win for the opponent, whatever the scores.
- **A blank in a failed move goes back to being a blank** (`TileFactory.BLANK`, `'#'`) when it returns to the hand.
- **Games are saved as JPA entities.**
- **The turn rules live in `Game`** (and the classes it's made of). `GameService` only translates requests into game objects (game ID → `Game`, logged-in user → `Player`, `handIndex` → `LetterTile`), then saves and broadcasts.

---

## Phase 0: Fix existing bugs

These block a playable game.

- [x] **`LetterBag.drawTiles` always throws.** Fixed: it no longer throws, and returns a `boolean` saying whether the draw worked.
- [x] **`LetterBag` isn't shuffled at the start.** Fixed: `fillBag` now shuffles the bag, so a new game's bag starts random, and `shuffleTiles` is just `Collections.shuffle(bag)`.
- [x] **`Game.addP1Points` / `addP2Points`** add the current score to itself instead of `points`. Fixed.
- [x] **Remove `Player.score`**, now that `Game` owns the scores. Done.
- [x] **`ScoreCalculator`'s old `calculateScore` methods and `validateBingo`** are unused since scoring moved to `TurnProcessorImpl`. Kept for now.

## Phase 1: A turn in `Game`

- [x] **`Game` knows its rules:** it stores a `RuleSet` (`mechanics.RuleSet`), and `ruleSet.getProcessor()` gives the `TurnProcessor` (`TurnProcessorImpl` for standard rules), including after a game is loaded.
- [x] Track whose turn it is. Player 1 starts. Stored as `Game.isP1sTurn`, so it survives saving and loading.
- [ ] **Deal the opening hands:** 7 tiles each when the game is created.
- [ ] **`GameService` builds the `Submission`:** each placement's `handIndex` must point to a tile in this player's hand, and no index may be used twice; otherwise the request is rejected. The `Submission` uses the **server's** `LetterTile`s at `BoardPosition(row, col)`.
- [ ] **`Game.submitMove(player, submission)`:**
  1. Reject the move if it isn't this player's turn.
  2. **Hand check:** every tile in the submission must be in this player's hand. `LetterTile` doesn't override `equals`, so this checks for the same tile objects. It covers every caller, not just requests through `GameService`.
  3. `ruleSet.getProcessor().processTurn(board, submission)`; a valid move's tiles stay on the board. On any failure, `Game` undoes the move (`board.undoMove(submission)`), turns blanks back into `TileFactory.BLANK` (`TileFactory.revertBlank`) and rethrows, so the `InvalidMoveException` still reaches the API. *(Done.)*
  4. Add `TurnResult.points` to that player's score in `Game` (`addP1Points` / `addP2Points`).
  5. Remove the played tiles from the hand, then draw back up to 7. `drawTiles` returns `false` when the bag is empty: that's normal near the end of the game, not an error, and it feeds the end-of-game check (Phase 3).
  6. Switch to the other player. (`PLAY_TWO`, Phase 8, will need a turn with two submissions before drawing and switching, so don't assume exactly one submission per turn.)
- [ ] Return what the API layer needs (the `TurnResult`, plus whether the game ended).

## Phase 2: The other turn actions

- [x] **Pass:** scores 0 and switches players. `Game.pass(player)`.
- [x] **Exchange:** return any number of tiles from the hand (chosen by `handIndex`) to the bag and draw the same number. Only allowed when the bag has at least 7 tiles. Scores 0. Uses `LetterBag.returnTile` (which reshuffles). `Game.exchangeTiles(player, tiles)` draws the new tiles before returning the old ones. Turning `handIndex`es into tiles is left for `GameService` with the endpoint (Phase 4).
- [x] **Blanks:** `MoveRequest.Placement.blankLetter`; `GameService.buildSubmission` checks it and sets it with `TileFactory.convertBlank`.
  - A placement of a blank carries the letter the player chose (`MoveRequest.Placement`).
  - The server sets that letter on the blank before validating.
  - The blank keeps that letter for the rest of the game and scores 0.
  - If the move is invalid, the blank goes back to the hand as a blank again (`TileFactory.BLANK`).
  - An unplayed blank holds `TileFactory.BLANK` (`'#'`), not a space, so a one-character column can't trim it when it's saved.
- [x] **Consecutive-pass counter:** `Game.consecutivePasses` (`getConsecutivePasses()`). Counts passes in a row by either player, and resets on any move or exchange. Phase 3 uses it.

## Phase 3: End of game

- [ ] **End conditions** (checked after every turn):
  - the bag is empty and each player has had one more turn since it emptied (like NYT Crossplay); or
  - three passes in a row, by either player.
- **No final scoring step:** as in Crossplay, tiles left in a hand don't change either score.
- [x] **Reach each player's `User`:** `Player` keeps only the username, so the end of the game can't get to a `GameRecord` yet. Either link `Player` to its `User` (`@ManyToOne`) or look the user up by name through `UserRepository`.
- [ ] **Result:** the higher score wins, and equal scores are a draw. Update each `User`'s `GameRecord` (`addWin` / `addLoss` / `addDraw`).
- [ ] **Resign / forfeit:** a player can give up on any turn. The game ends right away as an automatic loss for them and a win for the opponent, whatever the scores (`addLoss` / `addWin`).
- [ ] **Game status** (in progress / finished, the winner). Reject actions on a finished game.
- [x] **Deleting a user:** their `Player`s are deleted with them (`User.players` cascades), and each of their unfinished games ends with the opponent winning (`addWin`). Each game is saved as a `GameHistory` and then deleted, so nothing points at the deleted players.
- [ ] **Game history:** a game that ends normally or by resign goes through the same `GameService.endGame`: `GameRecord`s, then a `GameHistory`, then the live game is deleted. Draws need `endGame` to take no winner.

## Phase 4: The API (fill in the scaffold)

- [x] **`POST /api/games`**:
  - The creator is the logged-in user, and the request body names only the opponent. Change `CreateGameRequest` from `player1`/`player2` to just `opponent`.
  - Creates the `Game`, deals the hands and returns the `gameId`.
- [ ] **`GameStateResponse`:** board tiles and effects, both names and scores, whose turn it is, the number of tiles left in the bag, and the game status. **No hands**, because this goes to both players.
- [ ] **`GET /api/games/{gameId}/hand`**: the requesting player's own hand (the only way to see it).
- [ ] **`POST /api/games/{gameId}/moves`**: calls `Game.submitMove`, then `broadcast`s the new state.
- [ ] **`POST /api/games/{gameId}/exchange`**, **`/pass`** and **`/resign`**, each followed by a broadcast.
- [ ] **One change at a time per game:** two requests for the same game can arrive at once, and each loads its own copy of the game from the database, so locking an object in memory won't help. Add a `@Version` field to `Game`: the second of two simultaneous saves then fails instead of overwriting the first, and can be answered with a 409.
- [ ] **Errors:**
  - Acting out of turn → 409.
  - An unknown player for this game → 403.
  - An invalid move → 400 (already in place).
- [ ] **WebSocket allowed origins**, once the front end has its own origin.

## Phase 5: Real login (Spring Security)

- [x] **WordWar's own JWTs** (`security` package): `POST /api/auth/login` returns a token (HS256, subject = username, 7 days by default; `wordwar.jwt.*` in `application.properties`). Every other request sends `Authorization: Bearer <token>`.
- [x] Replace the `X-Player` header with the logged-in user everywhere. Secure the WebSocket connection too, so only the game's players can subscribe to its topic (token on STOMP CONNECT, checked in `StompAuthInterceptor`).
- [x] **Who can do what:** only a game's two players can see it, live (`GET /api/games/{gameId}`) or finished (`/history`). Users can delete only their own account.
- [ ] **Admins** can delete any account (`UserService.deleteUser` has a `TODO`).
- [ ] **Proving who you are:** today knowing a username is enough to log in (`AuthService.login`). Replace it with Google OAuth 2 (check the Google ID token, then issue a WordWar token) or phone numbers (a code sent by SMS). No passwords.
- [ ] **Set `wordwar.jwt.secret`** (outside the repo) once the database survives restarts; until then a new key is made on every start.

## Phase 6: Save games in the database

- [x] **Map the game as JPA entities:** `Game`, `Player` (with its hand), `GameBoard` (only its placed tiles; the layout is rebuilt in code), the `LetterBag`, and the tiles. Everything is under `org.words.wordwar`, so JPA finds them without extra configuration.
- [x] Replace `GameService`'s in-memory map with a Spring Data repository (`GameRepository`).
- [ ] **H2 in-memory loses everything on restart.** For games to survive a restart, switch to a file-based H2 database or a real database (e.g. PostgreSQL).
- [ ] Link games to users (`User.activeGames`), so a player can list their games.

## Phase 7: More ways to join a game

- [ ] **Invite and accept:** a player invites another by username, and the game starts when the invited player accepts.
- [ ] **Open lobby / matchmaking:** players join a queue or a list of open games and get paired.

## Phase 8: Special effects

Blocked until the rules are decided (see `CLAUDE.md`, "Special effects: pending"):
- when an effect fires (before or after scoring; every tile on an effect square, or only the first);
- whether a square is used up after it fires;
- what happens to words broken by `REMOVE_WORD`;
- how "another player" rules work with two players;
- how effects interact with bingo, blanks and the end of the game.

When they're decided, effects that pause the turn for a player's choice (which word to remove, for example) will need a pending-choice state in `Game` and an endpoint to submit the choice. If an effect empties the whole board, `GameBoard.isEmpty` becomes true again, so the next move is a first move.

**`PLAY_TWO`** lets a player play two connected, valid words in a row without drawing in between. So one turn can hold two submissions: the turn flow from Phase 1 (draw, then switch players after a submit) has to wait until the second word.

## Ongoing

- [x] **A real word list** in `src/main/resources/mechanics/dictionary/wordList.txt`: ENABLE (`enable1.txt`, public domain) minus slurs, loaded at startup. `extraWords.txt` adds the 11 two-letter words ENABLE is missing, and their plurals. The goal is to match NYT Crossplay, whose list is based on the NASPA Word List 2023 (needs a NASPA license). `Dictionary` falls back to 25 test words, with a logged warning, if the file is missing or empty.
- [ ] **The remaining `TODO` tests** in `TurnProcessorImplTest`: letter bonus before word bonus, multiple word bonuses and bingo. They need words longer than 4 letters.
- [ ] **Tests for each phase:** `Game` turn flow, the end of the game, and `GameService` / `GameController` (e.g. `@WebMvcTest`).

