package ru.eventagency.domain;
import jakarta.persistence.*;
@Entity @Table(name="roles")
public class Role {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Short id;
    @Column(nullable=false, unique=true, length=30) private String code;
    @Column(nullable=false, length=100) private String name;
    public Short getId(){return id;} public String getCode(){return code;} public void setCode(String v){code=v;}
    public String getName(){return name;} public void setName(String v){name=v;}
}
