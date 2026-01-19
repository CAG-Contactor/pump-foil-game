# Pump Foil Game - Quarkus Backend

Detta projekt är en Quarkus 3.x-implementation med Java 25 av Pump Foil Game backend.

## Projektstruktur

Projektet följer **Hexagonal Architecture** (Ports & Adapters) med följande struktur:

```
src/
├── main/java/se/pumfoilgame/
│   ├── domain/          # Core business logic
│   ├── application/     # Use case orchestration
│   ├── infrastructure/  # External adapters (REST, DB, WebSocket)
│   └── config/         # Configuration
└── test/java/se/pumfoilgame/
    ├── api/            # REST API tester
    ├── integration/    # Integration tester
    ├── websocket/      # WebSocket tester
    └── dto/            # Test DTOs
```

## Testning

### Testerna körs mot Go-backend

Testerna är skrivna för att först verifiera Go-backenden. Detta säkerställer att vi förstår exakt hur systemet beter sig innan vi konverterar till Quarkus.

### Förutsättningar

1. **Go-backend måste köra** på `http://localhost:8080`
2. **MongoDB måste vara tillgänglig** enligt config.yaml i Go-backend
3. **TestContainers** används för databas-återställning mellan tester

### Starta Go-backend

```bash
cd ../backend
go run main.go
```

### Köra testerna

```bash
# Kör alla tester
./mvnw test

# Kör specifik testklass
./mvnw test -Dtest=ContestantApiTest

# Kör integration test
./mvnw test -Dtest=FullGameFlowIntegrationTest

# Kör WebSocket tester
./mvnw test -Dtest=WebSocketApiTest
```

## Testsviter

### 1. REST API Tester (Oberoende)

Varje endpoint testas oberoende med databas-återställning mellan tester:

- **ContestantApiTest** - Tester för contestant CRUD operations
  - GET /contestants med olika filter
  - POST /contestants (skapa och duplicat-hantering)
  - DELETE /contestants/{email}

- **QueueApiTest** - Tester för kö-hantering
  - GET /queue (tom, sorterad lista)
  - DELETE /queue/{timestamp}

- **GameApiTest** - Tester för spelflöde
  - POST /game-start (med/utan timestamp)
  - POST /game-finish
  - POST /game-abort
  - Error cases

- **LeaderboardApiTest** - Tester för leaderboard
  - GET /leaderboard
  - Uppdatering vid förbättrad tid
  - Behålla bättre tid vid försämring

### 2. Integration Test

**FullGameFlowIntegrationTest** testar hela spelflödet från början till slut:
1. Tom databas
2. Lägg till spelare i kö
3. Starta spel (olika scenarios)
4. Avbryt spel
5. Avsluta spel med resultat
6. Uppdatera leaderboard
7. Ta bort spelare
8. Verifiera slutstatus

### 3. WebSocket Tester

**WebSocketApiTest** testar real-time notifications:
- InitGame notification vid spelstart
- EndGame notification vid spelavslut
- AbortGame notification vid avbrott
- Flera anslutna klienter
- Komplett spelflöde med notifikationer

## Dependencies

### Core
- Quarkus 3.17.7
- Java 25 (with preview features)
- MongoDB with Panache
- RESTEasy Reactive + Jackson

### Testing
- JUnit 5
- RestAssured
- TestContainers (MongoDB)
- AssertJ

## Nästa Steg

När alla tester är gröna mot Go-backend:
1. Implementera Quarkus-applikationen enligt TDD
2. Kör samma tester mot Quarkus-backend
3. Verifiera att beteendet är identiskt

## Tekniska Noter

### MongoDB TestContainers
Testerna använder TestContainers för att:
- Starta en MongoDB-container automatiskt
- Återställa databasen mellan tester
- Isolera testdata

### RestAssured Configuration
Alla tester ärver från `GoBackendTestBase` som:
- Konfigurerar base URL och path
- Sätter upp content-type och accept headers
- Rensar databasen före varje test

### WebSocket Testing
WebSocket-testerna använder Jakarta WebSocket Client API för att:
- Ansluta till ws://localhost:8080/api/v1/ws
- Ta emot och verifiera notifications
- Testa flera samtidiga klienter
