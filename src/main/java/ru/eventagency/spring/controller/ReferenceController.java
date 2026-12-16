package ru.eventagency.spring.controller;
import ru.eventagency.domain.EventType;
import ru.eventagency.spring.repository.EventTypeRepository;
import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/references")
public class ReferenceController {

    private final EventTypeRepository types;

    private final ru.eventagency.spring.repository.EventStatusRepository statuses;

    public ReferenceController(EventTypeRepository types, ru.eventagency.spring.repository
        .EventStatusRepository statuses) {
        this.types = types;
        this.statuses = statuses;
    }

    public record Request(@NotBlank @Size(max = 30)String code, @NotBlank @Size(max = 100)String name,
        @NotNull Boolean active) {
    }
    @GetMapping
    public List<Map<String, Object>> list() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (EventType t:types.findAll()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("code", t.getCode());
            m.put("name", t.getName());
            m.put("active", t.isActive());
            result.add(m);
        }
        return result;
    }
    @GetMapping("/statuses")
    public List<Map<String, Object>> statusList() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (var s:statuses.findAll()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("code", s.getCode());
            m.put("name", s.getName());
            m.put("active", s.isActive());
            result.add(m);
        }
        return result;
    }
    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_ADMIN')") public Map<String, Object> create(@Valid @RequestBody
        Request r) {
        EventType t = new EventType();
        t.setCode(r.code());
        t.setName(r.name());
        t.setActive(r.active());
        types.save(t);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("code", t.getCode());
        m.put("name", t.getName());
        m.put("active", t.isActive());
        return m;
    }
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')") public Map<String,
        Object> update(@PathVariable Short id, @Valid @RequestBody Request r) {
        var t = types.findById(id).orElseThrow();
        t.setCode(r.code());
        t.setName(r.name());
        t.setActive(r.active());
        types.save(t);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("code", t.getCode());
        m.put("name", t.getName());
        m.put("active", t.isActive());
        return m;
    }
}
