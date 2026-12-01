package ru.eventagency.spring.repository;
import ru.eventagency.domain.EventType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface EventTypeRepository extends JpaRepository<EventType,Short>{Optional<EventType> findByCode(String code);}
