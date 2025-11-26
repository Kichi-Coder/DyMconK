package com.example.dymconk.models;

import com.google.firebase.Timestamp;

/**
 * Modelo de datos para Usuario
 */
public class Usuario {

    private String userId;
    private String nombre;
    private String email;
    private int edad;
    private Timestamp fechaRegistro;

    // Constructor vacío requerido por Firebase
    public Usuario() {
    }

    // Constructor completo
    public Usuario(String userId, String nombre, String email, int edad, Timestamp fechaRegistro) {
        this.userId = userId;
        this.nombre = nombre;
        this.email = email;
        this.edad = edad;
        this.fechaRegistro = fechaRegistro;
    }

    // Getters y Setters
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public int getEdad() {
        return edad;
    }

    public void setEdad(int edad) {
        this.edad = edad;
    }

    public Timestamp getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(Timestamp fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }
}