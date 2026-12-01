package ru.eventagency.error;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;
@RestControllerAdvice
public class GlobalExceptionHandler {
 record ErrorBody(Instant timestamp,int status,String error,String message,String path,String correlationId){}
 @ExceptionHandler(ApiException.class)
 ResponseEntity<ErrorBody> api(ApiException ex,HttpServletRequest req){
  return ResponseEntity.status(ex.getStatus()).body(body(ex.getStatus(),ex.getMessage(),req));
 }
 @ExceptionHandler(MethodArgumentNotValidException.class)
 ResponseEntity<ErrorBody> validation(MethodArgumentNotValidException ex,HttpServletRequest req){
  String msg=ex.getBindingResult().getFieldErrors().stream().findFirst()
   .map(e->e.getField()+": "+e.getDefaultMessage()).orElse("Неверные данные");
  return ResponseEntity.badRequest().body(body(HttpStatus.BAD_REQUEST,msg,req));
 }
 @ExceptionHandler(AccessDeniedException.class)
 ResponseEntity<ErrorBody> denied(AccessDeniedException ex,HttpServletRequest req){
  return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body(HttpStatus.FORBIDDEN,"Недостаточно прав",req));
 }
 @ExceptionHandler(AuthenticationException.class)
 ResponseEntity<ErrorBody> auth(AuthenticationException ex,HttpServletRequest req){
  return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body(HttpStatus.UNAUTHORIZED,"Требуется авторизация",req));
 }
 private ErrorBody body(HttpStatus status,String message,HttpServletRequest req){
  String cid=req.getHeader("X-Correlation-ID");
  if(cid==null||cid.isBlank())cid=req.getAttribute("correlationId")==null?null:req.getAttribute("correlationId").toString();
  return new ErrorBody(Instant.now(),status.value(),status.getReasonPhrase(),message,req.getRequestURI(),cid);
 }
}
