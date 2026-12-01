package ru.eventagency.security;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.*;
@Service
public class JwtService {
 private final SecretKey key; private final String issuer; private final long accessMinutes;
 public JwtService(@Value("${app.jwt.secret-base64}")String secret,@Value("${app.jwt.issuer}")String issuer,
                   @Value("${app.jwt.access-minutes}")long accessMinutes){
  this.key=Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));this.issuer=issuer;this.accessMinutes=accessMinutes;
 }
 public String createAccessToken(UUID userId,String email,List<String> roles){
  Instant now=Instant.now();
  return Jwts.builder().subject(email).issuer(issuer).issuedAt(Date.from(now))
   .expiration(Date.from(now.plusSeconds(accessMinutes*60))).claim("uid",userId.toString()).claim("roles",roles).signWith(key).compact();
 }
 public Claims parse(String token){return Jwts.parser().verifyWith(key).requireIssuer(issuer).build().parseSignedClaims(token).getPayload();}
 public long accessMinutes(){return accessMinutes;}
}
