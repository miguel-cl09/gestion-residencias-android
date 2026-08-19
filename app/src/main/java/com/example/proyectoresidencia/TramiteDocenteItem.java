package com.example.proyectoresidencia;

public class TramiteDocenteItem {
    private String idDocumento;   // ej: "solicitud_residencia"
    private String titulo;        // ej: "Solicitud de residencias"
    private String tipo;          // ej: "SOLICITUD" (por si lo usas después)

    public TramiteDocenteItem(String idDocumento, String titulo, String tipo) {
        this.idDocumento = idDocumento;
        this.titulo = titulo;
        this.tipo = tipo;
    }

    public String getIdDocumento() {
        return idDocumento;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getTipo() {
        return tipo;
    }
}
