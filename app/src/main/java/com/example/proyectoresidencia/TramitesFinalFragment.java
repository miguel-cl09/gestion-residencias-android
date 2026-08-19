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
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

public class TramitesFinalFragment extends Fragment {

    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private DocumentReference usuarioRef;
    private String usuarioActual;

    private LinearLayout btnSubirCartaTermino, btnVerCartaTermino;
    private TextView tvEstadoCartaTermino;

    private TextView tvCalificacionFinal, tvEstadoLiberacion;

    // 🔹 NUEVO: controla si el botón realmente debería dejar subir
    private boolean puedeSubirCartaTermino = false;

    private ActivityResultLauncher<String> pdfPickerLauncherCarta;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_tramites_final, container, false);

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        PrefManager pref = new PrefManager(requireContext());
        usuarioActual = pref.obtenerSesionActiva();

        if (usuarioActual == null) {
            Toast.makeText(getContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show();
            return view;
        }

        // Referencias UI
        btnSubirCartaTermino = view.findViewById(R.id.btnSubirCartaTermino);
        btnVerCartaTermino   = view.findViewById(R.id.btnVerCartaTermino);
        tvEstadoCartaTermino = view.findViewById(R.id.tvEstadoCartaTermino);

        tvCalificacionFinal  = view.findViewById(R.id.tvCalificacionFinal);
        tvEstadoLiberacion   = view.findViewById(R.id.tvEstadoLiberacion);

        // Launcher para carta término
        pdfPickerLauncherCarta = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        subirTramiteAFirebase(uri,
                                "carta_termino",
                                "CARTA_TERMINO",
                                tvEstadoCartaTermino,
                                btnSubirCartaTermino);
                    }
                });

        // Buscar doc del alumno
        db.collection("usuario")
                .whereEqualTo("usuario", usuarioActual)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        usuarioRef = query.getDocuments().get(0).getReference();

                        // Configurar carta término
                        configurarCardTramite(
                                "carta_termino",
                                tvEstadoCartaTermino,
                                btnSubirCartaTermino,
                                btnVerCartaTermino,
                                pdfPickerLauncherCarta
                        );

                        // Cargar calificación final
                        cargarCalificacionFinal();

                        // 🔹 NUEVO: revisar si ya puede subir la carta de término
                        verificarPermisoCartaTermino();
                    } else {
                        Toast.makeText(getContext(),
                                "Usuario no encontrado en Firestore",
                                Toast.LENGTH_SHORT).show();
                    }
                });

        return view;
    }

    // ---------- Estados de trámite (igual estilo que Durante) ----------

    private void configurarCardTramite(String idDocumento,
                                       TextView tvEstado,
                                       View btnSubir,
                                       View btnVer,
                                       ActivityResultLauncher<String> launcher) {
        if (usuarioRef == null) return;

        // Cargar estado inicial
        cargarTramite(idDocumento, tvEstado, btnSubir);

        // SUBIR
        btnSubir.setOnClickListener(v -> {

            // 🔸 Primero: si aún no puede por las actividades
            if (!puedeSubirCartaTermino) {
                new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setTitle("Aún no puedes subir la carta de término")
                        .setMessage("Este botón se habilitará cuando hayas entregado tus 3 actividades de seguimiento y estén aceptadas por tu asesor.")
                        .setPositiveButton("Entendido", null)
                        .show();
                return;
            }

            // 🔸 Segundo: si la propia carta ya está aprobada
            Boolean aprobado = (Boolean) btnSubir.getTag();
            if (aprobado != null && aprobado) {
                Toast.makeText(getContext(),
                        "Este documento ya fue aprobado. No puedes subir otro.",
                        Toast.LENGTH_SHORT).show();
            } else {
                launcher.launch("application/pdf");
            }
        });

        // VER
        btnVer.setOnClickListener(v -> {
            usuarioRef.collection("tramites")
                    .document(idDocumento)
                    .get()
                    .addOnSuccessListener(doc -> {
                        String url = doc.getString("urlPdf");
                        if (url == null || url.isEmpty()) {
                            Toast.makeText(getContext(),
                                    "Aún no hay archivo para visualizar.",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            Intent intent = new Intent(Intent.ACTION_VIEW);
                            intent.setDataAndType(Uri.parse(url), "application/pdf");
                            intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
                            startActivity(intent);
                        }
                    });
        });
    }

    private void cargarTramite(String idDocumento,
                               TextView tvEstado,
                               View btnSubir) {

        usuarioRef.collection("tramites")
                .document(idDocumento)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String estadoRaw = doc.getString("estado");

                        String textoBonito = formatearEstadoParaAlumno(estadoRaw);
                        tvEstado.setText("Estado: " + textoBonito);

                        if ("RECHAZADO".equalsIgnoreCase(estadoRaw)) {
                            tvEstado.setTextColor(0xFFB00020); // rojo

                            // mismo diálogo que en Antes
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

                        boolean aprobado = "APROBADO".equalsIgnoreCase(estadoRaw);
                        btnSubir.setAlpha(aprobado ? 0.5f : 1f);
                        btnSubir.setTag(aprobado);
                    } else {
                        tvEstado.setText("Sin enviar");
                        tvEstado.setTextColor(0xFF555555);
                        btnSubir.setAlpha(1f);
                        btnSubir.setTag(false);
                    }
                });
    }

    private void subirTramiteAFirebase(Uri pdfUri,
                                       String idDocumento,
                                       String tipo,
                                       TextView tvEstado,
                                       LinearLayout btnSubir) {
        if (usuarioRef == null) return;

        String rutaStorage = "usuario/" + usuarioRef.getId()
                + "/tramites/" + idDocumento + ".pdf";

        StorageReference ref = storage.getReference().child(rutaStorage);

        ref.putFile(pdfUri)
                .addOnSuccessListener(taskSnapshot ->
                        ref.getDownloadUrl().addOnSuccessListener(uri -> {

                            Map<String, Object> data = new HashMap<>();
                            data.put("tipo", tipo);
                            data.put("urlPdf", uri.toString());
                            data.put("estado", "EN_REVISION");
                            data.put("fechaSubida", FieldValue.serverTimestamp());

                            usuarioRef.collection("tramites")
                                    .document(idDocumento)
                                    .set(data, SetOptions.merge())
                                    .addOnSuccessListener(unused -> {
                                        Toast.makeText(getContext(),
                                                "Documento enviado.",
                                                Toast.LENGTH_SHORT).show();
                                        // refrescar estado
                                        cargarTramite(idDocumento, tvEstado, btnSubir);
                                    });
                        }))
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(),
                                "Error al subir: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }

    private String formatearEstadoParaAlumno(String estado) {
        if (estado == null) return "Sin enviar";

        switch (estado) {
            case "EN_REVISION": return "En revisión";
            case "APROBADO":    return "Aprobado";
            case "RECHAZADO":   return "Rechazado";
            default:            return estado;
        }
    }

    // ---------- Calificación final (solo lectura) ----------

    private void cargarCalificacionFinal() {
        if (usuarioRef == null) return;

        usuarioRef.get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) return;

                    // 🔹 Leer calificacionFinal tolerando Number o String
                    Object califObj = doc.get("calificacionFinal");
                    Double calif = null;

                    if (califObj instanceof Number) {
                        calif = ((Number) califObj).doubleValue();
                    } else if (califObj instanceof String) {
                        try {
                            calif = Double.parseDouble((String) califObj);
                        } catch (NumberFormatException e) {
                            calif = null; // si viene algo raro, lo ignoramos
                        }
                    }

                    String estatus = doc.getString("estatusFinal");  // ej. "LIBERADA" / "EN_PROCESO"

                    // 🔹 Mostrar calificación
                    if (calif == null) {
                        tvCalificacionFinal.setText("Calificación: Aún no registrada");
                    } else {
                        // Si es 90.0 mostrar "90", si es 89.5 mostrar "89.5"
                        if (calif % 1 == 0) {
                            tvCalificacionFinal.setText("Calificación: " + calif.intValue());
                        } else {
                            tvCalificacionFinal.setText("Calificación: " + calif);
                        }
                    }

                    // 🔹 Mostrar estatus de liberación
                    if (estatus == null) {
                        tvEstadoLiberacion.setText("Estatus: En proceso");
                        tvEstadoLiberacion.setTextColor(0xFF555555);
                    } else if ("LIBERADA".equalsIgnoreCase(estatus)) {
                        tvEstadoLiberacion.setText("Estatus: Liberada");
                        tvEstadoLiberacion.setTextColor(0xFF357844); // verde
                    } else {
                        tvEstadoLiberacion.setText("Estatus: " + estatus);
                        tvEstadoLiberacion.setTextColor(0xFF555555);
                    }
                })
                .addOnFailureListener(e -> {
                    // Opcional: log o toast si quieres
                    // Toast.makeText(getContext(), "Error al cargar calificación", Toast.LENGTH_SHORT).show();
                });
    }

    private void verificarPermisoCartaTermino() {
        if (usuarioRef == null) return;

        usuarioRef.collection("seguimiento")
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null || !isAdded()) return;

                    boolean act1Ok = false;
                    boolean act2Ok = false;
                    boolean act3Ok = false;

                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        String id = doc.getId();              // "actividad1", "actividad2", "actividad3"
                        String estado = doc.getString("estado");

                        boolean aceptada = "ACEPTADO".equalsIgnoreCase(estado);

                        if ("actividad1".equals(id) && aceptada) act1Ok = true;
                        if ("actividad2".equals(id) && aceptada) act2Ok = true;
                        if ("actividad3".equals(id) && aceptada) act3Ok = true;
                    }

                    puedeSubirCartaTermino = act1Ok && act2Ok && act3Ok;

                    if (!puedeSubirCartaTermino) {
                        // 🔴 Se ve apagado, pero sigue recibiendo clics
                        btnSubirCartaTermino.setAlpha(0.3f);
                    } else {
                        // ✅ Cuando ya puede, recargamos el estado real de la carta
                        cargarTramite("carta_termino", tvEstadoCartaTermino, btnSubirCartaTermino);
                    }
                });
    }


}