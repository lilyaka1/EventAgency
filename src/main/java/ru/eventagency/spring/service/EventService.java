package ru.eventagency.spring.service;
import ru.eventagency.domain.*;import ru.eventagency.dto.*;import ru.eventagency.error.ApiException;
import ru.eventagency.spring.repository.*;
import org.springframework.data.domain.*;import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;import java.util.*;import java.util.stream.Collectors;
@Service
public class EventService {
 private final EventRepository events;private final ClientRepository clients;private final EventTypeRepository types;
 private final EventStatusRepository statuses;private final EventTagRepository tags;
 public EventService(EventRepository events,ClientRepository clients,EventTypeRepository types,EventStatusRepository statuses,EventTagRepository tags){this.events=events;this.clients=clients;this.types=types;this.statuses=statuses;this.tags=tags;}
 public EventPriority calculatePriority(BigDecimal budget,boolean paid){if(budget.compareTo(new BigDecimal("500000"))>=0)return EventPriority.CRITICAL;if(budget.compareTo(new BigDecimal("300000"))>=0)return EventPriority.HIGH;if(budget.compareTo(new BigDecimal("100000"))>=0||paid)return EventPriority.MEDIUM;return EventPriority.LOW;}
 public Page<Event> list(String q,Long clientId,String status,String type,String tag,Boolean archived,Boolean paid,String priority,BigDecimal minBudget,BigDecimal maxBudget,int page,int size,String sort){
  size=Math.min(Math.max(size,1),100);page=Math.max(page,0);
  Map<String,String> fields=Map.of("title","title","eventDate","eventDate","budget","budget","createdAt","createdAt","externalCode","externalCode");
  String sortField=fields.getOrDefault(sort==null?"":sort.replace("-",""),"createdAt");
  Sort spec=sort!=null&&sort.startsWith("-")?Sort.by(Sort.Direction.DESC,sortField):Sort.by(Sort.Direction.ASC,sortField);
  Specification<Event> specQuery=(root,cq,cb)->{
   List<Predicate> p=new ArrayList<>();
   if(q!=null&&!q.isBlank()){String x="%"+q.toLowerCase()+"%";p.add(cb.or(cb.like(cb.lower(root.get("title")),x),cb.like(cb.lower(root.get("description")),x),cb.like(cb.lower(root.get("externalCode")),x)));}
   if(clientId!=null)p.add(cb.equal(root.get("client").get("id"),clientId));
   if(status!=null&&!status.isBlank())p.add(cb.equal(root.get("eventStatus").get("code"),status));
   if(type!=null&&!type.isBlank())p.add(cb.equal(root.get("eventType").get("code"),type));
   if(archived!=null)p.add(cb.equal(root.get("archived"),archived));
   if(paid!=null)p.add(cb.equal(root.get("paid"),paid));
   if(priority!=null&&!priority.isBlank())p.add(cb.equal(root.get("priority"),EventPriority.valueOf(priority)));
   if(minBudget!=null)p.add(cb.greaterThanOrEqualTo(root.get("budget"),minBudget));
   if(maxBudget!=null)p.add(cb.lessThanOrEqualTo(root.get("budget"),maxBudget));
   if(tag!=null&&!tag.isBlank()){var t=tags.findByNameIgnoreCase(tag).orElse(null);if(t!=null)p.add(cb.isMember(t,root.get("tags")));else p.add(cb.disjunction());}
   return cb.and(p.toArray(Predicate[]::new));
  };
  return events.findAll(specQuery,PageRequest.of(page,size,spec));
 }
 @Transactional(readOnly=true) public Page<EventResponse> listResponses(String q,Long clientId,String status,String type,String tag,Boolean archived,Boolean paid,String priority,BigDecimal minBudget,BigDecimal maxBudget,int page,int size,String sort){
  return list(q,clientId,status,type,tag,archived,paid,priority,minBudget,maxBudget,page,size,sort).map(this::response);
 }
 @Transactional public Event create(EventRequest r){if(events.findByExternalCode(r.externalCode()).isPresent())throw new ApiException(HttpStatus.CONFLICT,"Внешний код уже существует");Event e=new Event();e.setId(UUID.randomUUID());apply(e,r);return events.save(e);}
 @Transactional public Event update(UUID id,EventRequest r){Event e=get(id);if(r.version()!=null&&r.version()!=e.getVersion())throw new ApiException(HttpStatus.CONFLICT,"Запись была изменена");apply(e,r);e.touch();return events.save(e);}
 private void apply(Event e,EventRequest r){e.setExternalCode(r.externalCode());e.setClient(clients.findById(r.clientId()).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Клиент не найден")));e.setEventType(types.findByCode(r.eventType()).orElseThrow(()->new ApiException(HttpStatus.BAD_REQUEST,"Неизвестный тип")));e.setEventStatus(statuses.findByCode(r.eventStatus()).orElseThrow(()->new ApiException(HttpStatus.BAD_REQUEST,"Неизвестный статус")));e.setTitle(r.title());e.setEventDate(r.eventDate());e.setBudget(r.budget());e.setGuestCount(r.guestCount()==null?0:r.guestCount());e.setPaid(Boolean.TRUE.equals(r.paid()));e.setDescription(r.description());e.setPriority(calculatePriority(r.budget(),Boolean.TRUE.equals(r.paid())));Set<EventTag> set=new HashSet<>();if(r.tags()!=null)for(String n:r.tags())if(n!=null&&!n.isBlank())set.add(tags.findByNameIgnoreCase(n.trim()).orElseGet(()->tags.save(new EventTag(n.trim()))));e.setTags(set);}
 public Event get(UUID id){return events.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Мероприятие не найдено")); }
 @Transactional public Event archive(UUID id){Event e=get(id);e.setArchived(true);e.touch();return events.save(e);} 
 @Transactional public Event restore(UUID id){Event e=get(id);e.setArchived(false);e.touch();return events.save(e);}
 @Transactional public void deletePermanent(UUID id){Event e=get(id);if(!e.isArchived())throw new ApiException(HttpStatus.BAD_REQUEST,"Сначала архивируйте запись");events.deleteById(id);}
 public EventResponse response(Event e){return new EventResponse(e.getId(),e.getExternalCode(),e.getClient().getId(),e.getClient().getFullName(),e.getEventType().getCode(),e.getEventStatus().getCode(),e.getTitle(),e.getEventDate(),e.getBudget(),e.getGuestCount(),e.isPaid(),e.getPriority().name(),e.getDescription(),e.isArchived(),e.getVersion(),e.getCreatedAt(),e.getUpdatedAt(),e.getTags().stream().map(EventTag::getName).collect(Collectors.toSet()));}
}
