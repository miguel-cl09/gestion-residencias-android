package com.example.proyectoresidencia;

import java.util.Date;

public class DocumentoModelo {
    private String nombre;
    private String url;
    private Date fechaSubida;

    public DocumentoModelo() {}

    public DocumentoModelo(String nombre, String url, Date fechaSubida) {
        this.nombre = nombre;
        this.url = url;
        this.fechaSubida = fechaSubida;
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public Date getFechaSubida() { return fechaSubida; }
    public void setFechaSubida(Date fechaSubida) { this.fechaSubida = fechaSubida; }
}
