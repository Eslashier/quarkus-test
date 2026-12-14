package org.acme.usecase;

import java.time.LocalDate;

import org.acme.entity.Saludo;
import org.acme.repository.CargaRepository;
import org.acme.repository.SaludoRepository;
import org.acme.usecase.dto.SaludoResponse;
import org.acme.usecase.exception.RecursoNoEncontradoException;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CrearSaludoUseCase {

    private final SaludoRepository saludoRepository;
    private final CargaRepository cargaRepository;

    // Inyección por constructor: Quarkus pasa los repositorios (singletons)
    public CrearSaludoUseCase(SaludoRepository saludoRepository, CargaRepository cargaRepository) {
        this.saludoRepository = saludoRepository;
        this.cargaRepository = cargaRepository;
    }

    /**
     * @Transactional: Quarkus abre una transacción antes de entrar al método
     * y hace COMMIT al salir (o ROLLBACK si hay una excepción).
     * Todo lo que escribe en la base de datos necesita una transacción.
     */
    @Transactional
    public SaludoResponse ejecutar(String mensaje, String usuario) {
        return ejecutar(mensaje, usuario, null, null);
    }

    /**
     * Con la fecha del saludo y la carga (archivo CSV) de la que viene.
     * La usa el listener de Kafka. cargaId puede ser null (saludo suelto).
     */
    @Transactional
    public SaludoResponse ejecutar(String mensaje, String usuario, LocalDate fecha, Long cargaId) {
        Saludo saludo = new Saludo(); // entidad = dato -> new está bien
        saludo.mensaje = mensaje;
        saludo.usuario = usuario;
        saludo.fecha = fecha;
        if (cargaId != null) {
            saludo.carga = cargaRepository.findByIdOptional(cargaId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la carga " + cargaId));
        }
        saludoRepository.persist(saludo);
        Log.debugf("CrearSaludoUseCase: saludo guardado con id %d por %s", saludo.id, usuario);
        return SaludoResponse.desde(saludo); // devuelve ya mapeado
    }
}
