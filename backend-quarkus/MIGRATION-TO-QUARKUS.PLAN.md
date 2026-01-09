# Migration Plan: Go Backend → Quarkus 3.x med Java 25

## Översikt

Detta dokument beskriver planen för att migrera Pump-Foil-Game backend från Go till Quarkus 3.x med Java 25, enligt TDD-principer och Hexagonal Architecture.

## Fas 1: Testsvit mot Go-backend ✅ KLAR

### Status: Alla 49 tester gröna

En komplett testsvit har skapats som testar den befintliga Go-backenden. Dessa tester fungerar som "characterization tests" som dokumenterar nuvarande beteende.

**Teststruktur:**
- `ContestantApiTest` (9 tester): CRUD-operationer för contestants
- `QueueApiTest` (6 tester): Köhantering och filtrering
- `GameApiTest` (10 tester): Spellivscykel (start, finish, abort)
- `LeaderboardApiTest` (7 tester): Ledartavla med sortering och uppdateringar
- `FullGameFlowIntegrationTest` (11 tester): Komplett spelflöde
- `WebSocketApiTest` (6 tester): WebSocket-notifieringar

**Teknisk stack för tester:**
- Java 25 med Records för immutable DTOs
- RestAssured för REST API-testning
- Jakarta WebSocket Client för WebSocket-testning
- JUnit 5 med @QuarkusTest
- AssertJ för fluent assertions
- MongoDB direktanslutning (localhost:27017)

### Dokumenterade Go-backend buggar

Dessa ska fixas i Quarkus-implementationen:

1. **GET /contestants med tom databas**
   - **Nuvarande:** Returnerar 400 med `{"error":"invalid filter"}`
   - **Önskat:** Returnera 200 med tom array `[]`

2. **DELETE /queue/{timestamp} för icke-existerande post**
   - **Nuvarande:** Returnerar 200
   - **Önskat:** Returnera 404 Not Found

3. **Contestant.name i leaderboard efter deletion**
   - **Nuvarande:** Returnerar tom sträng `""` för name
   - **Önskat:** Implementera soft delete eller cascade delete

---

## Fas 2: Quarkus-implementation med TDD

### Arkitektur: Hexagonal Architecture (Ports & Adapters)

```
src/main/java/se/pumfoilgame/
├── domain/                          # Domänlager (inga yttre beroenden)
│   ├── model/                       # Entiteter och Value Objects
│   │   ├── Contestant.java          # Entity - unik identitet (email)
│   │   ├── QueueItem.java           # Entity - kö-post med timestamp
│   │   ├── LeaderboardEntry.java    # Entity - ledartavla-post
│   │   ├── GameResult.java          # Value Object - immutable resultat
│   │   └── GameState.java           # Value Object - spelstatus (enum-liknande)
│   ├── service/                     # Domain Services
│   │   ├── GameService.java         # Spellogik (start, finish, abort)
│   │   └── LeaderboardService.java  # Ledartavla-logik (sortering, uppdatering)
│   └── port/                        # Portar (interfaces mot utsidan)
│       ├── ContestantRepository.java
│       ├── QueueRepository.java
│       ├── LeaderboardRepository.java
│       └── NotificationService.java
│
├── application/                     # Applikationslager (use case orchestration)
│   ├── ContestantApplicationService.java
│   ├── QueueApplicationService.java
│   ├── GameApplicationService.java
│   └── LeaderboardApplicationService.java
│
├── infrastructure/                  # Infrastrukturlager (tekniska adapters)
│   ├── persistence/                 # MongoDB implementation
│   │   ├── entity/                  # MongoDB entities med Panache
│   │   │   ├── ContestantEntity.java
│   │   │   ├── QueueItemEntity.java
│   │   │   └── LeaderboardEntryEntity.java
│   │   ├── repository/              # Repository implementations
│   │   │   ├── MongoContestantRepository.java
│   │   │   ├── MongoQueueRepository.java
│   │   │   └── MongoLeaderboardRepository.java
│   │   └── mapper/                  # Domain ↔ Entity mappers
│   │       ├── ContestantMapper.java
│   │       ├── QueueItemMapper.java
│   │       └── LeaderboardEntryMapper.java
│   ├── websocket/                   # WebSocket adapter
│   │   └── GameNotificationWebSocket.java
│   └── rest/                        # REST API adapter
│       ├── ContestantResource.java
│       ├── QueueResource.java
│       ├── GameResource.java
│       └── LeaderboardResource.java
│
└── config/                          # Konfiguration och CDI setup
    ├── ApplicationConfig.java
    └── ExceptionMappers.java
```

### Implementation-ordning (TDD-driven)

#### Steg 1: Domänmodell (Domain Layer)

**Entities:**
- `Contestant` - Unik identitet via email
  - email: String (identifier)
  - name: String
  - Validering: email not blank, name not blank

- `QueueItem` - Kö-post
  - timestamp: long (identifier)
  - contestant: Contestant

- `LeaderboardEntry` - Ledartavla-post
  - contestant: Contestant
  - result: GameResult

**Value Objects:**
- `GameResult` - Immutable resultat
  - splitTime: double
  - endTime: double
  - Validering: endTime >= splitTime

- `GameState` - Spelstatus
  - IDLE: Inget spel pågår
  - IN_PROGRESS: Spel pågår med specifik contestant
  - Innehåller: currentContestant (optional)

**Domain Events:**
- `GameStartedEvent`
- `GameFinishedEvent`
- `GameAbortedEvent`

#### Steg 2: Repository Ports (Domain Layer)

Definiera interfaces utan implementationer:

```java
public interface ContestantRepository {
    List<Contestant> findAll();
    List<Contestant> findEnqueued();
    List<Contestant> findNotEnqueued();
    Optional<Contestant> findByEmail(String email);
    Contestant save(Contestant contestant);
    void delete(String email);
}

public interface QueueRepository {
    List<QueueItem> findAll();
    Optional<QueueItem> findByTimestamp(long timestamp);
    QueueItem save(QueueItem queueItem);
    void delete(long timestamp);
    void deleteAll();
}

public interface LeaderboardRepository {
    List<LeaderboardEntry> findAllSortedByEndTime();
    Optional<LeaderboardEntry> findByEmail(String email);
    LeaderboardEntry save(LeaderboardEntry entry);
    void deleteAll();
}

public interface NotificationService {
    void notifyGameStarted(Contestant contestant);
    void notifyGameFinished(GameResult result);
    void notifyGameAborted();
}
```

#### Steg 3: MongoDB Entities & Repositories (Infrastructure Layer)

**Panache Entities:**
```java
@MongoEntity(collection = "contestants")
public class ContestantEntity extends PanacheMongoEntity {
    public String email;
    public String name;
}
```

**Repository Implementations:**
- Implementera port-interfaces
- Använd Panache för queries
- Mappa mellan domain model och entities

**Mappers:**
- Stateless mapper-klasser
- Funktionella mappings (domain ↔ entity)

#### Steg 4: Domain Services (Domain Layer)

**GameService:**
```java
@ApplicationScoped
public class GameService {
    private GameState currentState = GameState.idle();

    // Business logic
    public QueueItem startGame(Optional<Long> timestamp, QueueRepository queueRepo);
    public void finishGame(GameResult result, LeaderboardRepository leaderboardRepo);
    public void abortGame();
    public GameState getCurrentState();
}
```

**LeaderboardService:**
```java
@ApplicationScoped
public class LeaderboardService {
    public List<LeaderboardEntry> getSortedLeaderboard(LeaderboardRepository repo);
    public void updateOrAddEntry(Contestant contestant, GameResult result, LeaderboardRepository repo);
}
```

#### Steg 5: Application Services (Application Layer)

Tunn orkestreringslagret - koordinerar domain services och repositories:

```java
@ApplicationScoped
public class GameApplicationService {
    @Inject GameService gameService;
    @Inject QueueRepository queueRepository;
    @Inject LeaderboardRepository leaderboardRepository;
    @Inject NotificationService notificationService;

    @Transactional
    public QueueItemDTO startGame(Optional<Long> timestamp) {
        // Orchestrate domain services
    }

    @Transactional
    public void finishGame(GameResultDTO result) {
        // Orchestrate domain services
    }
}
```

#### Steg 6: REST Resources (Infrastructure Layer)

Implementera en resource i taget och kör relaterade tester:

1. **ContestantResource** → Kör `ContestantApiTest` → Grönt
2. **QueueResource** → Kör `QueueApiTest` → Grönt
3. **GameResource** → Kör `GameApiTest` → Grönt
4. **LeaderboardResource** → Kör `LeaderboardApiTest` → Grönt

```java
@Path("/api/v1/contestants")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ContestantResource {
    @Inject ContestantApplicationService service;

    @GET
    public List<ContestantDTO> getContestants(@QueryParam("filter") String filter) {
        // Delegate to application service
    }
}
```

#### Steg 7: WebSocket Implementation (Infrastructure Layer)

```java
@ServerEndpoint("/api/v1/ws")
@ApplicationScoped
public class GameNotificationWebSocket implements NotificationService {
    private final Set<Session> sessions = ConcurrentHashMap.newKeySet();

    @OnOpen
    public void onOpen(Session session) { ... }

    @OnClose
    public void onClose(Session session) { ... }

    @Override
    public void notifyGameStarted(Contestant contestant) {
        broadcast(new GameNotificationDTO("InitGame", ...));
    }
}
```

→ Kör `WebSocketApiTest` → Grönt

#### Steg 8: Integration Test

→ Kör `FullGameFlowIntegrationTest` → Grönt

#### Steg 9: Konfiguration & Finputsning

- **OpenAPI/Swagger**: Automatisk dokumentation
- **CORS**: Konfigurera allowed origins
- **Exception Mappers**: Global felhantering
- **Logging**: SLF4J med strukturerad loggning
- **Health checks**: `/q/health` endpoints

---

## Designprinciper

### Domain-Driven Design (DDD)

- **Entities**: Objekt med unik identitet som lever över tid
- **Value Objects**: Immutable objekt definierade av attribut
- **Aggregates**: Kluster av entities med tydliga gränser
- **Repository per Aggregate Root**: Ett repository per huvudentitet
- **Domain Services**: Logik som inte naturligt hör till en entity
- **Domain Events**: Kommunikation mellan aggregates

### SOLID-principer

- **Single Responsibility**: Varje klass har ett enda ansvarsområde
- **Open/Closed**: Öppen för utvidgning, stängd för modifiering
- **Liskov Substitution**: Implementationer kan bytas ut transparent
- **Interface Segregation**: Små, specifika interfaces
- **Dependency Inversion**: Beroenden pekar mot abstraktioner

### Funktionell programmeringsstil

- **Immutability**: Använd Records och final fields där möjligt
- **Pure functions**: Funktioner utan side effects
- **Stream API**: Föredra streams över imperativa loopar
- **Optional**: Null-safe hantering
- **Method references**: Funktionell komposition

### Komplexitetskrav

- **Cyklomatisk komplexitet**: Målsättning 1-10, max 15
- **Kognitiv komplexitet**: Målsättning 1-10, max 15
- **Strategier**:
  - Dela upp långa metoder i mindre funktioner
  - Extrahera komplex boolean-logik
  - Använd early returns
  - Överväg polymorfism över if/switch

---

## Test-strategi

### Test-nivåer

1. **Unit Tests**: Domain model och services (inga external dependencies)
2. **Integration Tests**: Med MongoDB och WebSocket
3. **Characterization Tests**: Befintlig testsvit mot Quarkus-backend

### TDD-cykel

```
Red → Green → Refactor

1. RED: Skriv test som failar
2. GREEN: Minimal kod för att få testet grönt
3. REFACTOR: Förbättra kod utan att ändra beteende
```

### Testverktyg

- JUnit 5 med @QuarkusTest
- RestAssured för REST API-testning
- AssertJ för fluent assertions
- Mockito för mocking (vid behov)
- TestContainers för MongoDB (vid behov)

---

## Milstolpar

- [x] **M1**: Testsvit komplett och grön mot Go-backend (49 tester)
- [ ] **M2**: Domain model implementerad med unit tests
- [ ] **M3**: MongoDB repositories implementerade
- [ ] **M4**: REST API komplett - alla API-tester gröna
- [ ] **M5**: WebSocket implementerat - alla WS-tester gröna
- [ ] **M6**: Integration test grönt
- [ ] **M7**: All dokumentation och konfiguration klar
- [ ] **M8**: Produktionsklar med CI/CD pipeline

---

## Teknisk stack

- **Runtime**: Java 25 (preview features enabled)
- **Framework**: Quarkus 3.17.7
- **Database**: MongoDB 5.x
- **Build**: Maven 3.9+
- **Testing**: JUnit 5, RestAssured, AssertJ
- **API Doc**: OpenAPI/Swagger
- **WebSocket**: Jakarta WebSocket API

---

## Viktiga beslut

### Varför Hexagonal Architecture?

- **Testbarhet**: Domain logic isolerad från infrastruktur
- **Flexibilitet**: Lätt att byta persistens/API-teknologi
- **Fokus**: Business logic i centrum
- **Dependencies**: Alltid inåt mot domain

### Varför Java Records för DTOs?

- **Immutability**: Automatiskt final fields
- **Conciseness**: Mindre boilerplate
- **Equals/HashCode**: Automatisk implementation
- **Pattern matching**: Framtida Java-features

### Varför Panache istället för vanilla MongoDB driver?

- **Simplicity**: Mindre boilerplate
- **Active Record pattern**: Repository pattern baked in
- **Quarkus integration**: Optimerat för Quarkus
- **Developer experience**: Bättre DX

---

## Nästa steg

Se [MIGRATION-TO-QUARKUS.TODO.md](./MIGRATION-TO-QUARKUS.TODO.md) för detaljerad todo-lista.

Börja med Steg 1: Implementera domänmodellen.
