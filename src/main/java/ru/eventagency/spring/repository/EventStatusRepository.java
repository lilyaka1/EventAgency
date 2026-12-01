package ru.eventagency.spring.repository;
import ru.eventagency.domain.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface EventStatusRepository extends JpaRepository<EventStatus,Short>{Optional<EventStatus> findByCode(String code);}
