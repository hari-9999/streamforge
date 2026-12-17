package com.streamforge.gateway.auth;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** In-memory demo users. A real deployment would use a database or an identity provider. */
@Component
public class DemoUserStore {

    public record DemoUser(String username, List<String> roles) {}

    private final PasswordEncoder encoder;
    private final Map<String, String> passwordHashes = new HashMap<>();
    private final Map<String, List<String>> roles = new HashMap<>();

    public DemoUserStore(PasswordEncoder encoder) {
        this.encoder = encoder;
        add("admin", "admin123", List.of("ADMIN", "USER"));
        add("viewer", "viewer123", List.of("USER"));
    }

    private void add(String username, String password, List<String> userRoles) {
        passwordHashes.put(username, encoder.encode(password));
        roles.put(username, userRoles);
    }

    public Optional<DemoUser> authenticate(String username, String password) {
        String hash = passwordHashes.get(username);
        if (hash == null || !encoder.matches(password, hash)) {
            return Optional.empty();
        }
        return Optional.of(new DemoUser(username, roles.get(username)));
    }
}
