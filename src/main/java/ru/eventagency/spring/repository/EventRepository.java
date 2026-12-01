package ru.eventagency.spring.repository;
import ru.eventagency.domain.Event;
import org.springframework.data.jpa.repository.*;
import java.util.*;
public interface EventRepository extends JpaRepository<Event,UUID>,JpaSpecificationExecutor<Event>{
 Optional<Event> findByExternalCode(String externalCode);
}
