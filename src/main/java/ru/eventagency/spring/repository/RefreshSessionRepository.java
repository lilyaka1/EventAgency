package ru.eventagency.spring.repository;
import ru.eventagency.domain.RefreshSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface RefreshSessionRepository extends JpaRepository<RefreshSession,UUID>{Optional<RefreshSession> findByTokenHash(String tokenHash);}
