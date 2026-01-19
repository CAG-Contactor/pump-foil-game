package se.pumfoilgame;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.annotations.QuarkusMain;

/**
 * Main application class för Pump Foil Game backend.
 */
@QuarkusMain
public class Application {

    public static void main(String[] args) {
        Quarkus.run(args);
    }
}
