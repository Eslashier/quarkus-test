package org.acme.controller.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.QueryParam;

/**
 * Los query params de GET /api/pokemon?limite=20&desde=0, agrupados en un DTO.
 *
 * Como en NestJS:
 *   class ListarPokemonQuery {
 *     @IsOptional() @Min(1) @Max(100) limite = 20;
 *     @IsOptional() @Min(0) desde = 0;
 *   }
 *   listar(@Query() query: ListarPokemonQuery)
 *
 * Aquí cada campo dice de qué query param sale (@QueryParam) y su valor por defecto.
 * El controlador lo recibe con @BeanParam y @Valid revisa las validaciones.
 */
public record ListarPokemonQuery(

        @QueryParam("limite")
        @DefaultValue("20")
        @Min(value = 1, message = "El límite debe ser al menos 1")
        @Max(value = 100, message = "El límite no puede ser mayor a 100")
        int limite,

        @QueryParam("desde")
        @DefaultValue("0")
        @Min(value = 0, message = "'desde' no puede ser negativo")
        int desde) {
}
