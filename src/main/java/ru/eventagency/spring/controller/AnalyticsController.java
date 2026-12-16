package ru.eventagency.spring.controller;
import ru.eventagency.domain.Event;
import ru.eventagency.spring.repository.EventRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;import java.util.*;
import java.util.stream.Collectors;
@RestController @RequestMapping("/api/analytics")
public class AnalyticsController {
 private final EventRepository events;public AnalyticsController(EventRepository events){this.events=events;}
 @GetMapping("/summary") @Transactional(readOnly=true) public Map<String,Object> summary(){
  List<Event> all=events.findAll();long active=all.stream().filter(e->!e.isArchived()).count();long archived=all.size()-active;
  long paid=all.stream().filter(Event::isPaid).count();
  var avg=all.isEmpty()?BigDecimal.ZERO:all.stream().map(Event::getBudget).reduce(BigDecimal.ZERO,BigDecimal::add).divide(BigDecimal.valueOf(all.size()),2,RoundingMode.HALF_UP);
  var byType=all.stream().collect(Collectors.groupingBy(e->e.getEventType().getCode(),Collectors.counting()));
  var byStatus=all.stream().collect(Collectors.groupingBy(e->e.getEventStatus().getCode(),Collectors.counting()));
  var byPriority=all.stream().collect(Collectors.groupingBy(e->e.getPriority().name(),Collectors.counting()));
  return Map.of("total",all.size(),"active",active,"archived",archived,"paid",paid,"averageBudget",avg,"byType",byType,"byStatus",byStatus,"byPriority",byPriority);
 }
}
