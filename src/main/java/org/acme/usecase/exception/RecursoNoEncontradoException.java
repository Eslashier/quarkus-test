package org.acme.usecase.exception;

/**
 * "Lo que buscabas no existe". La lanza un caso de uso.
 *
 * Es una excepción PROPIA, sin nada de HTTP: el caso de uso no sabe que existe un 404.
 * Quien la traduce a 404 es ManejadorDeErrores (en utils/), igual que un
 * exception filter con @Catch() en NestJS.
 *
 * Extiende RuntimeException ("unchecked"): no obliga a poner throws ni try/catch
 * en cada método que la deja pasar (como cualquier throw en TypeScript).
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
