package ru.eventagency.config;
import ru.eventagency.security.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
@Configuration @EnableMethodSecurity
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean SecurityFilterChain chain(HttpSecurity http,JwtAuthenticationFilter jwt)throws Exception{
  http.csrf(c->c.disable()).cors(c->c.configurationSource(cors())).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
  http.authorizeHttpRequests(a->a.requestMatchers("/api/auth/login","/api/auth/refresh","/","/index.html","/app.js","/styles.css","/css/**","/js/**",
   "/swagger-ui/**","/swagger-ui.html","/v3/api-docs/**","/actuator/health").permitAll().anyRequest().authenticated());
  http.exceptionHandling(e->e.authenticationEntryPoint((r,s,x)->s.sendError(HttpServletResponse.SC_UNAUTHORIZED,"Требуется авторизация")));
  http.addFilterBefore(jwt,UsernamePasswordAuthenticationFilter.class);
  return http.build();
 }
 @Bean CorsConfigurationSource cors(){
  var c=new CorsConfiguration();c.setAllowedOriginPatterns(java.util.List.of("*"));c.setAllowedMethods(java.util.List.of("GET","POST","PUT","DELETE","OPTIONS"));
  c.setAllowedHeaders(java.util.List.of("*"));c.setAllowCredentials(true);
  var s=new UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/**",c);return s;
 }
}
