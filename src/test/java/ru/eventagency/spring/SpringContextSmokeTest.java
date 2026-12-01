package ru.eventagency.spring;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties={
 "spring.flyway.enabled=false",
 "spring.jpa.hibernate.ddl-auto=create-drop",
 "spring.datasource.url=jdbc:h2:mem:eventagency",
 "spring.datasource.driver-class-name=org.h2.Driver",
 "app.jwt.secret-base64=Q2hhbmdlVGhpcy1FdmVudEFnZW5jeS1Kd3QtU2VjcmV0LUtleS1Ub18zMi1CeXRlcw==",
 "app.bootstrap.password=Adm1n!EventAgency2026"
})
class SpringContextSmokeTest {
 @Test
 void contextLoads(){}
}
