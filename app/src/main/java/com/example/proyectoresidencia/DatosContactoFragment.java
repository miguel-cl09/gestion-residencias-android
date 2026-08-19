package com.example.proyectoresidencia;

import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.*;
import android.widget.*;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;

public class DatosContactoFragment extends Fragment {

    private EditText etTelefono, etEmail, etNombreEmergencia, etTelEmergencia;
    private Button btnGuardar;
    private final HashMap<EditText, Boolean> validaciones = new HashMap<>();

    public DatosContactoFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_datos_contacto, container, false);

        etTelefono = view.findViewById(R.id.etContactoTelefono);
        etEmail = view.findViewById(R.id.etContactoEmail);
        etNombreEmergencia = view.findViewById(R.id.etContEmergenciaNombre);
        etTelEmergencia = view.findViewById(R.id.etcontEmergenciaTelefono);
        btnGuardar = view.findViewById(R.id.btnGuardarContacto);
        btnGuardar.setEnabled(false);

        agregarValidador(etTelefono, "^\\d{10}$");
        agregarValidador(etTelEmergencia, "^\\d{10}$");
        agregarValidador(etNombreEmergencia, "^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]{3,}$");
        agregarValidador(etEmail, Patterns.EMAIL_ADDRESS.pattern());

        btnGuardar.setOnClickListener(v -> {
            if (btnGuardar.getText().toString().equals("Actualizar datos")) {
                setCamposEnabled(true, 1.0f);
                btnGuardar.setText("Guardar cambios");

                // Añade esto para forzar la validación con los valores actuales
                for (EditText campo : validaciones.keySet()) {
                    campoModificado.put(campo, true); // Forzar que se considere como modificado
                }
                validarCampos(); // Revalida inmediatamente
            } else {
                guardarDatosContactoEnFirebase();
            }
        });



        view.findViewById(R.id.btnCerrar).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        //Mostrar datos en los campos
        cargarDatosContactoDesdeFirebase();


        return view;
    }
    private void guardarDatosContactoEnFirebase() {
        PrefManager prefManager = new PrefManager(requireContext());
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) {
            Toast.makeText(getContext(), "Sesión no activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        String uid = snapshot.getDocuments().get(0).getId();

                        HashMap<String, Object> datos = new HashMap<>();
                        datos.put("telefono", etTelefono.getText().toString().trim());
                        datos.put("email", etEmail.getText().toString().trim());
                        datos.put("nombreEmergencia", etNombreEmergencia.getText().toString().trim());
                        datos.put("telefonoEmergencia", etTelEmergencia.getText().toString().trim());

                        db.collection("usuario")
                                .document(uid)
                                .collection("perfil")
                                .document("datos_contacto")
                                .set(datos)
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(getContext(), "Datos de contacto guardados correctamente", Toast.LENGTH_SHORT).show();
                                    setCamposEnabled(false, 0.5f); // Desactiva campos
                                    btnGuardar.setText("Actualizar datos"); // Cambia texto
                                })
                                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al guardar en Firestore", Toast.LENGTH_SHORT).show());
                    } else {
                        Toast.makeText(getContext(), "Usuario no encontrado", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al buscar el usuario", Toast.LENGTH_SHORT).show());
    }
    private void cargarDatosContactoDesdeFirebase() {
        PrefManager prefManager = new PrefManager(requireContext());
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) {
            Toast.makeText(getContext(), "Sesión no activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        String uid = snapshot.getDocuments().get(0).getId();

                        db.collection("usuario")
                                .document(uid)
                                .collection("perfil")
                                .document("datos_contacto")
                                .get()
                                .addOnSuccessListener(document -> {
                                    if (document.exists()) {
                                        etTelefono.setText(document.getString("telefono"));
                                        etEmail.setText(document.getString("email"));
                                        etNombreEmergencia.setText(document.getString("nombreEmergencia"));
                                        etTelEmergencia.setText(document.getString("telefonoEmergencia"));
                                        setCamposEnabled(false, 0.5f);
                                        btnGuardar.setText("Actualizar datos");
                                    }
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(getContext(), "Error al cargar datos", Toast.LENGTH_SHORT).show());
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Error al buscar el usuario", Toast.LENGTH_SHORT).show());
    }
    private final HashMap<EditText, Boolean> campoModificado = new HashMap<>();

    private void agregarValidador(EditText campo, String regex) {
        validaciones.put(campo, false);
        campoModificado.put(campo, false);

        campo.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus && campo.getText().toString().trim().isEmpty()) {
                campoModificado.put(campo, true);
            }
        });

        campo.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String texto = s.toString().trim();
                Drawable iconoIzq = campo.getCompoundDrawables()[0];

                boolean esValido = texto.matches(regex);
                validaciones.put(campo, esValido);

                boolean yaFueModificado = campoModificado.get(campo) || !texto.isEmpty();
                campoModificado.put(campo, true); // Marca como modificado

                if (yaFueModificado) {
                    int icono = esValido ? R.drawable.baseline_check_circle_outline_24 : R.drawable.baseline_highlight_off_24;
                    Drawable iconoDer = ContextCompat.getDrawable(requireContext(), icono);
                    campo.setCompoundDrawablesWithIntrinsicBounds(iconoIzq, null, iconoDer, null);
                } else {
                    campo.setCompoundDrawablesWithIntrinsicBounds(iconoIzq, null, null, null);
                }

                validarCampos();
            }
        });
    }
    private void setCamposEnabled(boolean enabled, float alpha) {
        etTelefono.setEnabled(enabled);
        etEmail.setEnabled(enabled);
        etNombreEmergencia.setEnabled(enabled);
        etTelEmergencia.setEnabled(enabled);

        etTelefono.setAlpha(alpha);
        etEmail.setAlpha(alpha);
        etNombreEmergencia.setAlpha(alpha);
        etTelEmergencia.setAlpha(alpha);
    }

    private void validarCampos() {
        boolean todosValidos = true;

        for (Boolean estado : validaciones.values()) {
            if (!estado) {
                todosValidos = false;
                break;
            }
        }

        // Verifica que los teléfonos no sean iguales
        String tel1 = etTelefono.getText().toString().trim();
        String tel2 = etTelEmergencia.getText().toString().trim();
        boolean telefonosIguales = !tel1.isEmpty() && tel1.equals(tel2);

        if (telefonosIguales) {
            Drawable iconoError = ContextCompat.getDrawable(requireContext(), R.drawable.baseline_highlight_off_24);
            etTelefono.setCompoundDrawablesWithIntrinsicBounds(
                    etTelefono.getCompoundDrawables()[0], null, iconoError, null);
            etTelEmergencia.setCompoundDrawablesWithIntrinsicBounds(
                    etTelEmergencia.getCompoundDrawables()[0], null, iconoError, null);

            btnGuardar.setEnabled(false);
            return;
        }

        btnGuardar.setEnabled(todosValidos && !telefonosIguales);
    }
}