package org.acme.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Entidad = una fila de la tabla "saludo".
 *
 * No hay migraciones: Hibernate crea la tabla a partir de esta clase al arrancar
 * (quarkus.hibernate-orm.schema-management.strategy=update).
 * Agregar un campo aquí agrega la columna; renombrarlo o borrarlo NO cambia la columna vieja.
 *
 * Es una clase de datos: se crea con new, no se inyecta.
 * Los campos son públicos por simplicidad (Hibernate los lee directamente),
 * como las propiedades de una entidad de TypeORM.
 */
@Entity
@Table(name = "saludo")
public class Saludo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // el id lo genera PostgreSQL (IDENTITY)
    public Long id;

    @Column(nullable = false)
    public String mensaje;

    /**
     * Quién creó el saludo. OJO: en la BD es nullable A PROPÓSITO.
     * La tabla ya tiene filas sin usuario; con "update" Hibernate haría
     * ALTER TABLE ... ADD COLUMN usuario ... NOT NULL y PostgreSQL lo rechaza
     * (las filas viejas quedarían con null). Sin migraciones no hay cómo rellenarlas,
     * así que la regla "obligatorio" vive en el DTO (validación), no en la tabla.
     */
    @Column(length = 50)
    public String usuario;

    /**
     * Fecha del saludo según quien lo envió (por ejemplo, la columna "fecha" del CSV).
     * Distinta de creadoEn, que es cuándo se guardó en la BD.
     * Nullable: la tabla ya tiene filas sin fecha (con "update" no se puede agregar NOT NULL).
     */
    public LocalDate fecha;

    /**
     * La carga (archivo CSV) de la que vino este saludo. Null si se creó por la API.
     *
     * @ManyToOne = muchos saludos -> una carga (como @ManyToOne en TypeORM).
     * En la tabla es la columna carga_id, con llave foránea hacia carga.id.
     * LAZY: al leer un saludo NO se trae la carga, salvo que se use.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "carga_id")
    public Carga carga;

    @CreationTimestamp // Hibernate pone la fecha y hora al insertar
    @Column(name = "creado_en", nullable = false, updatable = false)
    public LocalDateTime creadoEn;
}
