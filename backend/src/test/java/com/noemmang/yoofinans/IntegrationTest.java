package com.noemmang.yoofinans;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

// Test de integración con servidor real en puerto aleatorio y PostgreSQL en contenedor
// La contraseña de la base de datos y la clave JWT son valores de relleno: la conexión real la pone el contenedor
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "POSTGRES_PASSWORD=unused-in-tests", "JWT_SECRET=test-only-secret-with-more-than-32-characters",
        // Todos los tests comparten IP: sin límites altos el registro se bloquearía
        "yoofinans.security.register-limit=100000", "yoofinans.security.login-limit=100000",
        "yoofinans.security.reset-limit=100000",
        // Vacío aunque el .env local tenga clave: los tests nunca envían correos
        "MAIL_PASSWORD=" })
@Import(TestcontainersConfiguration.class)
public @interface IntegrationTest {
}