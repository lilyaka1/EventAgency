package ru.eventagency.dto;
import java.util.*;
public record BulkResponse(int succeeded,List<String> errors){}
