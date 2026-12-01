package ru.eventagency.security;
import jakarta.servlet.*;import jakarta.servlet.http.*;import ru.eventagency.spring.repository.UserAccountRepository;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;
@Component
public class JwtAuthenticationFilter extends jakarta.servlet.http.HttpFilter {
 private final JwtService jwt;private final UserAccountRepository users;
 public JwtAuthenticationFilter(JwtService jwt,UserAccountRepository users){this.jwt=jwt;this.users=users;}
 @Override protected void doFilter(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws IOException,ServletException{
  String header=req.getHeader("Authorization");
  if(header!=null&&header.startsWith("Bearer "))try{
   var claims=jwt.parse(header.substring(7));
   var user=users.findByEmailIgnoreCase(claims.getSubject()).orElse(null);
   if(user!=null&&user.isActive()){
    var authorities=user.getRoles().stream().map(r->new SimpleGrantedAuthority(r.getCode())).collect(Collectors.toSet());
    var auth=new UsernamePasswordAuthenticationToken(user.getEmail(),null,authorities);
    SecurityContextHolder.getContext().setAuthentication(auth);
   }
  }catch(Exception ignored){}
  chain.doFilter(req,res);
 }
}
