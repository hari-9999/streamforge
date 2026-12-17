package com.streamforge.gateway.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class DemoUserStoreTest {

    private final DemoUserStore store = new DemoUserStore(new BCryptPasswordEncoder());

    @Test
    void adminLogsInWithAdminRole() {
        var user = store.authenticate("admin", "admin123");

        assertThat(user).isPresent();
        assertThat(user.get().roles()).contains("ADMIN");
    }

    @Test
    void viewerHasNoAdminRole() {
        var user = store.authenticate("viewer", "viewer123");

        assertThat(user).isPresent();
        assertThat(user.get().roles()).doesNotContain("ADMIN");
    }

    @Test
    void wrongPasswordIsRejected() {
        assertThat(store.authenticate("admin", "wrong")).isEmpty();
    }

    @Test
    void unknownUserIsRejected() {
        assertThat(store.authenticate("nobody", "admin123")).isEmpty();
    }
}
