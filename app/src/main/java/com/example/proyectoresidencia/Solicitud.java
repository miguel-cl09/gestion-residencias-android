package com.example.proyectoresidencia;

public class Solicitud {
    private String uid;
    private String nombre;
    private String noControl;
    private String proyecto;

    public Solicitud() {}

    public Solicitud(String uid, String nombre, String noControl, String proyecto) {
        this.uid = uid;
        this.nombre = nombre;
        this.noControl = noControl;
        this.proyecto = proyecto;
    }

    public String getUid() { return uid; }
    public String getNombre() { return nombre; }
    public String getNoControl() { return noControl; }
    public String getProyecto() { return proyecto; }

    public void setUid(String uid) { this.uid = uid; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public void setNoControl(String noControl) { this.noControl = noControl; }
    public void setProyecto(String proyecto) { this.proyecto = proyecto; }
}
