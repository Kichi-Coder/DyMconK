package com.example.dymconk.models;

import com.google.firebase.Timestamp;

/**
 * Modelo de datos para Planta
 */
public class Planta {

    private String plantaId;
    private String nombre;
    private String tamano;
    private String lugar;
    private String fechaAdquisicion;
    private Timestamp fechaCreacion;

    // Constructor vacío requerido por Firebase
    public Planta() {
    }

    // Constructor completo
    public Planta(String plantaId, String nombre, String tamano, String lugar,
                  String fechaAdquisicion, Timestamp fechaCreacion) {
        this.plantaId = plantaId;
        this.nombre = nombre;
        this.tamano = tamano;
        this.lugar = lugar;
        this.fechaAdquisicion = fechaAdquisicion;
        this.fechaCreacion = fechaCreacion;
    }

    // Getters y Setters
    public String getPlantaId() {
        return plantaId;
    }

    public void setPlantaId(String plantaId) {
        this.plantaId = plantaId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getTamano() {
        return tamano;
    }

    public void setTamano(String tamano) {
        this.tamano = tamano;
    }

    public String getLugar() {
        return lugar;
    }

    public void setLugar(String lugar) {
        this.lugar = lugar;
    }

    public String getFechaAdquisicion() {
        return fechaAdquisicion;
    }

    public void setFechaAdquisicion(String fechaAdquisicion) {
        this.fechaAdquisicion = fechaAdquisicion;
    }

    public Timestamp getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Timestamp fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}