package com.example.proyectoresidencia;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefManager {

    private static final String PREF_NAME = "usuario_pref";
    private static final String KEY_USUARIO_ACTIVO = "usuario_activo";
    private static final String KEY_ROL = "usuario_rol";

    private SharedPreferences sharedPreferences;
    private SharedPreferences.Editor editor;

    public PrefManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = sharedPreferences.edit();
    }

    // Guardar sesión al iniciar sesión
    public void guardarSesionActiva(String usuario) {
        editor.putString(KEY_USUARIO_ACTIVO, usuario);
        editor.apply();
    }
    public void guardarRol(String rol) {
        editor.putString(KEY_ROL, rol);
        editor.apply();
    }
    public String obtenerRol() {
        return sharedPreferences.getString(KEY_ROL, null);
    }

    public String obtenerSesionActiva() {
        return sharedPreferences.getString(KEY_USUARIO_ACTIVO, null);
    }
    public boolean estaLogueado() {
        return obtenerSesionActiva() != null;
    }
    public void cerrarSesion() {
        editor.remove(KEY_USUARIO_ACTIVO);  // Solo borra la sesión activa
        editor.apply();
    }
}
