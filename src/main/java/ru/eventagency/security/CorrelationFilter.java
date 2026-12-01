package ru.eventagency.security;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.util.UUID;
@Component
public class CorrelationFilter extends jakarta.servlet.http.HttpFilter {
 @Override protected void doFilter(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws IOException,ServletException{
  String id=req.getHeader("X-Correlation-ID");
  if(id==null||id.isBlank())id=UUID.randomUUID().toString();
  req.setAttribute("correlationId",id);res.setHeader("X-Correlation-ID",id);chain.doFilter(req,res);
 }
}
