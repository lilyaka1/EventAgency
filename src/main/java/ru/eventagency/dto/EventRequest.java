package ru.eventagency.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
public record EventRequest(
    @NotBlank @Size(max=30) String externalCode,
    @NotNull Long clientId,
    @NotBlank @Size(max=30) String eventType,
    @NotBlank @Size(max=30) String eventStatus,
    @NotBlank @Size(max=160) String title,
    @NotNull LocalDate eventDate,
    @NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal budget,
    @Min(0) @Max(100000) Integer guestCount,
    Boolean paid,
    @Size(max=2000) String description,
    Long version,
    Set<@Size(max=50) String> tags
) {}
