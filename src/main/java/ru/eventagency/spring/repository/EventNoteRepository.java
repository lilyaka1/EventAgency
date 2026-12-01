package ru.eventagency.spring.repository;
import ru.eventagency.domain.EventNote;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface EventNoteRepository extends JpaRepository<EventNote,UUID>{List<EventNote> findByEventIdOrderByPinnedDescCreatedAtDesc(UUID eventId);}
