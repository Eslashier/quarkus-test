package org.acme.usecase.dto;

/**
 * Una línea del archivo datos/entrenadores.csv:
 *   entrenador,pokemon,nivel
 *   Ash,pikachu,25
 */
public record FilaCsv(
        String entrenador,
        String pokemon,
        int nivel) {

    /** "Ash,pikachu,25" -> FilaCsv("Ash", "pikachu", 25) */
    public static FilaCsv desdeLinea(String linea) {
        String[] columnas = linea.split(",");
        return new FilaCsv(columnas[0].trim(), columnas[1].trim(), Integer.parseInt(columnas[2].trim()));
    }
}
