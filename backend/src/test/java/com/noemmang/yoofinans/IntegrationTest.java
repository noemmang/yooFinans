package com.noemmang.yoofinans;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

// Test de integración con servidor real en puerto aleatorio y PostgreSQL en contenedor
// La contraseña es un valor de relleno: la conexión real la pone el contenedor
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "POSTGRES_PASSWORD=unused-in-tests")
@Import(TestcontainersConfiguration.class)
public @interface IntegrationTest {
}