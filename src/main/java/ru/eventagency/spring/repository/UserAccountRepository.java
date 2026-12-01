package ru.eventagency.spring.repository;
import ru.eventagency.domain.UserAccount;
import org.springframework.data.jpa.repository.*;
import java.util.*;
public interface UserAccountRepository extends JpaRepository<UserAccount,UUID>,JpaSpecificationExecutor<UserAccount>{Optional<UserAccount> findByEmailIgnoreCase(String email);}
