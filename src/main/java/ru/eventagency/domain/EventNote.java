package ru.eventagency.domain;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
@Entity @Table(name="event_notes")
public class EventNote {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="event_id",nullable=false) private Event event;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="author_id") private UserAccount author;
    @Column(nullable=false,length=2000) private String content;
    @Column(nullable=false) private boolean pinned;
    @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    @Column(name="updated_at",nullable=false) private LocalDateTime updatedAt=LocalDateTime.now();
    public UUID getId(){return id;} public void setId(UUID v){id=v;}
    public Event getEvent(){return event;} public void setEvent(Event v){event=v;}
    public UserAccount getAuthor(){return author;} public void setAuthor(UserAccount v){author=v;}
    public String getContent(){return content;} public void setContent(String v){content=v;}
    public boolean isPinned(){return pinned;} public void setPinned(boolean v){pinned=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
    public void touch(){updatedAt=LocalDateTime.now();}
}
