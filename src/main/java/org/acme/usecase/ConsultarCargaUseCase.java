package org.acme.usecase;

import org.acme.entity.Carga;
import org.acme.repository.CargaRepository;
import org.acme.repository.SaludoRepository;
import org.acme.usecase.dto.CargaResponse;
import org.acme.usecase.exception.RecursoNoEncontradoException;

import jakarta.enterprise.context.ApplicationScoped;

/** Cómo va una carga: cuántos saludos de ese archivo ya están en la BD. */
@ApplicationScoped
public class ConsultarCargaUseCase {

    private final CargaRepository cargaRepository;
    private final SaludoRepository saludoRepository;

    public ConsultarCargaUseCase(CargaRepository cargaRepository, SaludoRepository saludoRepository) {
        this.cargaRepository = cargaRepository;
        this.saludoRepository = saludoRepository;
    }

    public CargaResponse ejecutar(Long id) {
        Carga carga = cargaRepository.findByIdOptional(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la carga " + id));
        long guardados = saludoRepository.contarPorCarga(id);
        long pendientes = Math.max(0, carga.totalFilas - guardados);
        return new CargaResponse(carga.id, carga.nombreArchivo, carga.totalFilas, guardados, pendientes,
                carga.invalidas, pendientes == 0, carga.creadoEn);
    }
}
