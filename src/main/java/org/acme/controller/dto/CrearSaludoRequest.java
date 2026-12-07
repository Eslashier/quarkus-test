package org.acme.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Lo que el cliente manda en el body del POST:
 *   { "mensaje": "Hola desde Postman", "usuario": "andres" }
 *
 * "record" = clase de solo datos (Java 16+): Java genera constructor,
 * getters, equals y toString. Jackson la convierte desde/hacia JSON.
 *
 * Las anotaciones son de Hibernate Validator (como class-validator en NestJS).
 * Solo se revisan si el controlador pone @Valid en el parámetro
 * (como el ValidationPipe). Si fallan, Quarkus responde 400 solo.
 *
 * ¿Y "que sea string"? Eso lo da el tipo String: Java ya es tipado.
 * Si mandan { "usuario": 123 } Jackson lo convierte a "123";
 * si mandan un objeto o una lista, Jackson falla y responde 400.
 */
public record CrearSaludoRequest(

        @NotBlank(message = "El mensaje es obligatorio")
        @Size(max = 255, message = "El mensaje no puede tener más de 255 caracteres")
        String mensaje,

        @NotBlank(message = "El usuario es obligatorio")
        @Size(max = 50, message = "El usuario no puede tener más de 50 caracteres")
        String usuario) {
}
