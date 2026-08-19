package com.example.proyectoresidencia;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

public class TramitesAntesFragment extends Fragment {

    //Vista de SOLICITUD (por ahora solo este trámite)
    private LinearLayout btnSubirSolicitud, btnVerSolicitud;
    private TextView tvEstadoSolicitud;

    private LinearLayout btnSubirCartaPres, btnVerCartaPres;
    private TextView tvEstadoCartaPres;

    private LinearLayout btnSubirCartaAcep, btnVerCartaAcep;
    private TextView tvEstadoCartaAcep;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private DocumentReference usuarioRef;
    private String usuarioActual;

    //Cosas genéricas para CUALQUIER trámite
    private ActivityResultLauncher<String> pdfPickerLauncher;
    private String tramiteIdActual;          // ej. "solicitud_residencia"
    private String tipoTramiteActual;        // ej. "SOLICITUD"
    private TextView tvEstadoActual;         // TextView del trámite activo
    private LinearLayout btnSubirActual;     // Botón subir del trámite activo
    private TextView tvAsesorInternoNombre;
    private TextView tvAsesorInternoNota;

    // Estados de aprobación
    // Estados de aprobación
    private boolean solicitudAprobada   = false;
    private boolean cartaPresAprobada  = false;
    private boolean cartaAceptAprobada = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_tramites_antes, container, false);
        tvAsesorInternoNombre = view.findViewById(R.id.tvAsesorInternoNombre);
        tvAsesorInternoNota   = view.findViewById(R.id.tvAsesorInternoNota);

        // 1) Referencias de la UI (SOLICITUD)
        btnSubirSolicitud = view.findViewById(R.id.btnSubirSolicitud);
        btnVerSolicitud   = view.findViewById(R.id.btnVerSolicitud);
        tvEstadoSolicitud = view.findViewById(R.id.tvEstadoSolicitud);

        //Id de campos card carta presentación
        btnSubirCartaPres = view.findViewById(R.id.btnSubirCartaPres);
        btnVerCartaPres   = view.findViewById(R.id.btnVerCartaPres);
        tvEstadoCartaPres = view.findViewById(R.id.tvEstadoCartaPres);

        btnSubirCartaAcep = view.findViewById(R.id.btnSubirCartaAcep);
        btnVerCartaAcep   = view.findViewById(R.id.btnVerCartaAcep);
        tvEstadoCartaAcep = view.findViewById(R.id.tvEstadoCartaAcep);

        btnSubirCartaAcep = view.findViewById(R.id.btnSubirCartaAcep);
        btnVerCartaAcep   = view.findViewById(R.id.btnVerCartaAcep);
        tvEstadoCartaAcep = view.findViewById(R.id.tvEstadoCartaAcep);

        actualizarBloqueoSecuencia();

        // 2) Firebase
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        PrefManager pref = new PrefManager(requireContext());
        usuarioActual = pref.obtenerSesionActiva();

        // 3) Launcher genérico para elegir PDF
        pdfPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null && usuarioRef != null && tramiteIdActual != null) {
                        subirTramiteAFirebase(
                                tramiteIdActual,
                                tipoTramiteActual,
                                uri,
                                tvEstadoActual,
                                btnSubirActual
                        );
                    }
                }
        );

        // 4) Buscar documento del usuario y configurar los trámites
        db.collection("usuario")
                .whereEqualTo("usuario", usuarioActual)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        usuarioRef = query.getDocuments().get(0).getReference();

                        configurarTramite(
                                "solicitud_residencia",       // idDocumento en /tramites
                                "SOLICITUD",                  // tipo
                                btnSubirSolicitud,
                                btnVerSolicitud,
                                tvEstadoSolicitud
                        );

                        configurarTramite(
                                "carta_presentacion",       // idDocumento en /tramites
                                "CARTA_PRESENTACION",                  // tipo
                                btnSubirCartaPres,
                                btnVerCartaPres,
                                tvEstadoCartaPres
                        );

                        configurarTramite(
                                "carta_aceptacion",
                                "CARTA_ACEPTACION",
                                btnSubirCartaAcep,
                                btnVerCartaAcep,
                                tvEstadoCartaAcep
                        );

                        cargarAsesorInterno();

                    } else {
                        Toast.makeText(getContext(),
                                "Usuario no encontrado en Firestore",
                                Toast.LENGTH_SHORT).show();
                    }
                });

        return view;
    }

    private void cargarAsesorInterno() {
        if (usuarioRef == null) return;

        usuarioRef.get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) return;

                    // Nombre que guarda desde el lado del docente
                    String nombreAsesor = snapshot.getString("asesorInterno");

                    if (nombreAsesor == null || nombreAsesor.trim().isEmpty()) {
                        // Sin asesor todavía
                        tvAsesorInternoNombre.setText("Asesor interno: Pendiente");
                        tvAsesorInternoNombre.setTextColor(0xFF555555); // gris
                        tvAsesorInternoNota.setVisibility(View.VISIBLE); // se ve el texto rojo
                    } else {
                        // Ya hay asesor asignado
                        tvAsesorInternoNombre.setText("Asesor interno: " + nombreAsesor);
                        tvAsesorInternoNombre.setTextColor(0xFF000000); // negro
                        tvAsesorInternoNota.setVisibility(View.GONE);   // ocultamos el texto rojo
                    }
                });
    }


    private void configurarTramite(String idDocumento,
                                   String tipoTramite,
                                   LinearLayout btnSubir,
                                   LinearLayout btnVer,
                                   TextView tvEstado) {

        // 1) Cargar estado inicial
        cargarTramite(idDocumento, tvEstado, btnSubir);

        // 2) SUBIR PDF
        btnSubir.setOnClickListener(v -> {
            // Usamos el tag para saber si está aprobado
            Boolean aprobado = (Boolean) btnSubir.getTag();
            if (aprobado != null && aprobado) {
                Toast.makeText(getContext(),
                        "Este trámite ya fue aprobado. No puedes subir otro.",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Guardamos qué trámite está activo al abrir el picker
            tramiteIdActual   = idDocumento;
            tipoTramiteActual = tipoTramite;
            tvEstadoActual    = tvEstado;
            btnSubirActual    = btnSubir;

            pdfPickerLauncher.launch("application/pdf");
        });

        // 3) VER PDF
        btnVer.setOnClickListener(v -> {
            if (usuarioRef == null) return;

            usuarioRef.collection("tramites")
                    .document(idDocumento)
                    .get()
                    .addOnSuccessListener(doc -> {
                        String urlPdf = doc.getString("urlPdf");
                        if (urlPdf == null || urlPdf.isEmpty()) {
                            Toast.makeText(getContext(),
                                    "Aún no hay archivo para visualizar.",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            Intent intent = new Intent(Intent.ACTION_VIEW);
                            intent.setDataAndType(Uri.parse(urlPdf), "application/pdf");
                            intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
                            startActivity(intent);
                        }
                    });
        });
    }

    /**
     * Lee /usuario/{uid}/tramites/{idDocumento} y:
     * - pone el texto de estado
     * - bloquea / habilita el botón de subir
     */
    private void cargarTramite(String idDocumento,
                                     TextView tvEstado,
                                     View btnSubir) {

        usuarioRef.collection("tramites")
                .document(idDocumento)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String estadoRaw = doc.getString("estado"); // EN_REVISION, APROBADO, RECHAZADO, etc.

                        // 1) Texto bonito
                        String textoBonito = formatearEstadoParaAlumno(estadoRaw);
                        tvEstado.setText("Estado: " + textoBonito);

                        if ("RECHAZADO".equalsIgnoreCase(estadoRaw)) {
                            tvEstado.setText("Estado: Rechazado.");
                            tvEstado.setTextColor(0xFFB00020);  // rojo

                            // Diálogo informativo
                            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                    .setTitle("Trámite rechazado")
                                    .setMessage("Tu archivo fue rechazado. Sube una nueva versión para que pueda ser evaluada de nuevo.")
                                    .setPositiveButton("Entendido", null)
                                    .show();
                        } else if ("APROBADO".equalsIgnoreCase(estadoRaw)) {
                            tvEstado.setTextColor(0xFF357844); // verde
                        } else if ("EN_REVISION".equalsIgnoreCase(estadoRaw)) {
                            tvEstado.setTextColor(0xFF555555); // gris
                        }

                        // 2) Bloqueo individual del botón (APROBADO no deja subir)
                        boolean aprobado = "APROBADO".equalsIgnoreCase(estadoRaw);
                        btnSubir.setAlpha(aprobado ? 0.5f : 1f);
                        btnSubir.setTag(aprobado);

                        // 3) 👉 Guardamos flags globales para la secuencia
                        if ("solicitud_residencia".equals(idDocumento)) {
                            solicitudAprobada = aprobado;
                        } else if ("carta_presentacion".equals(idDocumento)) {
                            cartaPresAprobada = aprobado;
                            // si quieres que carta_presentación solo cuente como "lista" si tiene archivo
                        } else if ("carta_aceptacion".equals(idDocumento)) {
                            cartaAceptAprobada = aprobado;
                        }

                        // 4) Actualizamos la secuencia completa
                        actualizarBloqueoSecuencia();

                    } else {
                        tvEstado.setText("Sin enviar");
                        btnSubir.setAlpha(1f);
                        btnSubir.setTag(false);

                        // Si no existe, por si acaso marcamos falso
                        if ("solicitud_residencia".equals(idDocumento)) {
                            solicitudAprobada = false;
                        } else if ("carta_presentacion".equals(idDocumento)) {
                            cartaPresAprobada = false;
                        } else if ("carta_aceptacion".equals(idDocumento)) {
                            cartaAceptAprobada = false;
                        }

                        actualizarBloqueoSecuencia();
                    }
                });
    }

    private void actualizarBloqueoSecuencia() {
        // 1) Solicitud: siempre se puede subir mientras NO esté aprobada
        if (solicitudAprobada) {
            btnSubirSolicitud.setEnabled(false);
            btnSubirSolicitud.setAlpha(0.5f);
        } else {
            btnSubirSolicitud.setEnabled(true);
            btnSubirSolicitud.setAlpha(1f);
        }

        // 2) Carta de presentación:
        //    - Solo se habilita si la solicitud ya está APROBADA
        if (!solicitudAprobada) {
            // todavía no puede trabajar esta etapa
            btnSubirCartaPres.setEnabled(false);
            btnSubirCartaPres.setAlpha(0.3f);
        } else if (cartaPresAprobada) {
            // ya terminó esta etapa
            btnSubirCartaPres.setEnabled(false);
            btnSubirCartaPres.setAlpha(0.5f);
        } else {
            // solicitud aprobada y esta aún no → puede subir
            btnSubirCartaPres.setEnabled(true);
            btnSubirCartaPres.setAlpha(1f);
        }

        // 3) Carta de aceptación:
        //    - Solo se habilita si carta de presentación está APROBADA
        if (!cartaPresAprobada) {
            btnSubirCartaAcep.setEnabled(false);
            btnSubirCartaAcep.setAlpha(0.3f);
        } else if (cartaAceptAprobada) {
            btnSubirCartaAcep.setEnabled(false);
            btnSubirCartaAcep.setAlpha(0.5f);
        } else {
            btnSubirCartaAcep.setEnabled(true);
            btnSubirCartaAcep.setAlpha(1f);
        }
    }


    private String formatearEstadoParaAlumno(String estado) {
        if (estado == null) return "Sin enviar";

        switch (estado) {
            case "EN_REVISION":
                return "En revisión";
            case "APROBADO":
                return "Aprobado";
            case "RECHAZADO":
                return "Rechazado";
            default:
                return estado; // por si algún día llega otro valor
        }
    }


    /**
     * Sube cualquier trámite a Storage y guarda los datos en:
     * /usuario/{uid}/tramites/{idDocumento}
     */
    private void subirTramiteAFirebase(String idDocumento,
                                       String tipoTramite,
                                       Uri pdfUri,
                                       TextView tvEstado,
                                       LinearLayout btnSubir) {

        if (usuarioRef == null) return;

        String rutaStorage = "usuario/" + usuarioRef.getId()
                + "/tramites/" + idDocumento + ".pdf";

        StorageReference ref = storage.getReference().child(rutaStorage);

        ref.putFile(pdfUri)
                .addOnSuccessListener(taskSnapshot ->
                        ref.getDownloadUrl().addOnSuccessListener(uri -> {

                            String urlPdf = uri.toString();

                            Map<String, Object> data = new HashMap<>();
                            data.put("tipo", tipoTramite);
                            data.put("urlPdf", urlPdf);
                            data.put("estado", "EN_REVISION");
                            data.put("fechaSubida", FieldValue.serverTimestamp());

                            usuarioRef.collection("tramites")
                                    .document(idDocumento)
                                    .set(data, SetOptions.merge())
                                    .addOnSuccessListener(unused -> {
                                        Toast.makeText(getContext(),
                                                "Documento enviado.",
                                                Toast.LENGTH_SHORT).show();

                                        // Recarga SOLO ese trámite
                                        cargarTramite(idDocumento, tvEstado, btnSubir);
                                    });
                        }))
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(),
                                "Error al subir: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }
}
