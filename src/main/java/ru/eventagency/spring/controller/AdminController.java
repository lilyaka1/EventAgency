package ru.eventagency.spring.controller;
import ru.eventagency.domain.*;
import ru.eventagency.dto.AuthDtos.*;
import ru.eventagency.spring.repository.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class AdminController {

    private final UserAccountRepository users;

    private final RoleRepository roles;

    private final AuditEventRepository audits;

    private final PasswordEncoder encoder;

    public AdminController(UserAccountRepository users, RoleRepository roles, AuditEventRepository audits,
        PasswordEncoder encoder) {
        this.users = users;
        this.roles = roles;
        this.audits = audits;
        this.encoder = encoder;
    }
    @GetMapping("/users")
    public Page<UserResponse> users(@RequestParam(defaultValue = "0")int page,
        @RequestParam(defaultValue = "20")int size) {
        size = Math.min(Math.max(size, 1), 100);
        return users.findAll(PageRequest.of(page, size, Sort.by("name"))).map(u -> new UserResponse(u
            .getId().toString(), u.getEmail(), u.getName(), u.getRoles().stream()
                .map(Role::getCode).collect(java.util.stream.Collectors.toSet()),
                    u.isActive(), u.isTemporaryPassword()));
    }
    @PostMapping("/users")
    public UserResponse create(@Valid @RequestBody UserRequest r) {
        var u = new UserAccount();
        u.setId(UUID.randomUUID());
        u.setEmail(r.email());
        u.setName(r.name());
        u.setPasswordHash(encoder.encode(r.password() == null ? UUID.randomUUID().toString() + "!A9":r.password()));
        u.setActive(r.active());
        u.setTemporaryPassword(r.password() == null || !r.password().isBlank());
        applyRoles(u, r.roles());
        users.save(u);
        return response(u);
    }
    @PutMapping("/users/{id}")
    public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UserRequest r) {
        var u = users.findById(id).orElseThrow();
        u.setEmail(r.email());
        u.setName(r.name());
        u.setActive(r.active());
        applyRoles(u, r.roles());
        users.save(u);
        return response(u);
    }
    @PostMapping("/users/{id}/reset-password")
    public Map<String, String> reset(@PathVariable UUID id) {
        var u = users.findById(id).orElseThrow();
        String temp = "Temp" + UUID.randomUUID().toString().replace("-", "").substring(0, 14) + "A1!";
        u.setPasswordHash(encoder.encode(temp));
        u.setTemporaryPassword(true);
        users.save(u);
        return Map.of("temporaryPassword", temp);
    }

    private void applyRoles(UserAccount u, Set<String> codes) {
        var set = new HashSet<Role>();
        if (codes != null)for (String c:codes)roles.findByCode(c).ifPresent(set::add);
        u.setRoles(set);
    }

    private UserResponse response(UserAccount u) {
        return new UserResponse(u.getId().toString(), u.getEmail(), u.getName(), u
            .getRoles().stream().map(Role::getCode).collect(java.util.stream.Collectors
                .toSet()), u.isActive(), u.isTemporaryPassword());
    }
    @GetMapping("/audit")
    public Page<Map<String, Object>> audit(@RequestParam(required = false)String q,
        @RequestParam(defaultValue = "0")int page, @RequestParam(defaultValue = "20")int size) {
        size = Math.min(Math.max(size, 1), 100);
        String term = q == null ? "":q.trim().toLowerCase(Locale.ROOT);
        List<AuditEvent> matches = audits.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
            .stream() .filter(e -> term.isEmpty() || contains(e.getEventType(), term)
                || contains(e.getEntityType(), term) || contains(e.getDescription(),
                    term) || contains(e.getEntityId() == null ? "":e.getEntityId().toString(), term)) .toList();
        int from = Math.min(page*size, matches.size()), to = Math.min(from + size, matches.size());
        List<Map<String, Object>> content = matches.subList(from, to).stream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("eventType", e.getEventType());
            m.put("entityType", e.getEntityType());
            m.put("entityId", e.getEntityId() == null ? "":e.getEntityId());
            m.put("correlationId", e.getCorrelationId() == null ? "":e.getCorrelationId());
            m.put("description", e.getDescription() == null ? "":e.getDescription());
            m.put("createdAt", e.getCreatedAt());
            return m;
        }).toList();
        return new PageImpl<>(content, PageRequest.of(page, size), matches.size());
    }

    private boolean contains(String value, String term) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(term);
    }
}
