package com.example.proyectoresidencia;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.Calendar;
import java.util.HashMap;

public class InformacionPersonalFragment extends Fragment {

    private EditText etNombre, etFechaNac, etCurp, etNumeroControl, etCondiciones;
    private Spinner spinnerSexo, spinnerCarrera;
    private Button btnGuardar;

    private ImageView subirArchivoCredencial, visualizarCredencial;

    private final HashMap<EditText, Boolean> validaciones = new HashMap<>();
    private final HashMap<EditText, Boolean> campoModificado = new HashMap<>();

    private static final int PICK_CREDENCIAL_REQUEST = 1;
    private Uri credencialUri;

    private String urlCredencialExistente = null;



    public InformacionPersonalFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_informacion_personal, container, false);

        // Referencias a los campos
        etNombre = view.findViewById(R.id.etNombrePersonal);
        etFechaNac = view.findViewById(R.id.etFechaNacimiento);
        etCurp = view.findViewById(R.id.etCurpPersonal);
        etNumeroControl = view.findViewById(R.id.etNumeroControl);
        etCondiciones = view.findViewById(R.id.etEnfCondMedicas);

        //Spinner
        spinnerSexo = view.findViewById(R.id.spinnerSexoPersonal);
        spinnerCarrera = view.findViewById(R.id.spinnerCarreraPersonal);

        btnGuardar = view.findViewById(R.id.btnGuardarDatosPersonales);

        subirArchivoCredencial = view.findViewById(R.id.subirArchivoCredencial);
        visualizarCredencial = view.findViewById(R.id.visualizarCredencial);

        etFechaNac.addTextChangedListener(new TextWatcher() {
            private boolean isEditing = false;
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (isEditing) return;
                isEditing = true;

                String input = s.toString().replaceAll("[^\\d]", "");
                StringBuilder formatted = new StringBuilder();
                int selectionPosition = input.length();

                for (int i = 0; i < input.length() && i < 8; i++) {
                    formatted.append(input.charAt(i));
                    if ((i == 1 || i == 3) && i != input.length() - 1) {
                        formatted.append('/');
                        selectionPosition++;
                    }
                }

                etFechaNac.setText(formatted.toString());
                try {
                    etFechaNac.setSelection(selectionPosition);
                } catch (Exception e) {
                    etFechaNac.setSelection(formatted.length());
                }

                isEditing = false;
            }
        });

        configurarSpinners();
        agregarValidadores();

        validarCampos();

        btnGuardar.setOnClickListener(v -> {
            if (btnGuardar.getText().toString().equals("Actualizar datos")) {
                setCamposEnabled(true, 1f);
                btnGuardar.setText("Guardar");

                // ✅ Marcar todos como modificados y forzar validación con el texto actual
                for (EditText campo : validaciones.keySet()) {
                    campoModificado.put(campo, true);
                    String texto = campo.getText().toString().trim();
                    String regex = obtenerRegex(campo);
                    if (regex != null) {
                        validaciones.put(campo, texto.matches(regex));
                    }
                }

                // Si ya hay credencial, no la borres. Solo valida.
                validarCampos();

            } else {
                guardarDatosPersonalesConCredencial();
            }
        });

        //Subir Archivo PDF
        subirArchivoCredencial.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("application/pdf"); // puedes usar "*/*" si aceptas cualquier archivo
            startActivityForResult(Intent.createChooser(intent, "Selecciona tu credencial"), PICK_CREDENCIAL_REQUEST);
        });

        //Visualizar PDF
        visualizarCredencial.setOnClickListener(v -> {
            if (credencialUri != null) {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setDataAndType(credencialUri, "application/pdf");
                intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(intent);
            } else {
                Toast.makeText(getContext(), "No has subido ninguna credencial aún", Toast.LENGTH_SHORT).show();
            }
        });

        mostrarDatosGuardados();

        view.findViewById(R.id.btnCerrar).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack());
        return view;
    }

    private void guardarDatosPersonalesConCredencial() {
        // Validación: debe haber al menos un archivo (nuevo o ya guardado)
        if (credencialUri == null && urlCredencialExistente == null) {
            Toast.makeText(getContext(), "No has seleccionado una credencial", Toast.LENGTH_SHORT).show();
            return;
        }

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
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        String uid = querySnapshot.getDocuments().get(0).getId();
                        StorageReference storageRef = FirebaseStorage.getInstance().getReference()
                                .child("credenciales/" + uid + "/credencial.pdf");

                        // ✅ Verificamos si el archivo seleccionado es local (para subir)
                        if (credencialUri != null && "content".equals(credencialUri.getScheme())) {
                            // Subir nueva credencial desde el dispositivo
                            storageRef.putFile(credencialUri)
                                    .addOnSuccessListener(taskSnapshot -> storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                                        guardarDatosEnFirestore(uri.toString(), db, uid);
                                    }))
                                    .addOnFailureListener(e ->
                                            Toast.makeText(getContext(), "Error al subir el PDF", Toast.LENGTH_SHORT).show());
                        } else if (urlCredencialExistente != null) {
                            // Usar credencial previamente guardada (sin subir)
                            guardarDatosEnFirestore(urlCredencialExistente, db, uid);
                        } else {
                            Toast.makeText(getContext(), "No has seleccionado una credencial válida", Toast.LENGTH_SHORT).show();
                        }

                    } else {
                        Toast.makeText(getContext(), "Usuario no encontrado", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Error al buscar el usuario", Toast.LENGTH_SHORT).show());
    }

    private void guardarDatosEnFirestore(String urlPdf, FirebaseFirestore db, String uid) {
        HashMap<String, Object> datos = new HashMap<>();
        datos.put("nombre", etNombre.getText().toString().trim());
        datos.put("fechaNacimiento", etFechaNac.getText().toString().trim());
        datos.put("curp", etCurp.getText().toString().trim());
        datos.put("numeroControl", etNumeroControl.getText().toString().trim());
        datos.put("condicionesMedicas", etCondiciones.getText().toString().trim());
        datos.put("sexo", spinnerSexo.getSelectedItem().toString());
        datos.put("carrera", spinnerCarrera.getSelectedItem().toString());
        datos.put("urlCredencial", urlPdf);

        db.collection("usuario")
                .document(uid)
                .collection("perfil")
                .document("informacion_personal")
                .set(datos)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(getContext(), "Datos guardados correctamente", Toast.LENGTH_SHORT).show();
                    setCamposEnabled(false, 0.5f);
                    btnGuardar.setText("Actualizar datos");
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Error al guardar en Firestore", Toast.LENGTH_SHORT).show());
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
                        String uid = querySnapshot.getDocuments().get(0).getId();

                        db.collection("usuario")
                                .document(uid)
                                .collection("perfil")
                                .document("informacion_personal")
                                .get()
                                .addOnSuccessListener(doc -> {
                                    if (doc.exists()) {
                                        etNombre.setText(doc.getString("nombre"));
                                        etFechaNac.setText(doc.getString("fechaNacimiento"));
                                        etCurp.setText(doc.getString("curp"));
                                        etNumeroControl.setText(doc.getString("numeroControl"));
                                        etCondiciones.setText(doc.getString("condicionesMedicas"));

                                        setSpinnerFromValue(spinnerSexo, doc.getString("sexo"));
                                        setSpinnerFromValue(spinnerCarrera, doc.getString("carrera"));

                                        urlCredencialExistente = doc.getString("urlCredencial");
                                        if (urlCredencialExistente != null) {
                                            credencialUri = Uri.parse(urlCredencialExistente); // permite visualizar
                                        }

                                        setCamposEnabled(false,0.5f);
                                        btnGuardar.setText("Actualizar datos");
                                    }
                                });
                    }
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
    private void configurarSpinners() {
        ArrayAdapter<CharSequence> adapterSexo = ArrayAdapter.createFromResource(getContext(), R.array.sexo_array, android.R.layout.simple_spinner_item);
        adapterSexo.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSexo.setAdapter(adapterSexo);

        ArrayAdapter<CharSequence> adapterCarrera = ArrayAdapter.createFromResource(getContext(), R.array.carreras_array, android.R.layout.simple_spinner_item);
        adapterCarrera.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCarrera.setAdapter(adapterCarrera);
    }

    private void agregarValidadores() {
        validaciones.clear();

        agregarTextWatcher(etNombre, "^([A-ZÁÉÍÓÚÑ][a-záéíóúñ]+\\s){1,3}[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+$");
        agregarTextWatcher(etFechaNac, "^(\\d{2}/\\d{2}/\\d{4})$"); // dd/mm/yyyy
        agregarTextWatcher(etCurp, "^[A-Z]{4}\\d{6}[HM][A-Z]{5}[0-9A-Z]{2}$");
        agregarTextWatcher(etNumeroControl, "^[A-Z]?[0-9]{8}$");
        agregarTextWatcher(etCondiciones, "^(?i)(ninguna|[a-záéíóúñ\\s]{3,100})$");
    }

    private void agregarTextWatcher(EditText editText, String regex) {
        validaciones.put(editText, false);
        campoModificado.put(editText, false);

        editText.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus && editText.getText().toString().trim().isEmpty()) {
                campoModificado.put(editText, true);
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
    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_CREDENCIAL_REQUEST && data != null && data.getData() != null) {
            credencialUri = data.getData();
            Toast.makeText(getContext(), "Archivo seleccionado correctamente", Toast.LENGTH_SHORT).show();
            validarCampos(); // Vuelve a validar los campos al subir el archivo
        }
    }
    private void setCamposEnabled(boolean enabled, float alpha) {
        View[] campos = {
                etNombre, etFechaNac, etCurp, etNumeroControl, etCondiciones,
                spinnerSexo, spinnerCarrera,
                subirArchivoCredencial
        };

        for (View campo : campos) {
            campo.setEnabled(enabled);
            campo.setAlpha(alpha);
        }
        validarCampos();
    }
    private String obtenerRegex(EditText campo) {
        if (campo == etNombre) return "^([A-ZÁÉÍÓÚÑ][a-záéíóúñ]+\\s){1,3}[A-ZÁÉÍÓÚÑ][a-záéíóúñ]+$";
        if (campo == etFechaNac) return "^(\\d{2}/\\d{2}/\\d{4})$";
        if (campo == etCurp) return "^[A-Z]{4}\\d{6}[HM][A-Z]{5}[0-9A-Z]{2}$";
        if (campo == etNumeroControl) return "^[A-Z]?[0-9]{8}$";
        if (campo == etCondiciones) return "^(?i)(ninguna|[a-záéíóúñ\\s]{3,100})$";
        return null;
    }
    private void validarCampos() {
        boolean todosValidos = true;

        for (Boolean estado : validaciones.values()) {
            if (!estado) {
                todosValidos = false;
                break;
            }
        }
        btnGuardar.setEnabled(todosValidos && (credencialUri != null || urlCredencialExistente != null));

    }
}