package ru.eventagency.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Entity @Table(name="events")
public class Event {
    @Id @Column(columnDefinition="uuid") private UUID id;
    @Column(name="external_code", nullable=false, unique=true, length=30) private String externalCode;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="client_id", nullable=false) private Client client;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="event_type_id", nullable=false) private EventType eventType;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="event_status_id", nullable=false) private EventStatus eventStatus;
    @Column(nullable=false, length=160) private String title;
    @Column(name="event_date", nullable=false) private LocalDate eventDate;
    @Column(nullable=false, precision=12, scale=2) private BigDecimal budget;
    @Column(name="guest_count", nullable=false) private Integer guestCount=0;
    @Column(nullable=false) private boolean paid;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private EventPriority priority;
    @Column(columnDefinition="text") private String description;
    @Column(nullable=false) private boolean archived=false;
    @Version @Column(nullable=false) private long version;
    @Column(name="created_at", nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    @Column(name="updated_at", nullable=false) private LocalDateTime updatedAt=LocalDateTime.now();
    @ManyToMany
    @JoinTable(name="event_tag_links",
        joinColumns=@JoinColumn(name="event_id"),
        inverseJoinColumns=@JoinColumn(name="tag_id"))
    private Set<EventTag> tags=new HashSet<>();

    public Event(){}
    public UUID getId(){return id;} public void setId(UUID id){this.id=id;}
    public String getExternalCode(){return externalCode;} public void setExternalCode(String v){externalCode=v;}
    public Client getClient(){return client;} public void setClient(Client v){client=v;}
    public EventType getEventType(){return eventType;} public void setEventType(EventType v){eventType=v;}
    public EventStatus getEventStatus(){return eventStatus;} public void setEventStatus(EventStatus v){eventStatus=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public LocalDate getEventDate(){return eventDate;} public void setEventDate(LocalDate v){eventDate=v;}
    public BigDecimal getBudget(){return budget;} public void setBudget(BigDecimal v){budget=v;}
    public Integer getGuestCount(){return guestCount;} public void setGuestCount(Integer v){guestCount=v;}
    public boolean isPaid(){return paid;} public void setPaid(boolean v){paid=v;}
    public EventPriority getPriority(){return priority;} public void setPriority(EventPriority v){priority=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public boolean isArchived(){return archived;} public void setArchived(boolean v){archived=v;}
    public long getVersion(){return version;}
    public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
    public void touch(){updatedAt=LocalDateTime.now();}
    public Set<EventTag> getTags(){return tags;} public void setTags(Set<EventTag> v){tags=v;}
}
