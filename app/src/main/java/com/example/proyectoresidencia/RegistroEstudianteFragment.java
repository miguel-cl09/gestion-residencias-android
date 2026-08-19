package com.example.proyectoresidencia;

import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegistroEstudianteFragment extends Fragment {

    private EditText etUsuario, etNombre, etNoControl, etProyecto, etContraseña, etConfirmar;

    public RegistroEstudianteFragment() {}

    public static RegistroEstudianteFragment newInstance(String param1, String param2) {
        RegistroEstudianteFragment fragment = new RegistroEstudianteFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_registro_estudiante, container, false);

        etUsuario = view.findViewById(R.id.textUsuario);
        etNombre = view.findViewById(R.id.textNombre);
        etNoControl = view.findViewById(R.id.textNoControl);
        etProyecto = view.findViewById(R.id.textProyecto);
        etContraseña = view.findViewById(R.id.registroContraseña);
        etConfirmar = view.findViewById(R.id.registroConfirmarContraseña);

        Button btnRegistro = view.findViewById(R.id.signup_button);
        btnRegistro.setOnClickListener(v -> guardarRegistroEstudiante());

        // Botón para cerrar el registro
        ImageButton btnCerrar = view.findViewById(R.id.btnCerrarRegistro);

        btnCerrar.setOnClickListener(v -> {
            // Regresa al fragmento anterior (el login) del backstack
            requireActivity()
                    .getSupportFragmentManager()
                    .popBackStack();
        });

        ImageView togglePass = view.findViewById(R.id.iv_toggle_registro_password);
        ImageView toggleConfirm = view.findViewById(R.id.iv_toggle_registro_confirm);

        final boolean[] isPassVisible = {false};
        final boolean[] isConfirmVisible = {false};

        //Ojito de "Contraseña"
        togglePass.setOnClickListener(v -> {
            if (isPassVisible[0]) {
                etContraseña.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                togglePass.setImageResource(R.drawable.baseline_visibility_off_24);
            } else {
                etContraseña.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                togglePass.setImageResource(R.drawable.baseline_visibility_24);
            }
            etContraseña.setSelection(etContraseña.getText().length());
            isPassVisible[0] = !isPassVisible[0];
        });

        //Ojito de "Confirmar Contraseña"
        toggleConfirm.setOnClickListener(v -> {
            if (isConfirmVisible[0]) {
                etConfirmar.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                toggleConfirm.setImageResource(R.drawable.baseline_visibility_off_24);
            } else {
                etConfirmar.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                toggleConfirm.setImageResource(R.drawable.baseline_visibility_24);
            }
            etConfirmar.setSelection(etConfirmar.getText().length());
            isConfirmVisible[0] = !isConfirmVisible[0];
        });

        return view;
    }



    private void guardarRegistroEstudiante() {
        String usuario = etUsuario.getText().toString().trim();
        String nombre = etNombre.getText().toString().trim();
        String noControl = etNoControl.getText().toString().trim();
        String proyecto = etProyecto.getText().toString().trim();
        String contraseña = etContraseña.getText().toString().trim();
        String confirmar = etConfirmar.getText().toString().trim();

        if (usuario.isEmpty() || nombre.isEmpty() || noControl.isEmpty() || proyecto.isEmpty()
                || contraseña.isEmpty() || confirmar.isEmpty()) {
            Toast.makeText(getContext(), "Complete todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!contraseña.equals(confirmar)) {
            Toast.makeText(getContext(), "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Validar si el usuario ya existe
        db.collection("usuario")
                .whereEqualTo("usuario", usuario)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        Toast.makeText(getContext(), "El usuario ya está registrado", Toast.LENGTH_SHORT).show();
                    } else {
                        // Crear nuevo registro
                        Map<String, Object> datos = new HashMap<>();
                        datos.put("usuario", usuario);
                        datos.put("nombre", nombre);
                        datos.put("noControl", noControl);
                        datos.put("proyecto", proyecto);
                        datos.put("contraseña", contraseña);
                        datos.put("rol", "Estudiante");
                        datos.put("estado", "Pendiente");

                        db.collection("usuario").add(datos)
                                .addOnSuccessListener(documentReference -> {
                                    String uidAlumno = documentReference.getId();

                                    //Usar getActivity() en vez de requireActivity() para no tronar
                                    FragmentActivity activity = getActivity();
                                    if (activity == null) {
                                        Log.e("RegistroEstudiante", "Activity es null al terminar registro");
                                        return;
                                    }

                                    Toast.makeText(activity, "Registro exitoso", Toast.LENGTH_SHORT).show();
                                    enviarSolicitudADocente(uidAlumno, nombre, noControl, proyecto);

                                    try {
                                        activity.getSupportFragmentManager().popBackStack();
                                    } catch (Exception e) {
                                        Log.e("RegistroEstudiante", "Error al hacer popBackStack", e);
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(getContext(), "Error al registrar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    Log.e("RegistroEstudiante", "Fallo registro", e);
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Error al verificar usuario: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void enviarSolicitudADocente(String uid, String nombre, String noControl, String proyecto) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String correoDocente = "jesus.cc@chilpancingo.tecnm.mx"; // fijo por ahora

        db.collection("docente")
                .whereEqualTo("usuario", correoDocente)
                .get()
                .addOnSuccessListener(query -> {

                    if (!query.isEmpty()) {
                        DocumentReference docDocente = query.getDocuments().get(0).getReference();

                        Map<String, Object> solicitud = new HashMap<>();
                        solicitud.put("uid", uid);
                        solicitud.put("nombre", nombre);
                        solicitud.put("noControl", noControl);
                        solicitud.put("proyecto", proyecto);

                        docDocente.collection("solicitudes")
                                .document(uid)
                                .set(solicitud)
                                .addOnSuccessListener(unused -> {
                                    FragmentActivity activity = getActivity();
                                    if (activity != null) {
                                        Toast.makeText(activity, "Solicitud enviada al docente", Toast.LENGTH_SHORT).show();
                                    } else {
                                        Log.e("RegistroEstudiante", "Activity null al mostrar Toast de solicitud enviada");
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    FragmentActivity activity = getActivity();
                                    if (activity != null) {
                                        Toast.makeText(activity, "Error al enviar solicitud: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                    Log.e("RegistroEstudiante", "Error al enviar solicitud", e);
                                });

                    } else {
                        FragmentActivity activity = getActivity();
                        if (activity != null) {
                            Toast.makeText(activity, "Docente no encontrado", Toast.LENGTH_SHORT).show();
                        }
                        Log.e("RegistroEstudiante", "Docente no encontrado para correo: " + correoDocente);
                    }
                })
                .addOnFailureListener(e -> {
                    FragmentActivity activity = getActivity();
                    if (activity != null) {
                        Toast.makeText(activity, "Error al buscar docente: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                    Log.e("RegistroEstudiante", "Error al buscar docente", e);
                });
    }

}
