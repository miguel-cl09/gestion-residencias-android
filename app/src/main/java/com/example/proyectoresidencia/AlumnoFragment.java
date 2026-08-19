package com.example.proyectoresidencia;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.Source;


public class AlumnoFragment extends Fragment {

    private EditText etNombre, etNumeroControl, etSemestre, etDomicilio, etEmail, etCiudad, etTelefono, etNumSeguro;
    private Spinner spinnerCarrera, spinnerSexo, spinnerSeguro, spinnerAsesor;
    private Button btnGuardar;
    private boolean modoEdicion = true;
    private final HashMap<EditText, Boolean> validaciones = new HashMap<>();
    private final HashMap<EditText, Boolean> campoModificado = new HashMap<>();

    public AlumnoFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_alumno, container, false);

        spinnerCarrera = view.findViewById(R.id.spinnerCarrera);
        spinnerSexo = view.findViewById(R.id.spinnerSexo);
        spinnerSeguro = view.findViewById(R.id.spinnerSeguro);

        etNombre = view.findViewById(R.id.etNombre);
        etNumeroControl = view.findViewById(R.id.etNumeroControl);
        etSemestre = view.findViewById(R.id.etSemestre);
        etDomicilio = view.findViewById(R.id.etDomicilio);
        etEmail = view.findViewById(R.id.etEmail);
        etCiudad = view.findViewById(R.id.etCiudad);
        etTelefono = view.findViewById(R.id.etTelefono);
        btnGuardar = view.findViewById(R.id.btnGuardarEmpresa);
        etNumSeguro = view.findViewById(R.id.etNumSeguro);

        spinnerAsesor = view.findViewById(R.id.spinnerAsesor);

        configurarSpinners();

        agregarValidadores();

        mostrarDatosGuardados();  // Siempre intenta mostrar datos de Firebase

        cargarAsesoresDesdeFirestore(spinnerAsesor);

        btnGuardar.setOnClickListener(v -> {
            if (modoEdicion) {
                guardarDatos();
            } else {
                habilitarFormulario();
            }
        });

        return view;
    }
    private void agregarValidadores(){
        validaciones.clear();

        agregarTextWatcher(etNombre, "^([A-ZÁÉÍÓÚÑ][a-záéíóúñ]+\\s){1,3}[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+$");
        agregarTextWatcher(etNumeroControl, "^[A-Z]?[0-9]{8}$");
        agregarTextWatcher(etDomicilio, "^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ\\.\\,\\-\\#\\s]{5,100}$");
        agregarTextWatcher(etEmail, "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
        agregarTextWatcher(etTelefono, "^[0-9]{10}$");
        agregarTextWatcher(etNumSeguro, "^([0-9]{11}|[A-Z]{4}[0-9]{6}[HM][A-Z]{5}[0-9A-Z]{2})$");
        agregarTextWatcher(etCiudad, "^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]{2,50}$");
        agregarTextWatcher(etSemestre, "^(1[0-2]|[1-9])$");

        validarCampos();
    }
    private void agregarTextWatcher(EditText editText, String regex) {
        validaciones.put(editText, false);
        campoModificado.put(editText, false); // inicialmente no tocado

        editText.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus && editText.getText().toString().trim().isEmpty()) {
                campoModificado.put(editText, true); // si se salió del campo, se considera tocado
            }
        });

        editText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String texto = s.toString().trim();
                Drawable iconoIzquierdo = editText.getCompoundDrawables()[0];

                boolean yaFueModificado = campoModificado.get(editText);

                if (texto.isEmpty()) {
                    validaciones.put(editText, false);

                    if (yaFueModificado) {
                        Drawable iconoError = ContextCompat.getDrawable(requireContext(), R.drawable.baseline_highlight_off_24);
                        editText.setCompoundDrawablesWithIntrinsicBounds(iconoIzquierdo, null, iconoError, null);
                    } else {
                        editText.setCompoundDrawablesWithIntrinsicBounds(iconoIzquierdo, null, null, null);
                    }

                    validarCampos();
                    return;
                }

                campoModificado.put(editText, true);
                boolean valido = texto.matches(regex);
                validaciones.put(editText, valido);

                int icono = valido ? R.drawable.baseline_check_circle_outline_24 : R.drawable.baseline_highlight_off_24;
                Drawable iconoDerecho = ContextCompat.getDrawable(requireContext(), icono);
                editText.setCompoundDrawablesWithIntrinsicBounds(iconoIzquierdo, null, iconoDerecho, null);

                validarCampos();
            }
        });
    }
    private void configurarSpinners() {
        ArrayAdapter<CharSequence> adapterCarrera = ArrayAdapter.createFromResource(getContext(), R.array.carreras_array, android.R.layout.simple_spinner_item);
        adapterCarrera.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCarrera.setAdapter(adapterCarrera);

        ArrayAdapter<CharSequence> adapterSexo = ArrayAdapter.createFromResource(getContext(), R.array.sexo_array, android.R.layout.simple_spinner_item);
        adapterSexo.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSexo.setAdapter(adapterSexo);

        ArrayAdapter<CharSequence> adapterSeguro = ArrayAdapter.createFromResource(getContext(), R.array.seguro, android.R.layout.simple_spinner_item);
        adapterSeguro.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSeguro.setAdapter(adapterSeguro);
    }
    private void guardarDatos() {
        PrefManager prefManager = new PrefManager(requireContext());
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) {
            Toast.makeText(getContext(), "Sesión no activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // 1. Buscar el documento del usuario por su nombre (campo usuario)
        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentReference docRef = querySnapshot.getDocuments().get(0).getReference();

                        HashMap<String, Object> datos = new HashMap<>();
                        datos.put("nombre", etNombre.getText().toString().trim());
                        datos.put("numeroControl", etNumeroControl.getText().toString().trim());
                        datos.put("semestre", etSemestre.getText().toString().trim());
                        datos.put("carrera", spinnerCarrera.getSelectedItem().toString());
                        datos.put("domicilio", etDomicilio.getText().toString().trim());
                        datos.put("email", etEmail.getText().toString().trim());
                        datos.put("ciudad", etCiudad.getText().toString().trim());
                        datos.put("telefono", etTelefono.getText().toString().trim());
                        datos.put("sexo", spinnerSexo.getSelectedItem().toString());
                        datos.put("seguro", spinnerSeguro.getSelectedItem().toString());
                        datos.put("seguroSocial", etNumSeguro.getText().toString().trim());
                        datos.put("asesor", spinnerAsesor.getSelectedItem().toString());


                        // 2. Guardar como subcolección "alumno/datos"
                        docRef.collection("alumno").document("datos")
                                .set(datos)
                                .addOnSuccessListener(aVoid -> {

                                    //actualizar también la carrera en el documento principal "usuario"
                                    String carreraSeleccionada = spinnerCarrera.getSelectedItem().toString();
                                    docRef.update("carrera", carreraSeleccionada);

                                    Toast.makeText(getContext(), "Datos guardados correctamente", Toast.LENGTH_SHORT).show();
                                    modoEdicion = false;
                                    btnGuardar.setText("Actualizar datos");
                                    setCamposEnabled(false, 0.5f);
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(getContext(), "Error al guardar datos", Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        Toast.makeText(getContext(), "Usuario no encontrado", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al buscar usuario", Toast.LENGTH_SHORT).show());
    }
    private void mostrarDatosGuardados() {
        PrefManager prefManager = new PrefManager(requireContext());
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) {
            Toast.makeText(getContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentReference docRef = querySnapshot.getDocuments().get(0).getReference();

                        docRef.collection("alumno").document("datos")
                                .get()
                                .addOnSuccessListener(snapshot -> {
                                    if (snapshot.exists()) {
                                        etNombre.setText(snapshot.getString("nombre"));
                                        etNumeroControl.setText(snapshot.getString("numeroControl"));
                                        etSemestre.setText(snapshot.getString("semestre"));
                                        etDomicilio.setText(snapshot.getString("domicilio"));
                                        etEmail.setText(snapshot.getString("email"));
                                        etCiudad.setText(snapshot.getString("ciudad"));
                                        etTelefono.setText(snapshot.getString("telefono"));
                                        etNumSeguro.setText(snapshot.getString("seguroSocial"));

                                        setSpinnerFromValue(spinnerCarrera, snapshot.getString("carrera"));
                                        setSpinnerFromValue(spinnerSexo, snapshot.getString("sexo"));
                                        setSpinnerFromValue(spinnerSeguro, snapshot.getString("seguro"));
                                        setSpinnerFromValue(spinnerAsesor, snapshot.getString("asesor"));

                                        modoEdicion = false;
                                        btnGuardar.setText("Actualizar datos");
                                        setCamposEnabled(false, 0.5f);
                                        validarCampos();
                                    }
                                });
                    } else {
                        Toast.makeText(getContext(), "Usuario no encontrado", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Error al cargar datos: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
    private void setSpinnerFromValue(Spinner spinner, String valor) {
        if (valor == null) return;

        for (int i = 0; i < spinner.getCount(); i++) {
            if (spinner.getItemAtPosition(i).toString().equalsIgnoreCase(valor)) {
                spinner.setSelection(i);
                break;
            }
        }
    }

    private void habilitarFormulario() {
        modoEdicion = true;
        btnGuardar.setText("Guardar Alumno");
        setCamposEnabled(true, 1.0f);
        validarCampos();
    }
    private void setCamposEnabled(boolean enabled, float alpha) {
        View[] campos = {
                etNombre, etNumeroControl, etSemestre, etDomicilio, etEmail, etCiudad, etTelefono,
                spinnerCarrera, spinnerSexo, spinnerSeguro, etNumSeguro, spinnerAsesor
        };
        for (View campo : campos) {
            campo.setEnabled(enabled);
            campo.setAlpha(alpha);
        }
    }
    private void validarCampos() {
        boolean todosValidos = true;
        for (Boolean estado : validaciones.values()) {
            if (!estado) {
                todosValidos = false;
                break;
            }
        }
        btnGuardar.setEnabled(todosValidos);
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }
    private void cargarAsesoresDesdeFirestore(Spinner spinner) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        ArrayList<String> listaAsesores = new ArrayList<>();

        db.collection("docente")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    for (var doc : querySnapshot.getDocuments()) {
                        String nombre = doc.getString("usuario");
                        if (nombre != null) {
                            listaAsesores.add(nombre);
                        }
                    }

                    ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, listaAsesores);
                    adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinner.setAdapter(adapter);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Error al cargar asesores", Toast.LENGTH_SHORT).show();
                });
    }
}
