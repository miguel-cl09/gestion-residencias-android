package com.example.proyectoresidencia;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class SeguimientoDocenteFragment extends Fragment {

    private String uidAlumno;
    private RecyclerView recyclerView;
    private DocumentReference usuarioRef;
    private SeguimientoDocenteAdapter adapter;
    private List<SeguimientoItem> listaActividades = new ArrayList<>();
    private FirebaseFirestore db;
    private TextView tvNombreAsesorInterno, tvEstadoFaseAntes;
    private Button btnAsignarAsesorInterno;
    private String nombreAsesorActual = null;
    private boolean cartaTerminoAprobada = false;

    private TextView tvInfoCalifDoc;
    private EditText etCalificacionFinal;
    private Button btnGuardarCalificacion;
    private boolean modoEdicionCalif = true;
    public SeguimientoDocenteFragment() {
        // Required empty public constructor
    }


    public static SeguimientoDocenteFragment newInstance(String param1, String param2) {
        SeguimientoDocenteFragment fragment = new SeguimientoDocenteFragment();
        Bundle args = new Bundle();

        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            uidAlumno = getArguments().getString("uidAlumno");
        }

        Log.d("SEGUI_DOCENTE", "uidAlumno recibido: " + uidAlumno);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_seguimiento_docente, container, false);

        db = FirebaseFirestore.getInstance();

        // 1) Tomar el uidAlumno que mandas desde el adapter
        if (getArguments() != null) {
            uidAlumno = getArguments().getString("uidAlumno");
        }

        if (uidAlumno == null) {
            Toast.makeText(getContext(), "Sin alumno seleccionado", Toast.LENGTH_SHORT).show();
            return view;
        }

        // 2) Referencia al doc del alumno
        usuarioRef = db.collection("usuario").document(uidAlumno);

        // 3) Referencias a las vistas de asesor
        tvNombreAsesorInterno = view.findViewById(R.id.tvNombreAsesorInterno);
        btnAsignarAsesorInterno = view.findViewById(R.id.btnAsignarAsesorInterno);
        tvEstadoFaseAntes = view.findViewById(R.id.tvEstadoFaseAntes);

        // 4) Cargar asesor y habilitar/bloquear botón según trámites
        cargarAsesorYTramites();

        // 5) Click del botón para asignar asesor
        btnAsignarAsesorInterno.setOnClickListener(v -> {
            mostrarDialogoAsignarAsesor();
        });

        // ... el resto de tu código que ya tenías (cerrar página, recycler, etc.)

        return view;
    }

    private void cargarAsesorYTramites() {
        // 1) Leer el campo asesorInterno del documento del alumno
        usuarioRef.get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String asesor = doc.getString("asesorInterno");
                        if (asesor == null || asesor.trim().isEmpty()) {
                            tvNombreAsesorInterno.setText("Aún no asignado");
                            btnAsignarAsesorInterno.setText("Asignar asesor");
                            nombreAsesorActual = null;
                        } else {
                            tvNombreAsesorInterno.setText("Asesor interno: " + asesor);
                            btnAsignarAsesorInterno.setText("Actualizar asesor");
                            nombreAsesorActual = asesor;
                        }
                    } else {
                        tvNombreAsesorInterno.setText("Aún no asignado");
                        btnAsignarAsesorInterno.setText("Asignar asesor");
                        nombreAsesorActual = null;
                    }
                });

        // 2) Revisar los 3 trámites de "Antes de iniciar"
        usuarioRef.collection("tramites")
                .get()
                .addOnSuccessListener(query -> {

                    // Guardamos estado por ID de documento
                    Map<String, String> estados = new HashMap<>();

                    for (DocumentSnapshot d : query) {
                        String idDoc = d.getId();              // ej: "solicitud_residencia"
                        String estado = d.getString("estado"); // APROBADO, RECHAZADO, EN_REVISION, null
                        estados.put(idDoc, estado);
                    }

                    boolean todosAprobados =
                            esAprobado(estados, "solicitud_residencia") &&
                                    esAprobado(estados, "carta_presentacion") &&
                                    esAprobado(estados, "carta_aceptacion");

                    if (todosAprobados) {
                        // Ya puede asignar asesor
                        btnAsignarAsesorInterno.setEnabled(true);
                        btnAsignarAsesorInterno.setAlpha(1f);
                    } else {
                        // Aún no cumple con los 3 trámites
                        btnAsignarAsesorInterno.setEnabled(false);
                        btnAsignarAsesorInterno.setAlpha(0.5f);

                        // Opcional: texto aclarando por qué no puede aún
                        // tvNombreAsesorInterno.setText(
                        //        "Primero aprueba todos los trámites de 'Antes de iniciar'.");
                    }
                    if (tvEstadoFaseAntes != null) {
                        if (todosAprobados) {
                            tvEstadoFaseAntes.setText("Fase \"Previo\": Aprobada");
                            tvEstadoFaseAntes.setTextColor(0xFF357844); // verde
                        } else {
                            tvEstadoFaseAntes.setText("Fase \"Previo\": Pendiente");
                            tvEstadoFaseAntes.setTextColor(0xFFB00020); // rojo
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(),
                            "Error al revisar trámites: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                    btnAsignarAsesorInterno.setEnabled(false);
                    btnAsignarAsesorInterno.setAlpha(0.5f);
                });
    }

    private boolean esAprobado(Map<String, String> estados, String idDoc) {
        String estado = estados.get(idDoc);
        return estado != null && estado.equalsIgnoreCase("APROBADO");
    }

    private void mostrarDialogoAsignarAsesor() {
        if (getContext() == null) return;

        final EditText input = new EditText(getContext());
        input.setHint("Nombre del asesor interno");

        // Si ya hay asesor, prellenar para poder actualizar
        if (nombreAsesorActual != null && !nombreAsesorActual.trim().isEmpty()) {
            input.setText(nombreAsesorActual);
            input.setSelection(nombreAsesorActual.length());
        }

        new androidx.appcompat.app.AlertDialog.Builder(getContext())
                .setTitle("Asignar asesor interno")
                .setView(input)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    String nombre = input.getText().toString().trim();
                    if (nombre.isEmpty()) {
                        Toast.makeText(getContext(),
                                "Escribe un nombre válido", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    usuarioRef.update("asesorInterno", nombre)
                            .addOnSuccessListener(unused -> {
                                nombreAsesorActual = nombre;
                                tvNombreAsesorInterno.setText("Asesor interno: " + nombre);
                                btnAsignarAsesorInterno.setText("Actualizar asesor");
                                Toast.makeText(getContext(),
                                        "Asesor interno asignado.",
                                        Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(getContext(),
                                        "Error al guardar asesor: " + e.getMessage(),
                                        Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss())
                .show();
    }



    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (uidAlumno == null) {
            Toast.makeText(requireContext(), "uidAlumno es null", Toast.LENGTH_SHORT).show();
            return;
        }

        if (usuarioRef != null) {
            // Escuchar cambios en la carta de término
            usuarioRef.collection("tramites")
                    .document("carta_termino")
                    .addSnapshotListener((doc, e) -> {
                        if (e != null || doc == null || !isAdded()) return;

                        if (!doc.exists()) {
                            cartaTerminoAprobada = false;
                        } else {
                            String estado = doc.getString("estado");
                            cartaTerminoAprobada = "APROBADO".equalsIgnoreCase(estado);
                        }

                        // Cada vez que cambie, volvemos a verificar si se puede calificar
                        verificarPermisoCalificacion();
                    });
        }


        //Cerrar con icon x
        ImageView btnCerrar = view.findViewById(R.id.CerrarPagina);
        btnCerrar.setOnClickListener(v -> {
            NavHostFragment.findNavController(SeguimientoDocenteFragment.this)
                    .popBackStack();   // regresa al fragment anterior (lista de alumnos)
        });

        //TARJETA 1: Datos del alumno
        ImageView btnOcultarAlumno = view.findViewById(R.id.btnOcultar);
        LinearLayout layoutDetallesAlumno = view.findViewById(R.id.layoutDetalles);

        btnOcultarAlumno.setOnClickListener(v -> {

            Log.d("SEGUI_DOCENTE", "Click en flecha ALUMNO");
            if (layoutDetallesAlumno.getVisibility() == View.VISIBLE) {
                layoutDetallesAlumno.setVisibility(View.GONE);
                btnOcultarAlumno.setImageResource(R.drawable.baseline_expand_more_24);
            } else {
                layoutDetallesAlumno.setVisibility(View.VISIBLE);
                btnOcultarAlumno.setImageResource(R.drawable.ocultar);
            }
        });

        //TARJETA 2: Contacto de emergencia
        ImageView btnOcultarContacto = view.findViewById(R.id.btnOcultarContacto);
        LinearLayout layoutDetallesContacto = view.findViewById(R.id.layoutDetallesContactoEmergencia);

        btnOcultarContacto.setOnClickListener(v -> {
            if (layoutDetallesContacto.getVisibility() == View.VISIBLE) {
                layoutDetallesContacto.setVisibility(View.GONE);
                btnOcultarContacto.setImageResource(R.drawable.baseline_expand_more_24);
            } else {
                layoutDetallesContacto.setVisibility(View.VISIBLE);
                btnOcultarContacto.setImageResource(R.drawable.ocultar);
            }
        });

        // TARJETA 3: Proyecto
        ImageView btnOcultarProyecto = view.findViewById(R.id.btnOcultarProyecto);
        LinearLayout layoutDetallesProyecto = view.findViewById(R.id.layoutDetallesProyecto);

        btnOcultarProyecto.setOnClickListener(v -> {
            if (layoutDetallesProyecto.getVisibility() == View.VISIBLE) {
                layoutDetallesProyecto.setVisibility(View.GONE);
                btnOcultarProyecto.setImageResource(R.drawable.baseline_expand_more_24);
            } else {
                layoutDetallesProyecto.setVisibility(View.VISIBLE);
                btnOcultarProyecto.setImageResource(R.drawable.ocultar);
            }
        });

        ImageView btnOcultarEmpresa = view.findViewById(R.id.btnOcultarEmpresa);
        LinearLayout layoutDetallesEmpresa = view.findViewById(R.id.layoutDetallesEmpresa);

        btnOcultarEmpresa.setOnClickListener(v -> {
            if (layoutDetallesEmpresa.getVisibility() == View.VISIBLE) {
                layoutDetallesEmpresa.setVisibility(View.GONE);
                btnOcultarEmpresa.setImageResource(R.drawable.baseline_expand_more_24);
            } else {
                layoutDetallesEmpresa.setVisibility(View.VISIBLE);
                btnOcultarEmpresa.setImageResource(R.drawable.ocultar);
            }
        });

        // RECYCLER PARA ACTIVIDADES DEL ALUMNO
        recyclerView = view.findViewById(R.id.recyclerSeguimiendoDocenteActividades);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));

        // TARJETA CALIFICACIÓN FINAL
        tvInfoCalifDoc       = view.findViewById(R.id.tvInfoCalifDoc);
        etCalificacionFinal  = view.findViewById(R.id.etCalificacionFinal);
        btnGuardarCalificacion = view.findViewById(R.id.btnGuardarCalificacion);

        db = FirebaseFirestore.getInstance();
        adapter = new SeguimientoDocenteAdapter(listaActividades, requireContext(), uidAlumno);
        recyclerView.setAdapter(adapter);

        btnGuardarCalificacion.setOnClickListener(v -> {
            if (usuarioRef == null) {
                Toast.makeText(requireContext(), "Alumno no encontrado", Toast.LENGTH_SHORT).show();
                return;
            }

            // Si NO estamos en modo edición, este clic sólo sirve para habilitar el campo
            if (!modoEdicionCalif) {
                // Pasar a modo edición
                modoEdicionCalif = true;
                etCalificacionFinal.setEnabled(true);
                etCalificacionFinal.requestFocus();
                btnGuardarCalificacion.setText("Guardar cambios");
                btnGuardarCalificacion.setAlpha(1f);
                return; // AÚN NO guarda en Firestore
            }

            // Aquí sí estamos en modo edición → validar y guardar
            String califTexto = etCalificacionFinal.getText().toString().trim();
            if (califTexto.isEmpty()) {
                Toast.makeText(requireContext(), "Escribe una calificación", Toast.LENGTH_SHORT).show();
                return;
            }

            double califValor;
            try {
                califValor = Double.parseDouble(califTexto);
            } catch (NumberFormatException e) {
                Toast.makeText(requireContext(), "Calificación inválida", Toast.LENGTH_SHORT).show();
                return;
            }

            usuarioRef.update(
                            "calificacionFinal", califValor,
                            "estatusFinal", "LIBERADA"
                    )
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(requireContext(),
                                "Calificación final guardada",
                                Toast.LENGTH_SHORT).show();

                        // Pasamos a modo "solo lectura"
                        etCalificacionFinal.setEnabled(false);
                        btnGuardarCalificacion.setText("Actualizar calificación");
                        btnGuardarCalificacion.setAlpha(1f);
                        modoEdicionCalif = false;
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(requireContext(),
                                "Error al guardar calificación: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });
        });




        //Cargar / escuchar cambios de seguimiento del alumno
        cargarSeguimientoAlumno();


        //TextView de la tarjeta Datos del alumno
        TextView tvNombre    = view.findViewById(R.id.etNombreAlumno);
        TextView tvNoControl = view.findViewById(R.id.etNoControlAlumno);
        TextView tvCarrera   = view.findViewById(R.id.etCarreraAlumno);
        TextView tvDireccion = view.findViewById(R.id.etdireccionAlumno);
        TextView tvCorreo    = view.findViewById(R.id.etCorreoAlumno);
        TextView tvTelefono  = view.findViewById(R.id.etTelefonoAlumno);
        ImageView imgFoto    = view.findViewById(R.id.imageView);

        //TextView de Contacto de emergencia
        TextView tvNombreContacto   = view.findViewById(R.id.etNombreContactoEmergencia);
        TextView tvTelefonoContacto = view.findViewById(R.id.etTelefonoContactoEmergencia);

        //TextView de Datos del proyecto
        TextView tvNombreProyecto   = view.findViewById(R.id.etNombreProyecto);
        TextView tvOpcionProyecto   = view.findViewById(R.id.etOpcionElegidaProyecto);
        TextView tvPeriodoProyecto  = view.findViewById(R.id.etPeriodoProyecto);

        //TextView de la tarjeta EMPRESA
        TextView tvNombreEmpresa   = view.findViewById(R.id.etNombreEmpresa_Institusion);
        TextView tvDireccionEmp    = view.findViewById(R.id.etDireccionEmpresaDocente);
        TextView tvTelefonoEmp     = view.findViewById(R.id.etTelefonoEmpresa);
        TextView tvTitularEmp      = view.findViewById(R.id.etNombreTitularEmpresa);
        TextView tvAsesorExterno   = view.findViewById(R.id.etNombreAsesorExternoEmpresa);

        // Cargar datos desde Firestore
        if (uidAlumno != null) {
            FirebaseFirestore db = FirebaseFirestore.getInstance();

            // 1) Datos generales desde el doc principal "usuario"
            db.collection("usuario")
                    .document(uidAlumno)
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists()) {
                            String nombre    = doc.getString("nombre");
                            String noControl = doc.getString("noControl");
                            String carrera   = doc.getString("carrera");
                            String fotoUrl   = doc.getString("foto");

                            tvNombre.setText(nombre != null ? nombre : "");
                            tvNoControl.setText(noControl != null ? noControl : "");
                            tvCarrera.setText(carrera != null ? carrera : "");

                            if (fotoUrl != null && !fotoUrl.isEmpty()) {
                                Glide.with(requireContext())
                                        .load(fotoUrl)
                                        .placeholder(R.mipmap.ic_launcher_round)
                                        .into(imgFoto);
                            }
                        }

                        // 2) Datos extra de la subcolección "alumno/datos" (domicilio, ciudad, etc.)
                        doc.getReference()
                                .collection("alumno")
                                .document("datos")
                                .get()
                                .addOnSuccessListener(sub -> {
                                    if (sub.exists()) {
                                        String domicilio = sub.getString("domicilio");
                                        String ciudad    = sub.getString("ciudad");

                                        String correoSub   = sub.getString("email");
                                        String telefonoSub = sub.getString("telefono");

                                        // Puedes combinar domicilio + ciudad en un solo campo
                                        if (domicilio != null && ciudad != null) {
                                            tvDireccion.setText(domicilio + ", " + ciudad);
                                        } else if (domicilio != null) {
                                            tvDireccion.setText(domicilio);
                                        }
                                        if (correoSub != null) {
                                            tvCorreo.setText(correoSub);
                                        }

                                        if (telefonoSub != null) {
                                            tvTelefono.setText(telefonoSub);
                                        }
                                    }
                                });
                        // 3) Datos de contacto de emergencia desde "perfil/datos_contacto"
                        db.collection("usuario")
                                .document(uidAlumno)
                                .collection("perfil")
                                .document("datos_contacto")
                                .get()
                                .addOnSuccessListener(contactoDoc -> {
                                    if (contactoDoc.exists()) {
                                        // nombres de los campos en Firestore
                                        String nombreEmergencia   = contactoDoc.getString("nombreEmergencia");
                                        String telefonoEmergencia = contactoDoc.getString("telefonoEmergencia");

                                        if (nombreEmergencia != null) {
                                            tvNombreContacto.setText(nombreEmergencia);
                                        }

                                        if (telefonoEmergencia != null) {
                                            tvTelefonoContacto.setText(telefonoEmergencia);
                                        }
                                    }
                                });
                        // 3) Datos del PROYECTO desde "proyecto/datos"
                        db.collection("usuario")
                                .document(uidAlumno)
                                .collection("proyecto")
                                .document("datos")
                                .get()
                                .addOnSuccessListener(proyectoDoc -> {
                                    if (proyectoDoc.exists()) {

                                        String nombreProyecto  = proyectoDoc.getString("nombre");
                                        String opcionProyecto  = proyectoDoc.getString("opcion");
                                        String periodoProyecto = proyectoDoc.getString("periodo");

                                        if (nombreProyecto != null) {
                                            tvNombreProyecto.setText(nombreProyecto);
                                        }
                                        if (opcionProyecto != null) {
                                            tvOpcionProyecto.setText(opcionProyecto);
                                        }
                                        if (periodoProyecto != null) {
                                            tvPeriodoProyecto.setText(periodoProyecto);
                                        }
                                    }
                                });
                        // 4) Datos de la EMPRESA desde "empresa/datos"
                        db.collection("usuario")
                                .document(uidAlumno)
                                .collection("empresa")
                                .document("datos")
                                .get()
                                .addOnSuccessListener(empresaDoc -> {
                                    if (empresaDoc.exists()) {
                                        String nombreEmpresa = empresaDoc.getString("nombre_empresa");
                                        String domicilioEmp  = empresaDoc.getString("domicilio");
                                        String ciudadEmp     = empresaDoc.getString("ciudad");
                                        String telefonoEmp   = empresaDoc.getString("telefono");
                                        String titularEmp    = empresaDoc.getString("titular");
                                        String asesorExtEmp  = empresaDoc.getString("asesor");

                                        // Nombre de la empresa
                                        if (nombreEmpresa != null) {
                                            tvNombreEmpresa.setText(nombreEmpresa);
                                        }

                                        // Dirección (domicilio + ciudad, para que no quede tan larga)
                                        if (domicilioEmp != null && ciudadEmp != null) {
                                            tvDireccionEmp.setText(domicilioEmp + ", " + ciudadEmp);
                                        } else if (domicilioEmp != null) {
                                            tvDireccionEmp.setText(domicilioEmp);
                                        }

                                        // Teléfono
                                        if (telefonoEmp != null) {
                                            tvTelefonoEmp.setText(telefonoEmp);
                                        }

                                        // Titular de la empresa
                                        if (titularEmp != null) {
                                            tvTitularEmp.setText(titularEmp);
                                        }

                                        // Asesor externo
                                        if (asesorExtEmp != null) {
                                            tvAsesorExterno.setText(asesorExtEmp);
                                        }
                                    }
                                });
                    });
        }
    }

    private void verificarPermisoCalificacion() {
        // Necesitamos que actividad1, actividad2, actividad3 estén ACEPTADAS
        boolean act1Ok = false;
        boolean act2Ok = false;
        boolean act3Ok = false;

        for (SeguimientoItem item : listaActividades) {
            int num = item.getNumero();
            String est = item.getEstado() != null ? item.getEstado() : "EN_REVISION";

            boolean aceptada = "ACEPTADO".equalsIgnoreCase(est);

            if (num == 1 && aceptada) act1Ok = true;
            if (num == 2 && aceptada) act2Ok = true;
            if (num == 3 && aceptada) act3Ok = true;
        }

        // 👉 condición final: 3 entregas aceptadas + carta de término aprobada
        if (act1Ok && act2Ok && act3Ok && cartaTerminoAprobada) {
            tvInfoCalifDoc.setText("Ya puedes registrar la calificación final.");
            habilitarCapturaCalificacion();
        } else {
            tvInfoCalifDoc.setText(
                    "Para calificar, primero acepta las 3 entregas y la carta de término."
            );
            bloquearCapturaCalificacion();
        }
    }

    private void habilitarCapturaCalificacion() {
        if (etCalificacionFinal == null || btnGuardarCalificacion == null) return;

        etCalificacionFinal.setEnabled(true);
        etCalificacionFinal.setAlpha(1f);

        btnGuardarCalificacion.setEnabled(true);
        btnGuardarCalificacion.setAlpha(1f);
    }

    private void bloquearCapturaCalificacion() {
        if (etCalificacionFinal == null || btnGuardarCalificacion == null) return;

        etCalificacionFinal.setEnabled(false);
        etCalificacionFinal.setAlpha(0.6f);

        btnGuardarCalificacion.setEnabled(false);
        btnGuardarCalificacion.setAlpha(0.5f);
    }


    private void cargarSeguimientoAlumno() {
        if (uidAlumno == null) {
            Toast.makeText(requireContext(), "uidAlumno es null", Toast.LENGTH_SHORT).show();
            return;
        }

        db.collection("usuario")
                .document(uidAlumno)
                .collection("seguimiento")
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        Toast.makeText(requireContext(), "Error al cargar seguimiento", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (snap == null) return;

                    listaActividades.clear();

                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        SeguimientoItem item = new SeguimientoItem();

                        item.setId(doc.getId());
                        Long numero = doc.getLong("numero");
                        item.setNumero(numero != null ? numero.intValue() : 0);

                        item.setTitulo(doc.getString("titulo"));
                        item.setUrlPdf(doc.getString("urlPdf"));
                        item.setEstado(doc.getString("estado"));
                        item.setComentariosDocente(doc.getString("comentariosDocente"));

                        // Nombre de archivo para mostrar (puedes ajustar a tu gusto)
                        item.setNombreArchivo("documento" + item.getNumero() + ".pdf");

                        listaActividades.add(item);
                    }

                    adapter.notifyDataSetChanged();
                    verificarPermisoCalificacion();
                });
    }

}