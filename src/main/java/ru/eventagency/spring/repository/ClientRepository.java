package ru.eventagency.spring.repository;
import ru.eventagency.domain.Client;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ClientRepository extends JpaRepository<Client,Long>{}
