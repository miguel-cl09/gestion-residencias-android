package com.example.proyectoresidencia;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashMap;

public class EmpresaFragment extends Fragment {

    private Spinner spinnerSector;
    private EditText etNombreEmpresa, rfc, etDomicilioEmpresa, etColonia, etCP, etFax, etCiudad,
            etTelefono, etMision, etNombreTitular, etNombreAsesorExterno, etNombreFirma, etPuestoTitular, etPuestoAsesorExterno, etPuestoNombreFirma;
    private Button btnGuardar;
    private SharedPreferences prefs;
    private boolean empresaGuardada;
    private boolean enModoEdicion = false;
    private View[] campos;
    private final String ARCHIVO_EMPRESA = "empresa.txt";

    private final HashMap<EditText, Boolean> validaciones = new HashMap<>();

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_empresa, container, false);

        prefs = requireActivity().getSharedPreferences("datos_empresa", 0);
        empresaGuardada = prefs.getBoolean("empresa_guardada", false);

        spinnerSector = view.findViewById(R.id.spinnerSector);
        etNombreEmpresa = view.findViewById(R.id.etNombreEmpresa);
        rfc = view.findViewById(R.id.rfc);
        etDomicilioEmpresa = view.findViewById(R.id.etDomicilioEmpresa);
        etColonia = view.findViewById(R.id.etColonia);
        etCP = view.findViewById(R.id.etCP);
        etFax = view.findViewById(R.id.etFax);
        etCiudad = view.findViewById(R.id.etCiudad);
        etTelefono = view.findViewById(R.id.etTelefono);
        etMision = view.findViewById(R.id.etMision);
        etNombreTitular = view.findViewById(R.id.etNombreTitular);
        etNombreAsesorExterno = view.findViewById(R.id.etNombreAsesorExterno);
        etNombreFirma = view.findViewById(R.id.etNombreFirma);
        btnGuardar = view.findViewById(R.id.btnGuardarEmpresa);
        etPuestoTitular = view.findViewById(R.id.etPuestoTitular);
        etPuestoAsesorExterno = view.findViewById(R.id.etPuestoAsesorExterno);
        etPuestoNombreFirma = view.findViewById(R.id.etPuestoNombreFirma);

        campos = new View[]{
                etNombreEmpresa, rfc, etDomicilioEmpresa, etColonia, etCP, etFax, etCiudad,
                etTelefono, etMision, etNombreTitular, etNombreAsesorExterno, etNombreFirma, spinnerSector, etPuestoTitular,
                etPuestoAsesorExterno, etPuestoNombreFirma
        };

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                getContext(),
                R.array.sector,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSector.setAdapter(adapter);

        spinnerSector.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                validarCampos();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        agregarValidadores();
        cargarDatosEmpresa();

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                validarCampos();
            }
            @Override public void afterTextChanged(Editable s) {}
        };

        for (View campo : campos) {
            if (campo instanceof EditText) {
                ((EditText) campo).addTextChangedListener(watcher);
            }
        }

        btnGuardar.setOnClickListener(v -> {
            if (!empresaGuardada || enModoEdicion) {
                PrefManager prefManager = new PrefManager(requireContext());
                String nombreUsuario = prefManager.obtenerSesionActiva();

                if (nombreUsuario == null) {
                    Toast.makeText(getContext(), "Sesión no activa", Toast.LENGTH_SHORT).show();
                    return;
                }

                HashMap<String, Object> datos = new HashMap<>();
                datos.put("nombre_empresa", etNombreEmpresa.getText().toString().trim());
                datos.put("rfc", rfc.getText().toString().trim());
                datos.put("domicilio", etDomicilioEmpresa.getText().toString().trim());
                datos.put("colonia", etColonia.getText().toString().trim());
                datos.put("cp", etCP.getText().toString().trim());
                datos.put("fax", etFax.getText().toString().trim());
                datos.put("ciudad", etCiudad.getText().toString().trim());
                datos.put("telefono", etTelefono.getText().toString().trim());
                datos.put("mision", etMision.getText().toString().trim());
                datos.put("titular", etNombreTitular.getText().toString().trim());
                datos.put("asesor", etNombreAsesorExterno.getText().toString().trim());
                datos.put("firma", etNombreFirma.getText().toString().trim());
                datos.put("sector", spinnerSector.getSelectedItem().toString());
                datos.put("puesto_titular", etPuestoTitular.getText().toString().trim());
                datos.put("puesto_asesor_externo", etPuestoAsesorExterno.getText().toString().trim());
                datos.put("puesto_nombre_firma", etPuestoNombreFirma.getText().toString().trim());

                FirebaseFirestore db = FirebaseFirestore.getInstance();
                db.collection("usuario")
                        .whereEqualTo("usuario", nombreUsuario)
                        .get()
                        .addOnSuccessListener(querySnapshot -> {
                            if (!querySnapshot.isEmpty()) {
                                querySnapshot.getDocuments().get(0).getReference()
                                        .collection("empresa").document("datos")
                                        .set(datos)
                                        .addOnSuccessListener(aVoid -> {
                                            guardarArchivoEmpresa();  // <-- lo mantienes si el PDF lo usa
                                            empresaGuardada = true;
                                            enModoEdicion = false;
                                            setCamposEnabled(false, 0.5f);
                                            btnGuardar.setText("Actualizar datos de la empresa");
                                            btnGuardar.setEnabled(true);

                                            Toast.makeText(getContext(), "Datos de la empresa guardados correctamente", Toast.LENGTH_SHORT).show();
                                        })
                                        .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al guardar en Firebase", Toast.LENGTH_SHORT).show());
                            } else {
                                Toast.makeText(getContext(), "Usuario no encontrado", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al buscar usuario", Toast.LENGTH_SHORT).show());

            } else {
                enModoEdicion = true;
                setCamposEnabled(true, 1.0f);
                btnGuardar.setText("Guardar datos de la empresa");
                validarCampos();
            }
        });
        return view;
    }
    private void agregarValidadores(){
        agregarTextWatcher(etNombreEmpresa, "^[A-Za-zÁÉÍÓÚáéíóúñÑ0-9.,\\-\\s]{3,100}$");
        agregarTextWatcher(rfc, "^[A-ZÑ&]{3,4}\\d{6}[A-Z0-9]{3}$");
        agregarTextWatcher(etDomicilioEmpresa, ".{5,100}");
        agregarTextWatcher(etColonia, ".{3,50}");
        agregarTextWatcher(etCP, "^\\d{5}$");
        agregarTextWatcher(etFax, "^\\d{10}$");
        agregarTextWatcher(etCiudad, "^[A-Za-zÁÉÍÓÚáéíóúñÑ\\s]{2,50}$");
        agregarTextWatcher(etTelefono, "^\\d{10}$");
        agregarTextWatcher(etMision, ".{10,300}");
        agregarTextWatcher(etNombreTitular, "^[A-Za-zÁÉÍÓÚáéíóúñÑ\\s]{5,100}$");
        agregarTextWatcher(etNombreAsesorExterno, "^[A-Za-zÁÉÍÓÚáéíóúñÑ\\s]{5,100}$");
        agregarTextWatcher(etNombreFirma, "^[A-Za-zÁÉÍÓÚáéíóúñÑ\\s]{5,100}$");
        agregarTextWatcher(etPuestoTitular, ".{3,50}");
        agregarTextWatcher(etPuestoAsesorExterno, ".{3,50}");
        agregarTextWatcher(etPuestoNombreFirma, ".{3,50}");

    }
    private void agregarTextWatcher(EditText editText, String regex) {
        validaciones.put(editText, false);
        editText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String texto = s.toString().trim();

                boolean valido = !texto.isEmpty() && texto.matches(regex);
                validaciones.put(editText, valido);

                int icono = texto.isEmpty() ? 0 :
                        (valido ? R.drawable.baseline_check_circle_outline_24 : R.drawable.baseline_highlight_off_24);


                Drawable iconoIzquierdo = editText.getCompoundDrawables()[0];
                Drawable iconoDerecho = icono == 0 ? null : ContextCompat.getDrawable(requireContext(), icono);
                editText.setCompoundDrawablesWithIntrinsicBounds(iconoIzquierdo, null, iconoDerecho, null);

                validarCampos();
            }

        });
    }

    private void guardarArchivoEmpresa() {
        StringBuilder datos = new StringBuilder();
        datos.append("nombre_empresa=").append(etNombreEmpresa.getText().toString().trim()).append("\n");
        datos.append("rfc=").append(rfc.getText().toString().trim()).append("\n");
        datos.append("domicilio=").append(etDomicilioEmpresa.getText().toString().trim()).append("\n");
        datos.append("colonia=").append(etColonia.getText().toString().trim()).append("\n");
        datos.append("cp=").append(etCP.getText().toString().trim()).append("\n");
        datos.append("fax=").append(etFax.getText().toString().trim()).append("\n");
        datos.append("ciudad=").append(etCiudad.getText().toString().trim()).append("\n");
        datos.append("telefono=").append(etTelefono.getText().toString().trim()).append("\n");
        datos.append("mision=").append(etMision.getText().toString().trim()).append("\n");
        datos.append("titular=").append(etNombreTitular.getText().toString().trim()).append("\n");
        datos.append("asesor=").append(etNombreAsesorExterno.getText().toString().trim()).append("\n");
        datos.append("firma=").append(etNombreFirma.getText().toString().trim()).append("\n");
        datos.append("sector=").append(spinnerSector.getSelectedItem().toString()).append("\n");
        datos.append("puesto_titular=").append(etPuestoTitular.getText().toString().trim()).append("\n");
        datos.append("puesto_asesor_externo=").append(etPuestoAsesorExterno.getText().toString().trim()).append("\n");
        datos.append("puesto_nombre_firma=").append(etPuestoNombreFirma.getText().toString().trim()).append("\n");

        try {
            requireContext().openFileOutput(ARCHIVO_EMPRESA, Context.MODE_PRIVATE)
                    .write(datos.toString().getBytes());
        } catch (Exception e) {
            Toast.makeText(getContext(), "Error al guardar archivo empresa.txt", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    private void cargarDatosEmpresa() {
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
                        docRef.collection("empresa").document("datos")
                                .get()
                                .addOnSuccessListener(snapshot -> {
                                    if (snapshot.exists()) {
                                        etNombreEmpresa.setText(snapshot.getString("nombre_empresa"));
                                        rfc.setText(snapshot.getString("rfc"));
                                        etDomicilioEmpresa.setText(snapshot.getString("domicilio"));
                                        etColonia.setText(snapshot.getString("colonia"));
                                        etCP.setText(snapshot.getString("cp"));
                                        etFax.setText(snapshot.getString("fax"));
                                        etCiudad.setText(snapshot.getString("ciudad"));
                                        etTelefono.setText(snapshot.getString("telefono"));
                                        etMision.setText(snapshot.getString("mision"));
                                        etNombreTitular.setText(snapshot.getString("titular"));
                                        etNombreAsesorExterno.setText(snapshot.getString("asesor"));
                                        etNombreFirma.setText(snapshot.getString("firma"));
                                        setSpinnerFromValue(spinnerSector, snapshot.getString("sector"));
                                        etPuestoTitular.setText(snapshot.getString("puesto_titular"));
                                        etPuestoAsesorExterno.setText(snapshot.getString("puesto_asesor_externo"));
                                        etPuestoNombreFirma.setText(snapshot.getString("puesto_nombre_firma"));

                                        empresaGuardada = true;
                                        enModoEdicion = false;
                                        setCamposEnabled(false, 0.5f);
                                        btnGuardar.setText("Actualizar datos de la empresa");
                                    } else {
                                        enModoEdicion = true;
                                        setCamposEnabled(true, 1f);
                                        btnGuardar.setText("Guardar datos de la empresa");
                                    }

                                    validarCampos();
                                });
                    } else {
                        Toast.makeText(getContext(), "Usuario no encontrado", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al cargar datos: " + e.getMessage(), Toast.LENGTH_SHORT).show());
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



    private void setCamposEnabled(boolean enabled, float alpha) {
        for (View campo : campos) {
            campo.setEnabled(enabled);
            campo.setAlpha(alpha);
        }
    }

    private void validarCampos() {
        boolean todosValidos = true;
        for (Boolean estado : validaciones.values()){
            if (!estado){
                todosValidos = false;
                break;
            }
        }


        if (enModoEdicion) {
            btnGuardar.setEnabled(todosValidos);
        } else if (empresaGuardada && todosValidos) {
            btnGuardar.setEnabled(true);
        } else {
            btnGuardar.setEnabled(false);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        BottomNavigationView bottomNav = getActivity().findViewById(R.id.bottomNavigationView);
        if (bottomNav != null) {
            bottomNav.setEnabled(true);
            for (int i = 0; i < bottomNav.getMenu().size(); i++) {
                bottomNav.getMenu().getItem(i).setEnabled(true);
            }
        }
    }
}