# Migration Todo-lista: Go → Quarkus

## ✅ Fas 1: Testsvit mot Go-backend (KLAR)

### Analys och Testning
- [x] **1.1** Analysera Go-applikationens domänmodell och arkitektur
- [x] **1.2** Skapa minimal Quarkus 3.30 projektstruktur för testning
- [x] **1.3** Implementera ContestantApiTest (9 tester)
- [x] **1.4** Implementera QueueApiTest (6 tester)
- [x] **1.5** Implementera GameApiTest (10 tester)
- [x] **1.6** Implementera LeaderboardApiTest (7 tester)
- [x] **1.7** Implementera FullGameFlowIntegrationTest (11 tester)
- [x] **1.8** Implementera WebSocketApiTest (6 tester)
- [x] **1.9** Anpassa tester till Go-backendets faktiska beteende
- [x] **1.10** Verifiera att alla 49 tester är gröna mot Go-backend

**Status Fas 1**: ✅ KOMPLETT - Alla 49 tester gröna!

---

## ✅ Fas 2: Domänmodell (Domain Layer) - KLAR!

### 2.1 Entities
- [x] **2.1.1** Implementera `Contestant` entity (16 unit tests) ✅
  - email: String (identifier)
  - name: String
  - Validering i konstruktor
  - withName() för immutable updates
  - Identity equality via email

- [x] **2.1.2** Implementera `QueueItem` entity (6 unit tests) ✅
  - timestamp: long (identifier)
  - contestant: Contestant
  - Factory method now() för current timestamp
  - isOlderThan() för FIFO-sortering

- [x] **2.1.3** Implementera `LeaderboardEntry` entity (13 unit tests) ✅
  - contestant: Contestant
  - result: GameResult
  - withResult() för immutable updates
  - shouldUpdateWith() för score comparison

### 2.2 Value Objects
- [x] **2.2.1** Implementera `GameResult` value object (18 unit tests) ✅
  - splitTime: double
  - endTime: double
  - Validering: endTime >= splitTime
  - isFasterThan() comparison method
  - Java Record implementation

- [x] **2.2.2** Implementera `GameState` value object (12 unit tests) ✅
  - IDLE state
  - IN_PROGRESS state med contestant
  - Factory methods: idle(), inProgress()
  - State validation in compact constructor

### 2.3 Domain Events
- [x] **2.3.3** Implementera `GameStartedEvent` record ✅
- [x] **2.3.4** Implementera `GameFinishedEvent` record ✅
- [x] **2.3.5** Implementera `GameAbortedEvent` record ✅

**Status Fas 2**: ✅ KOMPLETT - 65 unit tests, alla gröna!

---

## ✅ Fas 3: Repository Ports (Domain Layer) - KLAR!

### 3.1 Port Interfaces
- [x] **3.1.1** Definiera `ContestantRepository` interface ✅
  - findAll(), findEnqueued(), findNotEnqueued()
  - findByEmail(String), save(Contestant), delete(String)
  - exists(String)

- [x] **3.1.2** Definiera `QueueRepository` interface ✅
  - findAll(), findFirst(), findByTimestamp(long)
  - save(QueueItem), delete(long), deleteAll()
  - isEmpty(), count()

- [x] **3.1.3** Definiera `LeaderboardRepository` interface ✅
  - findAllSortedByEndTime(), findTopN(int)
  - findByEmail(String), save(LeaderboardEntry)
  - delete(String), deleteAll(), exists(String), count()

- [x] **3.1.4** Definiera `NotificationService` interface ✅
  - notifyGameStarted(Contestant)
  - notifyGameFinished(GameResult)
  - notifyGameAborted()
  - getConnectedClientsCount()

**Status Fas 3**: ✅ KOMPLETT - Alla ports definierade enligt Hexagonal Architecture!

---

## 🔄 Fas 4: MongoDB Infrastructure

### 4.1 Panache Entities
- [ ] **4.1.1** Implementera `ContestantEntity` med @MongoEntity
- [ ] **4.1.2** Implementera `QueueItemEntity` med @MongoEntity
- [ ] **4.1.3** Implementera `LeaderboardEntryEntity` med @MongoEntity

### 4.2 Mappers
- [ ] **4.2.1** Implementera `ContestantMapper` (domain ↔ entity)
- [ ] **4.2.2** Implementera `QueueItemMapper` (domain ↔ entity)
- [ ] **4.2.3** Implementera `LeaderboardEntryMapper` (domain ↔ entity)

### 4.3 Repository Implementations
- [ ] **4.3.1** Implementera `MongoContestantRepository`
  - Implementera alla interface-metoder
  - Unit tests med mocks
  - Integration tests mot MongoDB

- [ ] **4.3.2** Implementera `MongoQueueRepository`
  - Implementera alla interface-metoder
  - Unit tests med mocks
  - Integration tests mot MongoDB

- [ ] **4.3.3** Implementera `MongoLeaderboardRepository`
  - Implementera alla interface-metoder
  - Unit tests med mocks
  - Integration tests mot MongoDB

**Checkpoint**: Alla repositories implementerade och testade

---

## 🔄 Fas 5: Domain Services

### 5.1 GameService
- [ ] **5.1.1** Implementera `GameService` med spellogik
  - startGame(Optional<Long>, QueueRepository)
  - finishGame(GameResult, LeaderboardRepository)
  - abortGame()
  - getCurrentState()
  - Unit tests för alla scenarios

### 5.2 LeaderboardService
- [ ] **5.2.1** Implementera `LeaderboardService`
  - getSortedLeaderboard(LeaderboardRepository)
  - updateOrAddEntry(Contestant, GameResult, LeaderboardRepository)
  - Unit tests för sortering och uppdatering

**Checkpoint**: Domain services implementerade och testade

---

## 🔄 Fas 6: Application Services

### 6.1 Use Case Orchestration
- [ ] **6.1.1** Implementera `ContestantApplicationService`
  - Orkestrering av contestant use cases
  - Transaction management
  - Unit tests

- [ ] **6.1.2** Implementera `QueueApplicationService`
  - Orkestrering av queue use cases
  - Transaction management
  - Unit tests

- [ ] **6.1.3** Implementera `GameApplicationService`
  - Orkestrering av game use cases
  - Integration med GameService och NotificationService
  - Transaction management
  - Unit tests

- [ ] **6.1.4** Implementera `LeaderboardApplicationService`
  - Orkestrering av leaderboard use cases
  - Transaction management
  - Unit tests

**Checkpoint**: Application services implementerade och testade

---

## 🔄 Fas 7: REST Resources (TDD - Ett i taget)

### 7.1 ContestantResource
- [ ] **7.1.1** Implementera `ContestantResource`
  - GET /contestants (med filter support)
  - POST /contestants
  - DELETE /contestants/:email
- [ ] **7.1.2** Kör `ContestantApiTest` → Måste vara grönt
- [ ] **7.1.3** Fixa buggar tills alla 9 tester är gröna

### 7.2 QueueResource
- [ ] **7.2.1** Implementera `QueueResource`
  - GET /queue
  - POST /queue
  - DELETE /queue/:timestamp
- [ ] **7.2.2** Kör `QueueApiTest` → Måste vara grönt
- [ ] **7.2.3** Fixa buggar tills alla 6 tester är gröna

### 7.3 GameResource
- [ ] **7.3.1** Implementera `GameResource`
  - POST /game-start (med optional timestamp)
  - POST /game-finish
  - POST /game-abort
- [ ] **7.3.2** Kör `GameApiTest` → Måste vara grönt
- [ ] **7.3.3** Fixa buggar tills alla 10 tester är gröna

### 7.4 LeaderboardResource
- [ ] **7.4.1** Implementera `LeaderboardResource`
  - GET /leaderboard
- [ ] **7.4.2** Kör `LeaderboardApiTest` → Måste vara grönt
- [ ] **7.4.3** Fixa buggar tills alla 7 tester är gröna

**Checkpoint**: Alla REST endpoints implementerade - 32 API-tester gröna

---

## 🔄 Fas 8: WebSocket Implementation

### 8.1 WebSocket Endpoint
- [ ] **8.1.1** Implementera `GameNotificationWebSocket`
  - @ServerEndpoint("/api/v1/ws")
  - Session management
  - Implementera NotificationService interface
  - Broadcast till alla anslutna klienter

- [ ] **8.1.2** Integrera WebSocket med GameApplicationService
  - Inject NotificationService
  - Trigger notifications vid game events

- [ ] **8.1.3** Kör `WebSocketApiTest` → Måste vara grönt
- [ ] **8.1.4** Fixa buggar tills alla 6 tester är gröna

**Checkpoint**: WebSocket implementerat - 6 WS-tester gröna

---

## 🔄 Fas 9: Integration Test

### 9.1 Fullständigt Flöde
- [ ] **9.1.1** Uppdatera testbasklasser för att peka mot Quarkus-backend
  - Ändra base URL från Go (8080) till Quarkus (8081)
  - Behåll MongoDB-rensning

- [ ] **9.1.2** Kör `FullGameFlowIntegrationTest` → Måste vara grönt
- [ ] **9.1.3** Fixa eventuella integrationsproblem

**Checkpoint**: Integration test grönt - Alla 49 tester gröna mot Quarkus! 🎉

---

## 🔄 Fas 10: Konfiguration & Dokumentation

### 10.1 API-dokumentation
- [ ] **10.1.1** Konfigurera OpenAPI/Swagger
  - API descriptions
  - Example values
  - Error responses

- [ ] **10.1.2** Verifiera Swagger UI på `/q/swagger-ui`

### 10.2 CORS
- [ ] **10.2.1** Konfigurera CORS policies
  - Allowed origins
  - Allowed methods
  - Allowed headers

### 10.3 Exception Handling
- [ ] **10.3.1** Implementera global `ExceptionMapper`
  - Standardiserade felmeddelanden
  - HTTP status codes
  - Loggning

### 10.4 Logging
- [ ] **10.4.1** Konfigurera SLF4J logging
  - Log levels per package
  - Strukturerad loggning
  - MDC context

### 10.5 Health Checks
- [ ] **10.5.1** Verifiera `/q/health` endpoints
  - Liveness probe
  - Readiness probe
  - MongoDB health check

### 10.6 Dokumentation
- [ ] **10.6.1** Uppdatera README.md
  - Setup instruktioner
  - Run instruktioner
  - Test instruktioner
  - API endpoints
  - Arkitektur-översikt

- [ ] **10.6.2** Skapa ARCHITECTURE.md
  - Hexagonal Architecture diagram
  - Layer responsibilities
  - Dependency flow

**Checkpoint**: Produktionsklar applikation

---

## 🔄 Fas 11: Optimering & Cleanup

### 11.1 Code Review
- [ ] **11.1.1** Review cyklomatisk komplexitet (target: 1-10, max: 15)
- [ ] **11.1.2** Review kognitiv komplexitet (target: 1-10, max: 15)
- [ ] **11.1.3** Review SOLID-principer
- [ ] **11.1.4** Review funktionell programmeringsstil

### 11.2 Performance
- [ ] **11.2.1** Profiling med JFR
- [ ] **11.2.2** MongoDB index optimization
- [ ] **11.2.3** Connection pool tuning

### 11.3 Security
- [ ] **11.3.1** Input validation review
- [ ] **11.3.2** Security headers
- [ ] **11.3.3** OWASP Top 10 check

**Checkpoint**: Production-ready

---

## 📊 Progress Tracking

### Milstolpar
- [x] **M1**: Testsvit komplett och grön mot Go-backend (49 tester) - ✅ KLAR
- [x] **M2**: Domain model implementerad med unit tests - ✅ KLAR (65 tests)
- [ ] **M3**: MongoDB repositories implementerade
- [ ] **M4**: REST API komplett - alla API-tester gröna
- [ ] **M5**: WebSocket implementerat - alla WS-tester gröna
- [ ] **M6**: Integration test grönt
- [ ] **M7**: All dokumentation och konfiguration klar
- [ ] **M8**: Produktionsklar med optimeringar

### Status Översikt
- **Totalt**: 13/76 detaljuppgifter klara (17%)
- **Fas 1** (Testsvit): ✅ 10/10 (100%)
- **Fas 2** (Domain): ✅ 8/8 (100%)
- **Fas 3** (Ports): ✅ 4/4 (100%)
- **Fas 4** (Infrastructure): ⏳ 0/9 (0%)
- **Fas 5** (Domain Services): ⏳ 0/2 (0%)
- **Fas 6** (Application Services): ⏳ 0/4 (0%)
- **Fas 7** (REST): ⏳ 0/12 (0%)
- **Fas 8** (WebSocket): ⏳ 0/4 (0%)
- **Fas 9** (Integration): ⏳ 0/3 (0%)
- **Fas 10** (Config): ⏳ 0/11 (0%)
- **Fas 11** (Cleanup): ⏳ 0/9 (0%)

---

## 🎯 Nästa Uppgift

**Starta Fas 4.1.1**: Implementera MongoDB Panache entities i `infrastructure/persistence/entity/`

- ContestantEntity
- QueueItemEntity
- LeaderboardEntryEntity

Se [MIGRATION-TO-QUARKUS.PLAN.md](./MIGRATION-TO-QUARKUS.PLAN.md) för detaljerad planering.
