package ru.eventagency.domain;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
@Entity @Table(name="audit_events")
public class AuditEvent {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="user_id") private UserAccount user;
    @Column(name="event_type",nullable=false,length=50) private String eventType;
    @Column(name="entity_type",nullable=false,length=50) private String entityType;
    @Column(name="entity_id",length=50) private String entityId;
    @Column(name="correlation_id",length=64) private String correlationId;
    @Column(length=1000) private String description;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    public AuditEvent(){}
    public UUID getId(){return id;} public void setId(UUID v){id=v;}
    public UserAccount getUser(){return user;} public void setUser(UserAccount v){user=v;}
    public String getEventType(){return eventType;} public void setEventType(String v){eventType=v;}
    public String getEntityType(){return entityType;} public void setEntityType(String v){entityType=v;}
    public String getEntityId(){return entityId;} public void setEntityId(String v){entityId=v;}
    public String getCorrelationId(){return correlationId;} public void setCorrelationId(String v){correlationId=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public LocalDateTime getCreatedAt(){return createdAt;}
}
