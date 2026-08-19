package com.example.proyectoresidencia;

public class SeguimientoItem {
    private String id;                 // id del documento en Firestore (actividad1, etc.)
    private int numero;                // 1, 2, 3
    private String titulo;             // nombre de la actividad
    private String nombreArchivo;      // para mostrar en la tarjeta
    private String urlPdf;             // link al PDF
    private String comentariosDocente; // comentario actual
    private String estado;             // EN_REVISION / ACEPTADO / RECHAZADO

    public SeguimientoItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public int getNumero() { return numero; }
    public void setNumero(int numero) { this.numero = numero; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getNombreArchivo() { return nombreArchivo; }
    public void setNombreArchivo(String nombreArchivo) { this.nombreArchivo = nombreArchivo; }

    public String getUrlPdf() { return urlPdf; }
    public void setUrlPdf(String urlPdf) { this.urlPdf = urlPdf; }

    public String getComentariosDocente() { return comentariosDocente; }
    public void setComentariosDocente(String comentariosDocente) { this.comentariosDocente = comentariosDocente; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
