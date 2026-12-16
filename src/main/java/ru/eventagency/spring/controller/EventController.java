package ru.eventagency.spring.controller;
import ru.eventagency.domain.*;
import ru.eventagency.dto.*;
import ru.eventagency.error.ApiException;
import ru.eventagency.spring.repository.*;
import ru.eventagency.spring.service.EventService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import ru.eventagency.dto.AuthDtos.NoteRequest;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

@RestController
@RequestMapping("/api/items")
public class EventController {

    private final EventService service;

    private final EventRepository events;

    private final EventNoteRepository notes;

    private final EventTagRepository tags;

    private final EventStatusRepository statuses;

    private final EventTypeRepository types;

    private final ClientRepository clients;

    public EventController(EventService service, EventRepository events, EventNoteRepository notes,
        EventTagRepository tags, EventStatusRepository statuses, EventTypeRepository types, ClientRepository clients) {
        this.service = service;
        this.events = events;
        this.notes = notes;
        this.tags = tags;
        this.statuses = statuses;
        this.types = types;
        this.clients = clients;
    }
    @GetMapping
    public Page<EventResponse> list(@RequestParam(required = false)String q,
        @RequestParam(required = false)Long clientId, @RequestParam(required = false)String status,
            @RequestParam(required = false)String type, @RequestParam(required = false)String tag,
                @RequestParam(required = false)Boolean archived, @RequestParam(required = false)Boolean paid,
                    @RequestParam(required = false)String priority, @RequestParam(required = false)BigDecimal minBudget,
                        @RequestParam(required = false)BigDecimal maxBudget, @RequestParam(defaultValue = "0")int page,
                            @RequestParam(defaultValue = "20")int size, @RequestParam(required = false)String sort) {
        return service.listResponses(q, clientId, status, type, tag, archived, paid,
            priority, minBudget, maxBudget, page, size, sort);
    }
    @GetMapping("/{id}")
    public EventResponse get(@PathVariable UUID id) {
        return service.response(service.get(id));
    }
    @PostMapping
    @PreAuthorize("hasAnyAuthority('ROLE_EDITOR','ROLE_ADMIN')") public ResponseEntity<EventResponse>
        create(@Valid @RequestBody EventRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.response(service.create(r)));
    }
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_EDITOR','ROLE_ADMIN')") public EventResponse update(@PathVariable UUID id,
        @Valid @RequestBody EventRequest r) {
        return service.response(service.update(id, r));
    }
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ROLE_EDITOR','ROLE_ADMIN')") public EventResponse
        archive(@PathVariable UUID id) {
        return service.response(service.archive(id));
    }
    @PostMapping("/{id}/restore")
    @PreAuthorize("hasAnyAuthority('ROLE_EDITOR','ROLE_ADMIN')") public EventResponse
        restore(@PathVariable UUID id) {
        return service.response(service.restore(id));
    }
    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')") public void permanent(@PathVariable
        UUID id) {
        service.deletePermanent(id);
    }
    @PostMapping("/bulk")
    @PreAuthorize("hasAnyAuthority('ROLE_EDITOR','ROLE_ADMIN')") public BulkResponse bulk(@Valid
        @RequestBody BulkRequest r) {
        int ok = 0;
        List<String> errors = new ArrayList<>();
        for (UUID id:r.ids())try {
            Event e = service.get(id);
            switch (r.action()) {
                case "archive":e.setArchived(true);
                e.touch();
                events.save(e);
                break;
                case "restore":e.setArchived(false);
                e.touch();
                events.save(e);
                break;
                case "setStatus":var s = statuses.findByCode(r.status()).orElseThrow();
                e.setEventStatus(s);
                e.touch();
                events.save(e);
                break;
                case "addTag":var t = tags.findByNameIgnoreCase(r.tag()).orElseGet(() -> tags
                    .save(new EventTag(r.tag())));
                e.getTags().add(t);
                events.save(e);
                break;
                case "removeTag":e.getTags().removeIf(x -> x.getName().equalsIgnoreCase(r.tag()));
                events.save(e);
                break;
                default:throw new IllegalArgumentException("Неизвестная операция");
            }
            ok++;
        } catch (Exception ex) {
            errors.add(id + ": " + ex.getMessage());
        }
        return new BulkResponse(ok, errors);
    }
    @GetMapping("/{id}/notes")
    public List<Map<String, Object>> notes(@PathVariable UUID id) {
        return notes.findByEventIdOrderByPinnedDescCreatedAtDesc(id).stream().map(n -> (Map<String,
            Object>)new LinkedHashMap<String, Object>() {
            {
                put("id", n.getId());
                put("content", n.getContent());
                put("pinned", n.isPinned());
                put("author", n.getAuthor() == null ? null:n.getAuthor().getName());
                put("createdAt", n.getCreatedAt());
            }
        }).toList();
    }
    @PostMapping("/{id}/notes")
    @PreAuthorize("hasAnyAuthority('ROLE_EDITOR','ROLE_ADMIN')") public Map<String,
        Object> addNote(@PathVariable UUID id, @Valid @RequestBody NoteRequest r) {
        EventNote n = new EventNote();
        n.setId(UUID.randomUUID());
        n.setEvent(service.get(id));
        n.setContent(r.content());
        n.setPinned(Boolean.TRUE.equals(r.pinned()));
        notes.save(n);
        return Map.of("id", n.getId(), "content", n.getContent(), "pinned", n.isPinned());
    }
    @PutMapping("/{id}/notes/{noteId}")
    @PreAuthorize("hasAnyAuthority('ROLE_EDITOR','ROLE_ADMIN')") public Map<String,
        Object> updateNote(@PathVariable UUID id, @PathVariable UUID noteId, @Valid @RequestBody NoteRequest r) {
        EventNote n = notes.findById(noteId).orElseThrow(() -> new ApiException(HttpStatus
            .NOT_FOUND, "Заметка не найдена"));
        n.setContent(r.content());
        n.setPinned(Boolean.TRUE.equals(r.pinned()));
        n.touch();
        notes.save(n);
        return Map.of("id", n.getId(), "content", n.getContent(), "pinned", n.isPinned());
    }
    @DeleteMapping("/{id}/notes/{noteId}")
    @PreAuthorize("hasAnyAuthority('ROLE_EDITOR','ROLE_ADMIN')")
    public void deleteNote(@PathVariable UUID id,
        @PathVariable UUID noteId) {
        notes.deleteById(noteId);
    }
    @PostMapping("/import/preview")
    public Map<String, Object> preview(@RequestParam("file") MultipartFile file,
        @RequestParam(defaultValue = "create")String mode)throws IOException {
        int valid = 0, errors = 0, processed = 0;
        Set<String> seenCodes = new HashSet<>();
        try(CSVParser parser = CSVParser.parse(new String(file.getBytes(), StandardCharsets
            .UTF_8), CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get())) {
            for (CSVRecord row:parser) {
                processed++;
                try {
                    EventRequest request = csvRequest(row);
                    validateCsvReferences(request);
                    if (!seenCodes.add(request.externalCode())) {
                        throw new IllegalArgumentException("Код повторяется в файле");
                    }
                    if (events.findByExternalCode(request.externalCode()).isPresent()
                        && "create".equals(mode))throw new IllegalArgumentException("Код уже существует");
                    valid++;
                } catch (Exception ex) {
                    errors++;
                }
            }
        } catch (Exception ex) {
            return Map.of("validRows", 0, "errorRows", 1, "mode", mode);
        }
        if (processed == 0)errors = 1;
        return Map.of("validRows", valid, "errorRows", errors, "mode", mode);
    }
    @PostMapping("/import/apply")
    @PreAuthorize("hasAnyAuthority('ROLE_EDITOR','ROLE_ADMIN')") public Map<String,
        Object> applyImport(@RequestParam("file") MultipartFile file, @RequestParam(defaultValue = "create")String
            mode)throws IOException {
        int applied = 0;
        try(CSVParser parser = CSVParser.parse(new String(file.getBytes(), StandardCharsets
            .UTF_8), CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get())) {
            for (CSVRecord row:parser) {
                try {
                    EventRequest request = csvRequest(row);
                    validateCsvReferences(request);
                    var existing = events.findByExternalCode(request.externalCode());
                    if (existing.isPresent()) {
                        if (!"update".equals(mode))continue;
                        service.update(existing.get().getId(), request);
                    } else if ("create".equals(mode) || "update".equals(mode))service.create(request);
                    applied++;
                } catch (Exception ignored) {
                }
            }
        }
        return Map.of("appliedRows", applied, "mode", mode);
    }

    private EventRequest csvRequest(CSVRecord row) {
        String code = row.get("externalCode").trim(), title = row.get("title").trim(),
            type = row.get("eventType").trim(), status = row.get("eventStatus").trim();
        if (code.isEmpty() || title.isEmpty() || type.isEmpty() || status.isEmpty())throw new
            IllegalArgumentException("Не заполнено обязательное поле");
        String paid = row.get("paid").trim();
        if (!paid.equalsIgnoreCase("true") && !paid.equalsIgnoreCase("false"))throw new
            IllegalArgumentException("Некорректное значение paid");
        return new EventRequest(code, Long.valueOf(row.get("clientId").trim()), type,
            status, title, LocalDate.parse(row.get("eventDate").trim()), new BigDecimal(row
                .get("budget").trim()), Integer.valueOf(row.get("guestCount").trim()),
                    Boolean.valueOf(paid), row.get("description"), null, null);
    }

    private void validateCsvReferences(EventRequest request) {
        boolean invalidFields = request.externalCode().length() > 30
                || request.title().length() > 160
                || (request.description() != null && request.description().length() > 2000)
                || request.guestCount() < 0
                || request.guestCount() > 100000
                || request.budget().signum() <= 0
                || request.budget().scale() > 2
                || request.budget().precision() - request.budget().scale() > 10;
        if (invalidFields) {
            throw new IllegalArgumentException("Некорректные данные");
        }

        boolean missingReference = !clients.existsById(request.clientId())
                || types.findByCode(request.eventType())
                        .filter(ru.eventagency.domain.EventType::isActive).isEmpty()
                || statuses.findByCode(request.eventStatus())
                        .filter(ru.eventagency.domain.EventStatus::isActive).isEmpty();
        if (missingReference) {
            throw new IllegalArgumentException("Не найден клиент, тип или статус");
        }
    }
    @GetMapping("/export")
    public void export(HttpServletResponse response, @RequestParam(required = false)String q,
        @RequestParam(required = false)Boolean archived, @RequestParam(required = false)String status,
            @RequestParam(required = false)Boolean paid)throws IOException {
        response.setContentType("text/csv");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=events.csv");
        var w = response.getWriter();
        w.write("externalCode,title,eventType,eventStatus,eventDate,budget,guestCount,paid,description,clientId\n");
        for (Event e:service.list(q, null, status, null, null, archived, paid, null,
            null, null, 0, 100, null).getContent())w.write(String.join(",", List
                .of(csv(e.getExternalCode()), csv(e.getTitle()), csv(e.getEventType()
                    .getCode()), csv(e.getEventStatus().getCode()), e.getEventDate()
                        .toString(), e.getBudget().toPlainString(), String.valueOf(e
                            .getGuestCount()), String.valueOf(e.isPaid()), csv(e
                                .getDescription() == null ? "":e.getDescription()),
                                    String.valueOf(e.getClient().getId()))) + "\n");
    }

    private String csv(String v) {
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
