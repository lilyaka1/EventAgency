package ru.eventagency.dto;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
public record EventResponse(UUID id,String externalCode,Long clientId,String clientName,String eventType,
 String eventStatus,String title,LocalDate eventDate,BigDecimal budget,Integer guestCount,
 Boolean paid,String priority,String description,Boolean archived,Long version,
 LocalDateTime createdAt,LocalDateTime updatedAt,Set<String> tags){}
