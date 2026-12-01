package ru.eventagency.spring.repository;
import ru.eventagency.domain.EventTag;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface EventTagRepository extends JpaRepository<EventTag,Long>{Optional<EventTag> findByNameIgnoreCase(String name);}
