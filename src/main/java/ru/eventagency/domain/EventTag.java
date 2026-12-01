package ru.eventagency.domain;

import jakarta.persistence.*;

@Entity @Table(name="event_tags")
public class EventTag {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=50) private String name;
    public EventTag(){}
    public EventTag(String name){this.name=name;}
    public Long getId(){return id;} public String getName(){return name;} public void setName(String name){this.name=name;}
}
