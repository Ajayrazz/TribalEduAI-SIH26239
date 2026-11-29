package in.tribaleduai.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * TribalEduAI core backend: a modular monolith (R§3.1). Each top-level package below
 * {@code in.tribaleduai.api} is a module; see docs/SYSTEM-ARCHITECTURE.md and ModuleBoundaryTest.
 */
// No in-memory default user: all accounts live in the database (identity module).
@SpringBootApplication(exclude = org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
@EnableScheduling
public class ApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiApplication.class, args);
    }
}
