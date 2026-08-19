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
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;


import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.itextpdf.text.Element;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfStamper;


import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;

public class ProyectoFragment extends Fragment {

    private EditText etNomProy, etPeriodoProyectado;
    private Spinner spinnerOpcionElegida, spinnerNumResidentes;
    private Button btnGuardarProyecto, btn_pdf;

    private boolean modoEdicion;
    private boolean proyectoGuardado;
    private final String ARCHIVO_PROYECTO = "proyecto.txt";
    private final String ARCHIVO_EMPRESA = "empresa.txt";
    private final String ARCHIVO_ALUMNO = "alumno.txt";
    private final HashMap<EditText, Boolean> validaciones = new HashMap<>();
    private boolean cargandoDatos = false;
    private boolean usuarioEmpezoAEditar = false;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_proyecto, container, false);

        etNomProy = view.findViewById(R.id.etNomProy);
        etPeriodoProyectado = view.findViewById(R.id.etPeriodoProyectado);
        spinnerNumResidentes = view.findViewById(R.id.etNumResidentes);
        spinnerOpcionElegida = view.findViewById(R.id.etOpcionElegida);

        btnGuardarProyecto = view.findViewById(R.id.btn_guardar_proyecto);
        btn_pdf = view.findViewById(R.id.btn_pdf);


        // Adaptadores
        ArrayAdapter<CharSequence> adapterOpcion = ArrayAdapter.createFromResource(
                getContext(), R.array.opcion_elegida, android.R.layout.simple_spinner_item);
        adapterOpcion.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerOpcionElegida.setAdapter(adapterOpcion);

        ArrayAdapter<CharSequence> adapterResidentes = ArrayAdapter.createFromResource(
                getContext(), R.array.numResidentes, android.R.layout.simple_spinner_item);
        adapterResidentes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerNumResidentes.setAdapter(adapterResidentes);


        modoEdicion = true;
        proyectoGuardado = false;
        desbloquearCamposProyecto();
        btnGuardarProyecto.setText("Guardar proyecto");

// Solo intenta cargar datos si ya existe un proyecto guardado local o en Firestore
        mostrarDatosGuardados();



        agregarValidadores();

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                validarBotones();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };

        etNomProy.addTextChangedListener(watcher);
        etPeriodoProyectado.addTextChangedListener(watcher);

        spinnerOpcionElegida.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                validarBotones();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });

        spinnerNumResidentes.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                validarBotones();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
            }
        });

        btnGuardarProyecto.setOnClickListener(v -> {
            if (modoEdicion) {
                guardarDatos();
                proyectoGuardado = true;

                validarCamposManualmente();
                validarTodoDesdeCero();
            } else {
                modoEdicion = true;
                desbloquearCamposProyecto();
                btnGuardarProyecto.setText("Guardar proyecto");
            }
        });

        //PDF
        btn_pdf.setOnClickListener(v -> {
            generarPDFYMostrar();
        });

        btn_pdf.setEnabled(false);
        btn_pdf.post(this::validarBotones);

        return view;
    }

    private void agregarValidadores() {
        agregarTextWatcher(etNomProy, "^.{3,100}$");
        agregarTextWatcher(etPeriodoProyectado, "^\\w+\\s*-\\s*\\w+$");

    }

    private void agregarTextWatcher(EditText editText, String regex) {
        validaciones.put(editText, false);
        editText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                usuarioEmpezoAEditar = true;
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (cargandoDatos) return;

                boolean valido = s.toString().trim().matches(regex);
                validaciones.put(editText, valido);

                Drawable leftDrawable = editText.getCompoundDrawables()[0]; // Conserva el ícono izquierdo

                Drawable rightDrawable = (!s.toString().isEmpty())
                        ? ContextCompat.getDrawable(requireContext(),
                        valido ? R.drawable.baseline_check_circle_outline_24 : R.drawable.baseline_highlight_off_24)
                        : null;
                editText.setCompoundDrawablesWithIntrinsicBounds(leftDrawable, null, rightDrawable, null);
                validarBotones();
            }
        });
    }

    private void guardarDatos() {
        PrefManager prefManager = new PrefManager(requireContext());
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) {
            Toast.makeText(getContext(), "Sesión no activa", Toast.LENGTH_SHORT).show();
            return;
        }

        String nombre = etNomProy.getText().toString().trim();
        String periodo = etPeriodoProyectado.getText().toString().trim();
        String numRes = spinnerNumResidentes.getSelectedItem().toString();
        String opcion = spinnerOpcionElegida.getSelectedItem().toString();

        if (numRes.isEmpty() || opcion.isEmpty()) {
            Toast.makeText(getContext(), "Selecciona opción y número de residentes", Toast.LENGTH_SHORT).show();
            return;
        }

        HashMap<String, Object> datos = new HashMap<>();
        datos.put("nombre", nombre);
        datos.put("periodo", periodo);
        datos.put("residentes", numRes);
        datos.put("opcion", opcion);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        querySnapshot.getDocuments().get(0).getReference()
                                .collection("proyecto")
                                .document("datos")
                                .set(datos)
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(getContext(), "Datos del proyecto guardados correctamente", Toast.LENGTH_SHORT).show();
                                    mostrarDatosGuardados(); // ← Llama a la nueva versión también

                                })
                                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al guardar proyecto", Toast.LENGTH_SHORT).show());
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

        cargandoDatos = true;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        querySnapshot.getDocuments().get(0).getReference()
                                .collection("proyecto")
                                .document("datos")
                                .get()
                                .addOnSuccessListener(snapshot -> {
                                    if (snapshot.exists()) {
                                        etNomProy.setText(snapshot.getString("nombre"));
                                        etPeriodoProyectado.setText(snapshot.getString("periodo"));
                                        setSpinnerFromValue(spinnerNumResidentes, snapshot.getString("residentes"));
                                        setSpinnerFromValue(spinnerOpcionElegida, snapshot.getString("opcion"));

                                        proyectoGuardado = true;
                                        modoEdicion = false;
                                        bloquearCamposProyecto();
                                        btnGuardarProyecto.setText("Actualizar datos del proyecto");
                                    } else {
                                        proyectoGuardado = false;
                                        modoEdicion = true;
                                        desbloquearCamposProyecto();
                                        btnGuardarProyecto.setText("Guardar proyecto");
                                    }

                                    validarTodoDesdeCero();
                                    validarCamposManualmente();
                                    validarBotones();

                                    validarCamposManualmente();
                                    validarBotones();
                                });
                    } else {
                        Toast.makeText(getContext(), "Usuario no encontrado", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Error al cargar datos: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                })
                .addOnCompleteListener(task -> cargandoDatos = false);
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
    private void validarCamposManualmente() {
        for (EditText campo : validaciones.keySet()) {
            String texto = campo.getText().toString().trim();
            boolean valido = false;

            if (campo == etNomProy) {
                valido = texto.matches("^.{3,100}$");
            } else if (campo == etPeriodoProyectado) {
                valido = texto.matches("^\\w+\\s*-\\s*\\w+$");
            }

            validaciones.put(campo, valido);

            Drawable leftDrawable = campo.getCompoundDrawables()[0];

            Drawable rightDrawable = (!texto.isEmpty())
                    ? ContextCompat.getDrawable(requireContext(),
                    valido ? R.drawable.baseline_check_circle_outline_24 : R.drawable.baseline_highlight_off_24)
                    : null;

            campo.setCompoundDrawablesWithIntrinsicBounds(leftDrawable, null, rightDrawable, null);
        }
    }

    private boolean archivoExisteAlumno() {
        return requireContext().getFileStreamPath(ARCHIVO_ALUMNO).exists();
    }

    private void bloquearCamposProyecto() {
        View[] campos = { etNomProy, etPeriodoProyectado, spinnerNumResidentes, spinnerOpcionElegida };
        for (View campo : campos) {
            campo.setEnabled(false);
            campo.setAlpha(0.5f);
        }
    }

    private void desbloquearCamposProyecto() {
        View[] campos = { etNomProy, etPeriodoProyectado, spinnerNumResidentes, spinnerOpcionElegida };
        for (View campo : campos) {
            campo.setEnabled(true);
            campo.setAlpha(1.0f);
        }
    }

    private void validarBotones() {
        final boolean camposValidos = validaciones.values().stream().allMatch(Boolean::booleanValue);

        btnGuardarProyecto.setEnabled(camposValidos);

        // Mantenemos la validación original para PDF
        SharedPreferences prefsEmp = requireActivity().getSharedPreferences("datos_empresa", Context.MODE_PRIVATE);
        SharedPreferences prefsProy = requireActivity().getSharedPreferences("datos_proyecto", Context.MODE_PRIVATE);
        boolean empresaLocal = prefsEmp.getBoolean("empresa_guardada", false);
        boolean proyectoLocal = prefsProy.getBoolean("proyecto_guardado", false);
        boolean activarPDFLocal = empresaLocal && archivoExisteAlumno() && proyectoLocal;

        btn_pdf.setEnabled(activarPDFLocal);
        btn_pdf.setAlpha(activarPDFLocal ? 1f : 0.5f);

        PrefManager prefManager = new PrefManager(requireContext());
        String nombreUsuario = prefManager.obtenerSesionActiva();
        if (nombreUsuario == null) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("usuario")
                .whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentReference userRef = querySnapshot.getDocuments().get(0).getReference();

                        Task<DocumentSnapshot> empresaTask = userRef.collection("empresa").document("datos").get();
                        Task<DocumentSnapshot> alumnoTask = userRef.collection("alumno").document("datos").get();
                        Task<DocumentSnapshot> proyectoTask = userRef.collection("proyecto").document("datos").get();

                        Tasks.whenAllSuccess(empresaTask, alumnoTask, proyectoTask)
                                .addOnSuccessListener(results -> {
                                    boolean empresaExiste = ((DocumentSnapshot) results.get(0)).exists();
                                    boolean alumnoExiste = ((DocumentSnapshot) results.get(1)).exists();
                                    boolean proyectoExiste = ((DocumentSnapshot) results.get(2)).exists();

                                    SharedPreferences.Editor editorEmp = prefsEmp.edit();
                                    editorEmp.putBoolean("empresa_guardada", empresaExiste);
                                    editorEmp.apply();

                                    SharedPreferences.Editor editorProy = prefsProy.edit();
                                    editorProy.putBoolean("proyecto_guardado", proyectoExiste);
                                    editorProy.apply();

                                    // No afecta al botón de guardar proyecto
                                    boolean activarPDF = empresaExiste && alumnoExiste && proyectoExiste;
                                    btn_pdf.setEnabled(activarPDF);
                                    btn_pdf.setAlpha(activarPDF ? 1f : 0.5f);
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    btn_pdf.setEnabled(activarPDFLocal);
                    btn_pdf.setAlpha(activarPDFLocal ? 1f : 0.5f);
                });
    }

    private void generarPDFYMostrar() {
        PrefManager prefManager = new PrefManager(requireContext());
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) {
            Toast.makeText(getContext(), "Sesión no activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario").whereEqualTo("usuario", nombreUsuario)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentReference docRef = querySnapshot.getDocuments().get(0).getReference();

                        Task<DocumentSnapshot> alumnoTask = docRef.collection("alumno").document("datos").get();
                        Task<DocumentSnapshot> empresaTask = docRef.collection("empresa").document("datos").get();
                        Task<DocumentSnapshot> proyectoTask = docRef.collection("proyecto").document("datos").get();

                        Tasks.whenAllSuccess(alumnoTask, empresaTask, proyectoTask)
                                .addOnSuccessListener(results -> {
                                    DocumentSnapshot alumnoSnap = (DocumentSnapshot) results.get(0);
                                    DocumentSnapshot empresaSnap = (DocumentSnapshot) results.get(1);
                                    DocumentSnapshot proyectoSnap = (DocumentSnapshot) results.get(2);

                                    if (!alumnoSnap.exists() || !empresaSnap.exists() || !proyectoSnap.exists()) {
                                        Toast.makeText(getContext(), "Faltan datos para generar el PDF", Toast.LENGTH_SHORT).show();
                                        return;
                                    }

                                    try {
                                        // Crear archivo destino
                                        File outputFile = new File(requireContext().getExternalFilesDir(null), "SOLICITUD-LLENA.pdf");

                                        // Cargar plantilla
                                        InputStream is = requireContext().getAssets().open("SOLICITUD-DE-RESIDENCIA-PROFESIONAL.pdf");
                                        PdfReader reader = new PdfReader(is);
                                        PdfStamper stamper = new PdfStamper(reader, new FileOutputStream(outputFile));
                                        PdfContentByte canvas = stamper.getOverContent(1);
                                        BaseFont bf = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
                                        canvas.setFontAndSize(bf, 10);
                                        canvas.beginText();

                                        // Información de alumno
                                        String carrera = alumnoSnap.getString("carrera");
                                        String coordinador = "";
                                        switch (carrera) {
                                            case "Ingeniería en Sistemas Computacionales": coordinador = "Sandra"; break;
                                            case "Ingeniería en Gestión Empresarial": coordinador = "Alicia"; break;
                                            case "Ingeniería Informática": coordinador = "Sandra"; break;
                                            case "Ingeniería Civil": coordinador = "Carbajal"; break;
                                            case "Contador Público": coordinador = "Liz"; break;
                                        }

                                        canvas.showTextAligned(Element.ALIGN_LEFT, "Aldo Olivares Herrera", 81f, 652f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, carrera, 410f, 635.89f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, coordinador, 333.51f, 652f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, "Chilpancingo de los Bravo, Gro.", 100f, 667f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, new SimpleDateFormat("dd/MM/yyyy").format(new Date()), 334f, 667f, 0);

                                        // Proyecto
                                        canvas.showTextAligned(Element.ALIGN_LEFT, proyectoSnap.getString("nombre"), 232.91f, 615.57f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, proyectoSnap.getString("periodo"), 230.40f, 560.00f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, proyectoSnap.getString("residentes"), 540.76f, 558.52f, 0);

                                        // Opción elegida
                                        String opcion = proyectoSnap.getString("opcion");
                                        float xManual = 0f, yManual = 590.06f;
                                        if ("Banco de Proyectos".equals(opcion)) xManual = 303.59f;
                                        else if ("Propuesta Propia".equals(opcion)) xManual = 436.57f;
                                        else if ("Trabajador".equals(opcion)) xManual = 544.11f;
                                        canvas.showTextAligned(Element.ALIGN_LEFT, "X", xManual, yManual, 0);

                                        // Empresa
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("nombre_empresa"), 121.44f, 516.13f, 0);
                                        String sector = empresaSnap.getString("sector");
                                        float xSector = 0f, ySector = 0f;
                                        switch (sector) {
                                            case "Industrial": xSector = 201f; ySector = 499.89f; break;
                                            case "Servicios": xSector = 276f; ySector = 499.89f; break;
                                            case "Otro": xSector = 336f; ySector = 499.89f; break;
                                            case "Publico": xSector = 237f; ySector = 489f; break;
                                            case "Privado": xSector = 305f; ySector = 489f; break;
                                        }
                                        canvas.showTextAligned(Element.ALIGN_LEFT, "X", xSector, ySector, 0);

                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("rfc"), 451.67f, 496.03f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("domicilio"), 121.88f, 468.39f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("colonia"), 122.42f, 444.06f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("cp"), 375.59f, 444.06f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("fax"), 454.36f, 444.06f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("ciudad"), 123.00f, 418.01f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("telefono"), 410.51f, 418.57f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("mision"), 123.49f, 382.09f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("titular"), 152.46f, 343.44f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("puesto_titular"), 399.30f, 342.28f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("asesor"), 152.46f, 315.18f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("puesto_asesor_externo"), 396.88f, 314.02f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("firma"), 204.98f, 282.00f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, empresaSnap.getString("puesto_nombre_firma"), 398.81f, 280.15f, 0);

                                        // Alumno
                                        canvas.showTextAligned(Element.ALIGN_LEFT, alumnoSnap.getString("nombre"), 111.70f, 234.84f, 0);
                                        String sexo = alumnoSnap.getString("sexo");
                                        float xSexo = "Masculino".equals(sexo) ? 533f : 501f;
                                        float ySexo = 239f;
                                        canvas.showTextAligned(Element.ALIGN_LEFT, "X", xSexo, ySexo, 0);

                                        canvas.showTextAligned(Element.ALIGN_LEFT, alumnoSnap.getString("carrera"), 110.96f, 206.15f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, alumnoSnap.getString("numeroControl"), 425.00f, 207.34f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, alumnoSnap.getString("domicilio"), 111.70f, 179.41f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, alumnoSnap.getString("email"), 110.35f, 145.98f, 0);

                                        // Seguro
                                        String seguro = alumnoSnap.getString("seguro");
                                        float xSeguro = 0f;
                                        switch (seguro) {
                                            case "IMSS": xSeguro = 416f; break;
                                            case "ISSSTE": xSeguro = 482f; break;
                                            case "Otro": xSeguro = 543f; break;
                                        }
                                        canvas.showTextAligned(Element.ALIGN_LEFT, "X", xSeguro, 161f, 0);

                                        canvas.showTextAligned(Element.ALIGN_LEFT, alumnoSnap.getString("seguroSocial"), 404.34f, 146.33f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, alumnoSnap.getString("ciudad"), 110.96f, 121.13f, 0);
                                        canvas.showTextAligned(Element.ALIGN_LEFT, alumnoSnap.getString("telefono"), 388.14f, 120.52f, 0);

                                        canvas.endText();
                                        stamper.close();
                                        reader.close();

                                        Uri uri = FileProvider.getUriForFile(
                                                requireContext(),
                                                requireContext().getPackageName() + ".provider",
                                                outputFile);

                                        Intent intent = new Intent(Intent.ACTION_VIEW);
                                        intent.setDataAndType(uri, "application/pdf");
                                        intent.setFlags(Intent.FLAG_ACTIVITY_NO_HISTORY | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                        startActivity(Intent.createChooser(intent, "Abrir PDF con"));
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                        Toast.makeText(getContext(), "Error generando PDF", Toast.LENGTH_SHORT).show();
                                    }

                                });
                    } else {
                        Toast.makeText(getContext(), "Usuario no encontrado", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al acceder a Firestore", Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        agregarValidadores();
        validarCamposManualmente();
        validarBotones();
    }

    private void validarTodoDesdeCero() {
        for (EditText campo : validaciones.keySet()) {
            Editable editable = campo.getText();
            if (editable != null) {
                campo.setText(editable.toString());
            }
        }

        // Forzar reevaluación de los spinners
        spinnerOpcionElegida.setSelection(spinnerOpcionElegida.getSelectedItemPosition());
        spinnerNumResidentes.setSelection(spinnerNumResidentes.getSelectedItemPosition());

        validarBotones(); // Recalcular estado de botones
    }

    @Override
    public void onResume() {
        super.onResume();
        mostrarDatosGuardados();
        validarTodoDesdeCero();

    }
}