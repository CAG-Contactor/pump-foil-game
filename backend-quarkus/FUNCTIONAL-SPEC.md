# Funktionell Specifikation: Pump-Foil-Game Backend

## Översikt

Detta dokument beskriver datamodellen, use cases och beteende för Pump-Foil-Game backend-systemet. Systemet hanterar en tävling där deltagare (contestants) ställer sig i kö, spelar spelet och får sina resultat registrerade på en ledartavla.

---

## 1. Domänmodell - Klassdiagram

### 1.1 Domain Layer

```plantuml
@startuml Domain Model

' Styling
skinparam class {
    BackgroundColor<<ValueObject>> LightYellow
    BackgroundColor<<Entity>> LightBlue
    BackgroundColor<<Service>> LightGreen
    BackgroundColor<<Port>> LightGray
}

package "domain.model" {
    class Contestant <<Entity>> {
        - email: String {id}
        - name: String
        --
        + Contestant(email: String, name: String)
        + getEmail(): String
        + getName(): String
        + equals(other: Object): boolean
        + hashCode(): int
    }

    class QueueItem <<Entity>> {
        - timestamp: long {id}
        - contestant: Contestant
        --
        + QueueItem(timestamp: long, contestant: Contestant)
        + getTimestamp(): long
        + getContestant(): Contestant
    }

    class LeaderboardEntry <<Entity>> {
        - contestant: Contestant
        - result: GameResult
        --
        + LeaderboardEntry(contestant: Contestant, result: GameResult)
        + getContestant(): Contestant
        + getResult(): GameResult
        + updateResult(newResult: GameResult): LeaderboardEntry
    }

    class GameResult <<ValueObject>> {
        - splitTime: double
        - endTime: double
        --
        + GameResult(splitTime: double, endTime: double)
        + getSplitTime(): double
        + getEndTime(): double
        + isFasterThan(other: GameResult): boolean
    }

    enum GameStateType {
        IDLE
        IN_PROGRESS
    }

    class GameState <<ValueObject>> {
        - type: GameStateType
        - currentContestant: Optional<Contestant>
        --
        + {static} idle(): GameState
        + {static} inProgress(contestant: Contestant): GameState
        + isIdle(): boolean
        + isInProgress(): boolean
        + getCurrentContestant(): Optional<Contestant>
    }

    class GameStartedEvent <<Event>> {
        - contestant: Contestant
        - timestamp: long
    }

    class GameFinishedEvent <<Event>> {
        - result: GameResult
        - timestamp: long
    }

    class GameAbortedEvent <<Event>> {
        - timestamp: long
    }
}

package "domain.service" {
    class GameService <<Service>> {
        - currentState: GameState
        --
        + startGame(timestamp: Optional<Long>, queueRepo: QueueRepository): QueueItem
        + finishGame(result: GameResult, leaderboardRepo: LeaderboardRepository): void
        + abortGame(): void
        + getCurrentState(): GameState
    }

    class LeaderboardService <<Service>> {
        --
        + getSortedLeaderboard(repo: LeaderboardRepository): List<LeaderboardEntry>
        + updateOrAddEntry(contestant: Contestant, result: GameResult, repo: LeaderboardRepository): void
    }
}

package "domain.port" {
    interface ContestantRepository <<Port>> {
        + findAll(): List<Contestant>
        + findEnqueued(): List<Contestant>
        + findNotEnqueued(): List<Contestant>
        + findByEmail(email: String): Optional<Contestant>
        + save(contestant: Contestant): Contestant
        + delete(email: String): void
    }

    interface QueueRepository <<Port>> {
        + findAll(): List<QueueItem>
        + findByTimestamp(timestamp: long): Optional<QueueItem>
        + save(queueItem: QueueItem): QueueItem
        + delete(timestamp: long): void
        + deleteAll(): void
    }

    interface LeaderboardRepository <<Port>> {
        + findAllSortedByEndTime(): List<LeaderboardEntry>
        + findByEmail(email: String): Optional<LeaderboardEntry>
        + save(entry: LeaderboardEntry): LeaderboardEntry
        + deleteAll(): void
    }

    interface NotificationService <<Port>> {
        + notifyGameStarted(contestant: Contestant): void
        + notifyGameFinished(result: GameResult): void
        + notifyGameAborted(): void
    }
}

' Relationships
LeaderboardEntry *-- GameResult : contains
LeaderboardEntry *-- Contestant : contains
QueueItem *-- Contestant : contains
GameState *-- GameStateType : has
GameState o-- Contestant : may contain

GameService --> GameState : manages
GameService ..> QueueRepository : uses
GameService ..> LeaderboardRepository : uses
GameService ..> GameStartedEvent : emits
GameService ..> GameFinishedEvent : emits
GameService ..> GameAbortedEvent : emits

LeaderboardService ..> LeaderboardRepository : uses
LeaderboardService ..> LeaderboardEntry : creates

note right of Contestant
  **Aggregate Root**
  Identity: email
  Immutable
end note

note right of GameResult
  **Value Object**
  Immutable
  Validation: endTime >= splitTime
end note

note right of GameState
  **Value Object**
  Immutable
  Factory methods for states
end note

@enduml
```

### 1.2 Kardinalitet och Regler

| Relation | Kardinalitet | Regel |
|----------|--------------|-------|
| Contestant → QueueItem | 0..1 | En contestant kan finnas i kön max en gång |
| Contestant → LeaderboardEntry | 0..1 | En contestant kan ha max en post i ledartavlan |
| GameState → Contestant | 0..1 | Max ett spel kan vara aktivt åt gången |
| QueueItem → Contestant | 1 | Varje köpost måste ha en contestant |
| LeaderboardEntry → Contestant | 1 | Varje ledartavla-post måste ha en contestant |
| LeaderboardEntry → GameResult | 1 | Varje ledartavla-post måste ha ett resultat |

---

## 2. Use Cases

### 2.1 UC1: Lägg till Contestant

**Aktör:** System/Användare

**Precondition:**
- Email är unik (finns inte redan)
- Email och name är icke-tomma strängar

**Postcondition:**
- En ny Contestant är sparad i systemet
- Contestant finns INTE i kön automatiskt

**Sekvensdiagram:**

```plantuml
@startuml Add Contestant

actor Client
participant ContestantResource
participant ContestantAppService
participant ContestantRepository
database MongoDB

Client -> ContestantResource: POST /contestants\n{email, name}
activate ContestantResource

ContestantResource -> ContestantAppService: addContestant(dto)
activate ContestantAppService

ContestantAppService -> ContestantRepository: findByEmail(email)
activate ContestantRepository
ContestantRepository -> MongoDB: query
MongoDB --> ContestantRepository: not found
ContestantRepository --> ContestantAppService: Optional.empty()
deactivate ContestantRepository

ContestantAppService -> ContestantAppService: create Contestant entity
ContestantAppService -> ContestantRepository: save(contestant)
activate ContestantRepository
ContestantRepository -> MongoDB: insert
MongoDB --> ContestantRepository: success
ContestantRepository --> ContestantAppService: contestant
deactivate ContestantRepository

ContestantAppService --> ContestantResource: contestantDTO
deactivate ContestantAppService

ContestantResource --> Client: 200 OK\n{email, name}
deactivate ContestantResource

@enduml
```

**State Transitions:**

```plantuml
@startuml Contestant State

[*] --> NotExists : System start

NotExists --> Exists : POST /contestants
Exists --> Exists : Update name\n(not implemented)
Exists --> NotExists : DELETE /contestants/:email

note right of Exists
  Contestant kan vara:
  - I kön (enqueued)
  - Inte i kön (not enqueued)
  - På ledartavlan (has score)
end note

@enduml
```

---

### 2.2 UC2: Lägg till i Kö

**Aktör:** System/Användare

**Precondition:**
- Contestant finns i systemet
- Contestant finns INTE redan i kön

**Postcondition:**
- En ny QueueItem är skapad med current timestamp
- QueueItem pekar på Contestant
- Contestant är nu "enqueued"

**Sekvensdiagram:**

```plantuml
@startuml Add to Queue

actor Client
participant QueueResource
participant QueueAppService
participant ContestantRepository
participant QueueRepository
database MongoDB

Client -> QueueResource: POST /queue\n{email, name}
activate QueueResource

QueueResource -> QueueAppService: addToQueue(dto)
activate QueueAppService

QueueAppService -> ContestantRepository: findByEmail(email)
activate ContestantRepository
ContestantRepository -> MongoDB: query
MongoDB --> ContestantRepository: contestant found
ContestantRepository --> QueueAppService: Optional<Contestant>
deactivate ContestantRepository

alt Contestant not found
    QueueAppService -> ContestantRepository: save(new Contestant)
    activate ContestantRepository
    ContestantRepository -> MongoDB: insert
    ContestantRepository --> QueueAppService: contestant
    deactivate ContestantRepository
end

QueueAppService -> QueueAppService: timestamp = System.currentTimeMillis()
QueueAppService -> QueueAppService: create QueueItem(timestamp, contestant)

QueueAppService -> QueueRepository: save(queueItem)
activate QueueRepository
QueueRepository -> MongoDB: insert
MongoDB --> QueueRepository: success
QueueRepository --> QueueAppService: queueItem
deactivate QueueRepository

QueueAppService --> QueueResource: queueItemDTO
deactivate QueueAppService

QueueResource --> Client: 200 OK\n{timestamp, contestant}
deactivate QueueResource

@enduml
```

**State Transitions:**

```plantuml
@startuml Queue State

[*] --> Empty : System start

Empty --> HasItems : Add first contestant
HasItems --> HasItems : Add more contestants
HasItems --> Empty : Remove last contestant

state HasItems {
    [*] --> Contestant1
    Contestant1 --> Contestant2 : Add contestant
    Contestant2 --> Contestant1 : Remove contestant

    note right of Contestant1
      Sorterad efter timestamp
      (äldst först)
    end note
}

@enduml
```

---

### 2.3 UC3: Starta Spel

**Aktör:** System/Användare

**Precondition:**
- Inget spel pågår (GameState.isIdle() == true)
- Det finns minst en contestant i kön (om timestamp ej angiven)
- OM timestamp angiven: QueueItem med den timestamp:en finns

**Postcondition:**
- GameState ändrad till IN_PROGRESS
- QueueItem borttagen från kön
- GameStartedEvent emitterad
- WebSocket-notification skickad till alla klienter

**Sekvensdiagram:**

```plantuml
@startuml Start Game

actor Client
participant GameResource
participant GameAppService
participant GameService
participant QueueRepository
participant NotificationService
participant WebSocket

Client -> GameResource: POST /game-start\n[{timestamp}]
activate GameResource

GameResource -> GameAppService: startGame(Optional<timestamp>)
activate GameAppService

GameAppService -> GameService: getCurrentState()
GameService --> GameAppService: GameState.IDLE

alt timestamp provided
    GameAppService -> QueueRepository: findByTimestamp(timestamp)
else no timestamp
    GameAppService -> QueueRepository: findAll()
    GameAppService -> GameAppService: select first item (sorted by timestamp)
end

activate QueueRepository
QueueRepository --> GameAppService: Optional<QueueItem>
deactivate QueueRepository

alt QueueItem found
    GameAppService -> GameService: startGame(queueItem)
    activate GameService
    GameService -> GameService: currentState = GameState.inProgress(contestant)
    GameService --> GameAppService: queueItem
    deactivate GameService

    GameAppService -> QueueRepository: delete(queueItem.timestamp)
    activate QueueRepository
    QueueRepository --> GameAppService: success
    deactivate QueueRepository

    GameAppService -> NotificationService: notifyGameStarted(contestant)
    activate NotificationService
    NotificationService -> WebSocket: broadcast InitGame message
    WebSocket --> NotificationService: success
    deactivate NotificationService

    GameAppService --> GameResource: queueItemDTO
else No queue items
    GameAppService --> GameResource: 400 Bad Request
end

deactivate GameAppService

GameResource --> Client: 200 OK\n{timestamp, contestant}
deactivate GameResource

@enduml
```

**State Transitions:**

```plantuml
@startuml Game State Transitions

[*] --> IDLE : System start

IDLE --> IN_PROGRESS : startGame()
IN_PROGRESS --> IDLE : finishGame()
IN_PROGRESS --> IDLE : abortGame()

note right of IN_PROGRESS
  Innehåller:
  - currentContestant
  - start timestamp
end note

note left of IDLE
  Ingen aktiv spelare
  Redo för nytt spel
end note

@enduml
```

---

### 2.4 UC4: Avsluta Spel

**Aktör:** System/Användare

**Precondition:**
- Ett spel pågår (GameState.isInProgress() == true)
- GameResult är valid (endTime >= splitTime)

**Postcondition:**
- GameState återställd till IDLE
- LeaderboardEntry skapad eller uppdaterad
- OM nytt resultat är bättre: LeaderboardEntry uppdaterad
- GameFinishedEvent emitterad
- WebSocket-notification skickad

**Sekvensdiagram:**

```plantuml
@startuml Finish Game

actor Client
participant GameResource
participant GameAppService
participant GameService
participant LeaderboardService
participant LeaderboardRepository
participant NotificationService
participant WebSocket

Client -> GameResource: POST /game-finish\n{splitTime, endTime}
activate GameResource

GameResource -> GameAppService: finishGame(resultDTO)
activate GameAppService

GameAppService -> GameService: getCurrentState()
GameService --> GameAppService: GameState.IN_PROGRESS(contestant)

alt Game is in progress
    GameAppService -> GameService: finishGame(result)
    activate GameService
    GameService -> GameService: currentState = GameState.idle()
    GameService --> GameAppService: success
    deactivate GameService

    GameAppService -> LeaderboardService: updateOrAddEntry(contestant, result, repo)
    activate LeaderboardService

    LeaderboardService -> LeaderboardRepository: findByEmail(contestant.email)
    activate LeaderboardRepository
    LeaderboardRepository --> LeaderboardService: Optional<LeaderboardEntry>
    deactivate LeaderboardRepository

    alt Entry exists
        LeaderboardService -> LeaderboardService: check if new result is better
        alt New result is better
            LeaderboardService -> LeaderboardService: update entry with new result
            LeaderboardService -> LeaderboardRepository: save(updatedEntry)
        else New result is worse
            LeaderboardService -> LeaderboardService: keep existing result
        end
    else Entry does not exist
        LeaderboardService -> LeaderboardService: create new entry
        LeaderboardService -> LeaderboardRepository: save(newEntry)
    end

    activate LeaderboardRepository
    LeaderboardRepository --> LeaderboardService: saved entry
    deactivate LeaderboardRepository
    deactivate LeaderboardService

    GameAppService -> NotificationService: notifyGameFinished(result)
    activate NotificationService
    NotificationService -> WebSocket: broadcast EndGame message
    WebSocket --> NotificationService: success
    deactivate NotificationService

    GameAppService --> GameResource: success
else No game in progress
    GameAppService --> GameResource: 400 Bad Request
end

deactivate GameAppService

GameResource --> Client: 200 OK
deactivate GameResource

@enduml
```

**Leaderboard Update Logic:**

```plantuml
@startuml Leaderboard Update Decision

start

:Receive new GameResult;

if (Entry exists for contestant?) then (yes)
  :Get existing entry;
  if (new endTime < existing endTime?) then (yes)
    :Update entry with new result;
    :Save updated entry;
  else (no)
    :Keep existing result;
    :Discard new result;
  endif
else (no)
  :Create new entry;
  :Save new entry;
endif

:Return updated/new entry;

stop

@enduml
```

---

### 2.5 UC5: Avbryt Spel

**Aktör:** System/Användare

**Precondition:**
- Ett spel pågår (GameState.isInProgress() == true)

**Postcondition:**
- GameState återställd till IDLE
- INGET resultat sparat på ledartavlan
- GameAbortedEvent emitterad
- WebSocket-notification skickad

**Sekvensdiagram:**

```plantuml
@startuml Abort Game

actor Client
participant GameResource
participant GameAppService
participant GameService
participant NotificationService
participant WebSocket

Client -> GameResource: POST /game-abort
activate GameResource

GameResource -> GameAppService: abortGame()
activate GameAppService

GameAppService -> GameService: getCurrentState()
GameService --> GameAppService: GameState.IN_PROGRESS(contestant)

alt Game is in progress
    GameAppService -> GameService: abortGame()
    activate GameService
    GameService -> GameService: currentState = GameState.idle()
    GameService --> GameAppService: success
    deactivate GameService

    GameAppService -> NotificationService: notifyGameAborted()
    activate NotificationService
    NotificationService -> WebSocket: broadcast AbortGame message
    WebSocket --> NotificationService: success
    deactivate NotificationService

    GameAppService --> GameResource: success
else No game in progress
    GameAppService --> GameResource: 400 Bad Request
end

deactivate GameAppService

GameResource --> Client: 200 OK
deactivate GameResource

@enduml
```

---

### 2.6 UC6: Hämta Ledartavla

**Aktör:** System/Användare

**Precondition:**
- Ingen (tom ledartavla är valid)

**Postcondition:**
- Lista av LeaderboardEntry returnerad, sorterad efter endTime (lägst först)

**Sekvensdiagram:**

```plantuml
@startuml Get Leaderboard

actor Client
participant LeaderboardResource
participant LeaderboardAppService
participant LeaderboardService
participant LeaderboardRepository

Client -> LeaderboardResource: GET /leaderboard
activate LeaderboardResource

LeaderboardResource -> LeaderboardAppService: getLeaderboard()
activate LeaderboardAppService

LeaderboardAppService -> LeaderboardService: getSortedLeaderboard(repo)
activate LeaderboardService

LeaderboardService -> LeaderboardRepository: findAllSortedByEndTime()
activate LeaderboardRepository
LeaderboardRepository --> LeaderboardService: List<LeaderboardEntry>
deactivate LeaderboardRepository

LeaderboardService --> LeaderboardAppService: sorted entries
deactivate LeaderboardService

LeaderboardAppService --> LeaderboardResource: List<LeaderboardEntryDTO>
deactivate LeaderboardAppService

LeaderboardResource --> Client: 200 OK\n[{contestant, result}]
deactivate LeaderboardResource

@enduml
```

---

### 2.7 UC7: Ta bort Contestant

**Aktör:** System/Användare

**Precondition:**
- Contestant finns i systemet
- Contestant är INTE i ett pågående spel

**Postcondition:**
- Contestant borttagen från systemet
- OM contestant fanns i kö: QueueItem borttagen
- OM contestant fanns på ledartavla: Posten kvar MEN med tom name (Go-bug) eller tas bort (Quarkus fix)

**Sekvensdiagram:**

```plantuml
@startuml Delete Contestant

actor Client
participant ContestantResource
participant ContestantAppService
participant GameService
participant ContestantRepository
participant QueueRepository

Client -> ContestantResource: DELETE /contestants/:email
activate ContestantResource

ContestantResource -> ContestantAppService: deleteContestant(email)
activate ContestantAppService

ContestantAppService -> GameService: getCurrentState()
GameService --> ContestantAppService: currentState

alt Contestant is currently playing
    ContestantAppService --> ContestantResource: 400 Bad Request\n"Cannot delete active player"
else Contestant is not playing
    ContestantAppService -> ContestantRepository: findByEmail(email)
    activate ContestantRepository
    ContestantRepository --> ContestantAppService: Optional<Contestant>
    deactivate ContestantRepository

    alt Contestant found
        ContestantAppService -> QueueRepository: findAll()
        activate QueueRepository
        QueueRepository --> ContestantAppService: List<QueueItem>
        deactivate QueueRepository

        ContestantAppService -> ContestantAppService: filter items for this contestant

        loop for each matching queue item
            ContestantAppService -> QueueRepository: delete(timestamp)
        end

        ContestantAppService -> ContestantRepository: delete(email)
        activate ContestantRepository
        ContestantRepository --> ContestantAppService: success
        deactivate ContestantRepository

        ContestantAppService --> ContestantResource: success
    else Contestant not found
        ContestantAppService --> ContestantResource: 404 Not Found
    end
end

deactivate ContestantAppService

ContestantResource --> Client: 200 OK
deactivate ContestantResource

@enduml
```

---

## 3. Data State Transitions

### 3.1 Complete Game Flow State Machine

```plantuml
@startuml Complete Game Flow

[*] --> EmptySystem : System initialization

state EmptySystem {
    [*] --> NoContestants
    NoContestants --> HasContestants : Add contestant
}

EmptySystem --> SystemWithData : Add contestant

state SystemWithData {
    state "Contestants Exist" as CE
    state "Queue Empty" as QE
    state "Queue Has Items" as QH
    state "Game Idle" as GI
    state "Game In Progress" as GP
    state "Leaderboard Empty" as LE
    state "Leaderboard Has Entries" as LH

    [*] --> CE
    CE --> QE : Initial state
    QE --> QH : Add to queue
    QH --> QE : Remove all from queue

    GI --> GP : Start game (takes from queue)
    GP --> GI : Finish game (saves to leaderboard)
    GP --> GI : Abort game (no save)

    LE --> LH : First game finished
    LH --> LH : More games finished

    note right of GP
      Only one game can
      be in progress
    end note

    note left of LH
      Sorted by endTime
      Best score first
    end note
}

SystemWithData --> EmptySystem : Delete all contestants

@enduml
```

### 3.2 Contestant Lifecycle

```plantuml
@startuml Contestant Lifecycle

[*] --> Created : POST /contestants

state Created {
    [*] --> NotInQueue
    NotInQueue --> InQueue : POST /queue
    InQueue --> NotInQueue : DELETE /queue
    InQueue --> Playing : POST /game-start
}

Created --> Deleted : DELETE /contestants

state Playing {
    [*] --> GameActive
    GameActive --> GameCompleted : POST /game-finish
    GameActive --> GameAborted : POST /game-abort
}

GameCompleted --> HasScore : Result saved to leaderboard
GameAborted --> NoScore : No result saved

HasScore --> BetterScore : POST /game-finish\n(with better time)
BetterScore --> HasScore : Score updated
HasScore --> HasScore : POST /game-finish\n(with worse time)

Deleted --> [*]

note right of HasScore
  Score persists even if
  contestant is deleted
  (Go bug to fix in Quarkus)
end note

@enduml
```

---

## 4. WebSocket Notifications

### 4.1 Notification Flow

```plantuml
@startuml WebSocket Notification Flow

participant "WebSocket Client 1" as WS1
participant "WebSocket Client 2" as WS2
participant GameNotificationWebSocket
participant GameService
participant NotificationService

WS1 -> GameNotificationWebSocket: connect (ws://.../ws)
activate GameNotificationWebSocket
GameNotificationWebSocket -> GameNotificationWebSocket: add to sessions set
GameNotificationWebSocket --> WS1: connected
deactivate GameNotificationWebSocket

WS2 -> GameNotificationWebSocket: connect (ws://.../ws)
activate GameNotificationWebSocket
GameNotificationWebSocket -> GameNotificationWebSocket: add to sessions set
GameNotificationWebSocket --> WS2: connected
deactivate GameNotificationWebSocket

... Game events occur ...

GameService -> NotificationService: notifyGameStarted(contestant)
activate NotificationService
NotificationService -> GameNotificationWebSocket: broadcast
activate GameNotificationWebSocket

GameNotificationWebSocket -> GameNotificationWebSocket: create InitGame message\n{type, userid, name}

par Broadcast to all clients
    GameNotificationWebSocket -> WS1: send message
    GameNotificationWebSocket -> WS2: send message
end

GameNotificationWebSocket --> NotificationService: done
deactivate GameNotificationWebSocket
deactivate NotificationService

@enduml
```

### 4.2 Notification Types

```plantuml
@startuml Notification Types

class GameNotificationDTO {
    + type: String
    + userid: String (optional)
    + name: String (optional)
    + splitTime: Double (optional)
    + finishTime: Double (optional)
}

note right of GameNotificationDTO
  **InitGame**
  - type: "InitGame"
  - userid: contestant email
  - name: contestant name
  - splitTime: null
  - finishTime: null

  **EndGame**
  - type: "EndGame"
  - userid: null
  - name: null
  - splitTime: result split time
  - finishTime: result end time

  **AbortGame**
  - type: "AbortGame"
  - userid: null
  - name: null
  - splitTime: null
  - finishTime: null
end note

@enduml
```

---

## 5. Business Rules

### 5.1 Validerings-regler

| Regel | Beskrivning | Konsekvens vid brott |
|-------|-------------|---------------------|
| **BR1** | Email får inte vara null eller blank | IllegalArgumentException |
| **BR2** | Name får inte vara null (men kan vara blank för Go-kompatibilitet) | IllegalArgumentException |
| **BR3** | Email måste vara unik i systemet | 409 Conflict |
| **BR4** | Contestant kan bara finnas i kön en gång | 400 Bad Request |
| **BR5** | Endast ett spel kan pågå åt gången | 400 Bad Request |
| **BR6** | GameResult: endTime >= splitTime | IllegalArgumentException |
| **BR7** | Kan inte starta spel om kön är tom (och ingen timestamp angiven) | 400 Bad Request |
| **BR8** | Kan inte avsluta/avbryta spel om inget pågår | 400 Bad Request |
| **BR9** | Kan inte ta bort contestant som spelar just nu | 400 Bad Request |

### 5.2 Ledartavla-regler

```plantuml
@startuml Leaderboard Rules

start

:New game result received;

if (Contestant has existing score?) then (yes)
    if (New endTime < Existing endTime?) then (yes)
        :Update with new (better) score;
        :Keep best result;
    else (no)
        :Discard new (worse) score;
        :Keep existing result;
    endif
else (no)
    :Create new leaderboard entry;
    :Add to leaderboard;
endif

:Sort leaderboard by endTime ASC;
:Return sorted leaderboard;

stop

note right
  **Sorting Rule:**
  - Primary: endTime (ascending)
  - Lower time = better score
  - Position 1 = fastest time
end note

@enduml
```

### 5.3 Kö-regler

- Kön är sorterad efter timestamp (FIFO - First In, First Out)
- När spel startas utan timestamp: välj äldsta posten (lägst timestamp)
- När spel startas med timestamp: välj specifik post
- Efter spelstart: valda köposten tas bort från kön

---

## 6. Error Handling

### 6.1 HTTP Status Codes

| Status | Use Case | Exempel |
|--------|----------|---------|
| **200 OK** | Lyckad operation | GET, POST, DELETE lyckades |
| **400 Bad Request** | Ogiltig input eller ogiltigt tillstånd | Spel pågår redan, kön tom, invalid data |
| **404 Not Found** | Resurs finns inte | Contestant/QueueItem ej hittad |
| **409 Conflict** | Resurs finns redan | Contestant med email finns redan |
| **500 Internal Server Error** | Systemfel | Database error, unexpected exception |

### 6.2 Error Response Format

```json
{
  "error": "Beskrivning av felet",
  "status": 400,
  "timestamp": 1234567890,
  "path": "/api/v1/game-start"
}
```

---

## 7. Data Invariants

### 7.1 System Invariants

Dessa regler måste alltid vara sanna i systemet:

1. **GameState Invariant**: `GameService.currentState` är antingen IDLE eller IN_PROGRESS med exakt en contestant
2. **Queue Uniqueness**: Ingen contestant får förekomma mer än en gång i kön
3. **Leaderboard Uniqueness**: Varje contestant får max ha en post på ledartavlan
4. **Timestamp Uniqueness**: Varje QueueItem har unik timestamp
5. **Email Uniqueness**: Varje Contestant har unik email
6. **Result Validity**: För alla GameResult: `endTime >= splitTime`
7. **Leaderboard Best Score**: Ledartavlan innehåller alltid bästa resultatet för varje contestant

### 7.2 Invariant Verification

```plantuml
@startuml Invariant Checks

start

partition "Pre-Operation Checks" {
    :Check input validity;
    :Check business rules;
    :Check system state;
}

if (All checks pass?) then (yes)
    partition "Execute Operation" {
        :Modify state;
        :Save to database;
    }

    partition "Post-Operation Verification" {
        :Verify invariants hold;
        if (Invariants violated?) then (yes)
            :Rollback transaction;
            :Log error;
            :Return 500 error;
        else (no)
            :Commit transaction;
            :Return success;
        endif
    }
else (no)
    :Return 400/409 error;
endif

stop

@enduml
```

---

## 8. Concurrency Considerations

### 8.1 Race Conditions

Potentiella race conditions att hantera:

1. **Simultana game-start requests**: Endast en ska lyckas
2. **Queue modification under game start**: Använd transaktioner
3. **Leaderboard updates från flera trådar**: Atomiska updates

### 8.2 Locking Strategy

```plantuml
@startuml Locking Strategy

participant Thread1
participant Thread2
participant GameService
database MongoDB

Thread1 -> GameService: startGame()
activate GameService
GameService -> GameService: synchronized lock on currentState
note right: Exclusive access to game state

Thread2 -> GameService: startGame()
activate GameService
GameService -> GameService: wait for lock
note right: Blocked until Thread1 releases

GameService -> MongoDB: Remove from queue (atomic)
GameService -> GameService: Update currentState
GameService -> GameService: Release lock

GameService --> Thread1: Success
deactivate GameService

GameService -> GameService: Acquire lock
GameService -> GameService: Check state
GameService --> Thread2: Error: Game in progress
deactivate GameService

@enduml
```

---

## 9. Migreringsnoteringar (Go → Quarkus)

### 9.1 Buggar att fixa

| Go-beteende | Quarkus-förbättring |
|-------------|---------------------|
| GET /contestants returnerar 400 när tom | Returnera 200 + tom array [] |
| DELETE /queue/{nonexistent} returnerar 200 | Returnera 404 Not Found |
| Leaderboard visar "" för deleted contestant | Implementera soft delete eller cascade |

### 9.2 Funktionella förbättringar

- **Transaktionell konsistens**: Använd @Transactional för atomiska operationer
- **Validering**: Bean Validation på alla inputs
- **Felhantering**: Strukturerade felmeddelanden med context
- **Logging**: Strukturerad loggning av alla operationer
- **Metrics**: Quarkus metrics för monitoring

---

## Sammanfattning

Detta dokument beskriver den kompletta funktionella specifikationen för Pump-Foil-Game backend. Alla use cases, state transitions och business rules är dokumenterade med PlantUML-diagram för visualisering.

**Nyckelkomponenter:**
- 3 huvudentiteter (Contestant, QueueItem, LeaderboardEntry)
- 2 value objects (GameResult, GameState)
- 7 huvudsakliga use cases
- 9 business rules
- 7 system invariants

**Nästa steg:** Implementera enligt MIGRATION-TO-QUARKUS.PLAN.md och MIGRATION-TO-QUARKUS.TODO.md
