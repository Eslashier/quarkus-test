package org.acme.usecase;

import java.util.List;

import org.acme.entity.Saludo;
import org.acme.repository.SaludoRepository;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ListarSaludosUseCase {

    private final SaludoRepository saludoRepository;

    public ListarSaludosUseCase(SaludoRepository saludoRepository) {
        this.saludoRepository = saludoRepository;
    }

    // Solo lee: no necesita @Transactional
    public List<Saludo> ejecutar() {
        return saludoRepository.listarMasRecientesPrimero();
    }
}
