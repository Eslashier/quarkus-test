package org.acme.usecase;

import java.util.List;

import org.acme.usecase.dto.SaludoResponse;
import org.acme.repository.SaludoRepository;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ListarSaludosUseCase {

    private final SaludoRepository saludoRepository;

    public ListarSaludosUseCase(SaludoRepository saludoRepository) {
        this.saludoRepository = saludoRepository;
    }

    // Solo lee: no necesita @Transactional
    // Devuelve ya mapeado: la entidad no sale del caso de uso
    public List<SaludoResponse> ejecutar() {
        return saludoRepository.listarMasRecientesPrimero().stream()
                .map(SaludoResponse::desde)
                .toList();
    }
}
