package org.acme.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Una carga = un archivo CSV subido. Sus saludos apuntan a ella (Saludo.carga),
 * así se puede saber cuántos saludos de cada archivo ya se guardaron.
 */
@Entity
@Table(name = "carga")
public class Carga {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(name = "nombre_archivo", nullable = false)
    public String nombreArchivo;

    /** Filas válidas publicadas en Kafka (se completa al terminar de publicar). */
    @Column(name = "total_filas", nullable = false)
    public int totalFilas;

    /** Filas que no se publicaron por inválidas. */
    @Column(nullable = false)
    public int invalidas;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    public LocalDateTime creadoEn;
}
