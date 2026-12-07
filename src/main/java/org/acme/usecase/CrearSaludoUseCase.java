package org.acme.usecase;

import org.acme.usecase.dto.SaludoResponse;
import org.acme.entity.Saludo;
import org.acme.repository.SaludoRepository;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CrearSaludoUseCase {

    private final SaludoRepository saludoRepository;

    // Inyección por constructor: Quarkus pasa el repositorio (singleton)
    public CrearSaludoUseCase(SaludoRepository saludoRepository) {
        this.saludoRepository = saludoRepository;
    }

    /**
     * @Transactional: Quarkus abre una transacción antes de entrar al método
     * y hace COMMIT al salir (o ROLLBACK si hay una excepción).
     * Todo lo que escribe en la base de datos necesita una transacción.
     */
    @Transactional
    public SaludoResponse ejecutar(String mensaje, String usuario) {
        Saludo saludo = new Saludo(); // entidad = dato -> new está bien
        saludo.mensaje = mensaje;
        saludo.usuario = usuario;
        saludoRepository.persist(saludo);
        Log.infof("CrearSaludoUseCase: saludo guardado con id %d por %s", saludo.id, usuario);
        return SaludoResponse.desde(saludo); // devuelve ya mapeado
    }
}
