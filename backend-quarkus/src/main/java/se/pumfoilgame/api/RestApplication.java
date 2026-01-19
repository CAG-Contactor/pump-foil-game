package se.pumfoilgame.api;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;

/**
 * JAX-RS Application class för att sätta basepath för alla REST resources.
 *
 * <p>Alla REST resources kommer att vara tillgängliga under /api/v1</p>
 */
@ApplicationPath("/api/v1")
public class RestApplication extends Application {
    // No additional configuration needed - all @Path annotated classes
    // will automatically be discovered and mounted under /api/v1
}
