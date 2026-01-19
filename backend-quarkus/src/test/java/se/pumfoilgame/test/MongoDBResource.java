package se.pumfoilgame.test;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.containers.MongoDBContainer;

import java.util.Map;

/**
 * QuarkusTestResource för MongoDB TestContainer.
 * Startar en MongoDB-container för tester och tillhandahåller connection string.
 */
public class MongoDBResource implements QuarkusTestResourceLifecycleManager {

    private static MongoDBContainer mongoDBContainer;

    @Override
    public Map<String, String> start() {
        mongoDBContainer = new MongoDBContainer("mongo:7.0")
            .withExposedPorts(27017);
        mongoDBContainer.start();

        return Map.of(
            "quarkus.mongodb.connection-string", mongoDBContainer.getReplicaSetUrl(),
            "quarkus.mongodb.database", "foildb"
        );
    }

    @Override
    public void stop() {
        if (mongoDBContainer != null) {
            mongoDBContainer.stop();
        }
    }

    /**
     * Rensa all data från databasen mellan tester.
     */
    public static void cleanDatabase() {
        if (mongoDBContainer != null && mongoDBContainer.isRunning()) {
            try (MongoClient client = MongoClients.create(mongoDBContainer.getReplicaSetUrl())) {
                var database = client.getDatabase("foildb");
                database.getCollection("contestants").drop();
                database.getCollection("queue").drop();
                database.getCollection("leaderboard").drop();
            }
        }
    }
}
