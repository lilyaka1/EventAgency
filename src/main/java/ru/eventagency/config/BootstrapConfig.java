package ru.eventagency.config;
import ru.eventagency.domain.*;import ru.eventagency.spring.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.*;
@Configuration
public class BootstrapConfig {
 @Bean ApplicationRunner bootstrap(UserAccountRepository users,RoleRepository roles,PasswordEncoder encoder,
  @Value("${app.bootstrap.email}")String email,@Value("${app.bootstrap.name}")String name,@Value("${app.bootstrap.password}")String password){
  return args->{if(users.findByEmailIgnoreCase(email).isEmpty()){
   var u=new UserAccount();u.setId(UUID.randomUUID());u.setEmail(email);u.setName(name);u.setPasswordHash(encoder.encode(password));u.setActive(true);u.setTemporaryPassword(true);
   u.setRoles(new HashSet<>(roles.findAll()));users.save(u);
  }};
 }
}
