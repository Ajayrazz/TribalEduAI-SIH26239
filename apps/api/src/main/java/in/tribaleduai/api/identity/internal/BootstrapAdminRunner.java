package in.tribaleduai.api.identity.internal;

import in.tribaleduai.api.identity.Role;
import in.tribaleduai.api.identity.ScopeType;
import in.tribaleduai.api.identity.UserProvisioning;
import in.tribaleduai.api.identity.UserProvisioning.GrantSpec;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * First SYSTEM_ADMIN for a fresh, non-demo installation: if BOOTSTRAP_ADMIN_EMAIL is set and no system admin exists,
 * the account is created and a 24-hour set-up code is emailed. No password ever appears in configuration.
 */
@Component
class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);
    private final UserProvisioning provisioning;
    private final String email;

    BootstrapAdminRunner(UserProvisioning provisioning, @Value("${BOOTSTRAP_ADMIN_EMAIL:}") String email) {
        this.provisioning = provisioning;
        this.email = email;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || provisioning.anyUserWithRole(Role.SYSTEM_ADMIN) || provisioning.findUserId(email).isPresent()) {
            return;
        }
        provisioning.createPendingUserWithSetupCode(email, "en", List.of(new GrantSpec(Role.SYSTEM_ADMIN, ScopeType.GLOBAL, null)));
        log.info("Bootstrapped the first system administrator; a set-up code was emailed.");
    }
}
