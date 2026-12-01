package ru.eventagency.domain;

import jakarta.persistence.*;

@Entity @Table(name="event_statuses")
public class EventStatus {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Short id;
    @Column(nullable=false, unique=true, length=30) private String code;
    @Column(nullable=false, length=100) private String name;
    @Column(nullable=false) private boolean active=true;
    public EventStatus(){}
    public Short getId(){return id;} public void setId(Short id){this.id=id;}
    public String getCode(){return code;} public void setCode(String code){this.code=code;}
    public String getName(){return name;} public void setName(String name){this.name=name;}
    public boolean isActive(){return active;} public void setActive(boolean active){this.active=active;}
}
