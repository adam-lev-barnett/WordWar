---
name: word-war-scaffolding
description: Generates clean architectural scaffolding and real-time multiplayer networking stubs for the WordWar turn-based word game without modifying existing domain logic or implementing full MVC methods.
---

# WordWar Project Scaffolding & Realtime Networking

Provide structural project scaffolding, real-time networking stubs, and component layouts for the WordWar game without modifying existing business logic or overriding developer-managed MVC implementations.

## Core Rules & Guardrails

- **Zero Logic Modification**: Never refactor, rewrite, or alter existing domain logic or algorithms (`GameBoard`, `BoardSquare`, `LetterBag`, `ScoreCalculator`, etc.).
- **Scaffolding Only**: Do not provide filled-in implementations for game engine methods or MVC controllers. Use method stubs containing `// TODO` markers and explicit signatures.
- **Modern Vanilla CSS Only**: Strictly avoid Tailwind CSS or utility frameworks. Use Modern Vanilla CSS (CSS Variables, CSS Grid, Flexbox, native nesting, and CSS Modules).
- **Network Focus**: Limit fully guided skeleton code to the real-time multiplayer layer (WebSockets / STOMP) and frontend-backend state synchronization.

---

## 1. Backend Configuration & Dependencies (Spring Boot)

### 1.1 Maven Configuration (`pom.xml`)

Ensure dependencies include:
- `org.springframework.boot:spring-boot-starter-websocket`
- `org.springframework.boot:spring-boot-starter-data-jpa`
- `org.postgresql:postgresql` (runtime)
- `com.h2database:h2` (development/test runtime)
- `org.springframework.boot:spring-boot-starter-security` (dependency placeholder for authentication)

### 1.2 Environment Configuration (`application.properties`)

Standard connection and JPA properties:
- `spring.datasource.url`, `spring.datasource.username`, `spring.datasource.password`, `spring.datasource.driver-class-name`
- `spring.jpa.hibernate.ddl-auto=update`
- `spring.jpa.show-sql=true`

---

## 2. Backend Realtime Networking Layer

Provide skeleton classes with method signatures and `// TODO` implementation markers.

### 2.1 WebSocket Configuration (`config/WebSocketConfig.java`)

- Implement `WebSocketMessageBrokerConfigurer`.
- Annotate with `@Configuration` and `@EnableWebSocketMessageBroker`.
- Register STOMP endpoint `/ws` with allowed origin patterns (`*`) and `.withSockJS()`.
- Configure message broker:
  - Destination prefixes: `/topic` (public room broadcast) and `/queue` (private player messages).
  - Application destination prefix: `/app`.

### 2.2 WebSocket Controller Skeleton (`controller/GameWebSocketController.java`)

- Annotate with `@Controller`.
- Provide method stubs:
  - `@MessageMapping("/game/{gameId}/join")` -> Player join room event.
  - `@MessageMapping("/game/{gameId}/playMove")` -> Receive move payload and broadcast board state.
  - `@MessageMapping("/game/{gameId}/pass")` -> Pass turn event.

### 2.3 Network DTOs (`dto/`)

Define immutable transport schemas:
- `MoveRequest(String playerId, int row, int col, Direction direction, List<Character> letters)`
- `GameStateResponse(String gameId, BoardSquare[][] board, int p1Score, int p2Score, String currentTurnPlayerId, String statusMessage)`
- `GameNotification(String message, String targetPlayerId)`

---

## 3. Frontend Scaffolding (React + Vite + Modern CSS)

### 3.1 Dependencies

Configure `package.json` with:
- `@stomp/stompjs` and `sockjs-client`
- `@dnd-kit/core` and `@dnd-kit/utilities`

### 3.2 Directory Layout

```text
frontend/src/
├── styles/
│   └── variables.css          # CSS Variables for colors, tile palettes, and dimensions
├── components/
│   ├── GameView.jsx           # Root layout coordinator
│   ├── GameView.module.css
│   ├── Board/
│   │   ├── Board.jsx          # 15x15 CSS Grid container
│   │   ├── Board.module.css   # grid-template-columns: repeat(15, minmax(0, 1fr))
│   │   ├── Square.jsx         # Droppable board cell
│   │   └── Square.module.css
│   ├── Rack/
│   │   ├── Rack.jsx           # 7-tile player tray
│   │   ├── Rack.module.css
│   │   ├── Tile.jsx           # Draggable letter tile
│   │   └── Tile.module.css
│   └── Controls/
│       ├── ActionPanel.jsx    # Move submission and turn action buttons
│       ├── ActionPanel.module.css
│       ├── ScoreBoard.jsx     # Score counters and active turn display
│       └── ScoreBoard.module.css
├── hooks/
│   ├── useGameSocket.js       # STOMP client lifecycle, subscription, and emitters
│   └── useGameBoard.js        # useReducer skeleton for board state transitions
├── types/
│   └── gameTypes.js           # Enums and event payload shapes
├── App.jsx
├── App.module.css
└── main.jsx
```

### 3.3 Component & Hook Expectations

- `variables.css`: Declare custom properties for board theme tokens (`--tile-bg`, `--square-plain`, `--square-dl`, `--square-tl`, `--square-dw`, `--square-tw`, `--board-gap`).
- `Board.module.css`: Use standard responsive CSS Grid sizing:

```css
.board {
  display: grid;
  grid-template-columns: repeat(15, minmax(0, 1fr));
  grid-template-rows: repeat(15, minmax(0, 1fr));
  aspect-ratio: 1 / 1;
  width: min(90vw, 650px);
  gap: var(--board-gap, 2px);
  background: var(--board-border-color, #333);
  margin: 0 auto;
}
```

- `useGameSocket.js`: Hook managing client connection to `/ws`, subscribing to `/topic/game/{gameId}`, handling auto-reconnect, and providing stubbed `sendMove()` and `sendPass()` functions.
- `useGameBoard.js`: Stubbed reducer handling actions `PLACE_TILE`, `REVERT_MOVE`, and `SYNC_BOARD_STATE`.