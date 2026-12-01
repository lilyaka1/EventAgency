package ru.eventagency.dto;
import jakarta.validation.constraints.NotEmpty;
import java.util.*;
public record BulkRequest(@NotEmpty Set<UUID> ids,String action,String status,String tag){}
