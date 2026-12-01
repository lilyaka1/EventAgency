package ru.eventagency.spring.repository;
import ru.eventagency.domain.AuditEvent;
import org.springframework.data.jpa.repository.*;
import java.util.UUID;
public interface AuditEventRepository extends JpaRepository<AuditEvent,UUID>,JpaSpecificationExecutor<AuditEvent>{}
