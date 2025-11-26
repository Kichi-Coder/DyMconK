package com.example.dymconk.models;

import com.google.firebase.Timestamp;

/**
 * Modelo de datos para Huerto
 */
public class Huerto {

    private String huertoId;
    private String nombre;
    private String dimension;
    private String cultivoAnterior;
    private String fechaSiembra;
    private String fechaCosecha;
    private Timestamp fechaCreacion;

    // Constructor vacío requerido por Firebase
    public Huerto() {
    }

    // Constructor completo
    public Huerto(String huertoId, String nombre, String dimension, String cultivoAnterior,
                  String fechaSiembra, String fechaCosecha, Timestamp fechaCreacion) {
        this.huertoId = huertoId;
        this.nombre = nombre;
        this.dimension = dimension;
        this.cultivoAnterior = cultivoAnterior;
        this.fechaSiembra = fechaSiembra;
        this.fechaCosecha = fechaCosecha;
        this.fechaCreacion = fechaCreacion;
    }

    // Getters y Setters
    public String getHuertoId() {
        return huertoId;
    }

    public void setHuertoId(String huertoId) {
        this.huertoId = huertoId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDimension() {
        return dimension;
    }

    public void setDimension(String dimension) {
        this.dimension = dimension;
    }

    public String getCultivoAnterior() {
        return cultivoAnterior;
    }

    public void setCultivoAnterior(String cultivoAnterior) {
        this.cultivoAnterior = cultivoAnterior;
    }

    public String getFechaSiembra() {
        return fechaSiembra;
    }

    public void setFechaSiembra(String fechaSiembra) {
        this.fechaSiembra = fechaSiembra;
    }

    public String getFechaCosecha() {
        return fechaCosecha;
    }

    public void setFechaCosecha(String fechaCosecha) {
        this.fechaCosecha = fechaCosecha;
    }

    public Timestamp getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Timestamp fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
