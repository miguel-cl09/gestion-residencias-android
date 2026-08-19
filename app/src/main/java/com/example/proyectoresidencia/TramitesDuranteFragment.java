package com.example.proyectoresidencia;

import android.app.AlertDialog;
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
import androidx.navigation.fragment.NavHostFragment;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

public class TramitesDuranteFragment extends Fragment {

    // Firebase
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private DocumentReference usuarioRef;
    private String usuarioActual;

    // Launchers
    private ActivityResultLauncher<String> pdfPickerLauncherCronograma;
    private ActivityResultLauncher<String> pdfPickerLauncherEval;
    private ActivityResultLauncher<String> pdfPickerLauncherSeg;

    // Botones subir (los necesitamos como campos para la secuencia)
    private LinearLayout btnSubirCronograma;
    private LinearLayout btnSubirEval;
    private LinearLayout btnSubirSeg;

    // Resumen de reportes
    private TextView tvRep1, tvRep2, tvRepFinal;

    // Flags de aprobación para la secuencia
    private boolean cronogramaAprobado = false;
    private boolean formatoEvalAprobado = false;
    private boolean formatoSegAprobado = false;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        PrefManager pref = new PrefManager(requireContext());
        usuarioActual = pref.obtenerSesionActiva();

        // Registrar launchers AQUÍ
        pdfPickerLauncherCronograma = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        subirTramiteAFirebase(
                                uri,
                                "cronograma",
                                "CRONOGRAMA"
                        );
                    }
                });

        pdfPickerLauncherEval = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        subirTramiteAFirebase(
                                uri,
                                "formato_evaluacion",
                                "FORMATO_EVALUACION"
                        );
                    }
                });

        pdfPickerLauncherSeg = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        subirTramiteAFirebase(
                                uri,
                                "formato_seguimiento",
                                "FORMATO_SEGUIMIENTO"
                        );
                    }
                });
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_tramites_durante, container, false);

        if (usuarioActual == null) {
            Toast.makeText(getContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show();
            return view;
        }

        db.collection("usuario")
                .whereEqualTo("usuario", usuarioActual)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        usuarioRef = query.getDocuments().get(0).getReference();

                        configurarCards(view);
                        cargarResumenReportes();

                        // ⬇️ NUEVO: controlar que Cronograma solo se habilite
                        // cuando los trámites de "Antes" estén aprobados
                        configurarBotonCronogramaSegunPrevio();
                    } else {
                        Toast.makeText(getContext(),
                                "Usuario no encontrado en Firestore",
                                Toast.LENGTH_SHORT).show();
                    }
                });

        return view;
    }

    private void configurarCards(View view) {

        // ====== CARD 1: Cronograma ======
        btnSubirCronograma = view.findViewById(R.id.btnSubirCronograma);
        LinearLayout btnVerCronograma   = view.findViewById(R.id.btnVerCronograma);
        TextView tvEstadoCronograma     = view.findViewById(R.id.tvEstadoCronograma);

        configurarCardTramite(
                "cronograma",
                tvEstadoCronograma,
                btnSubirCronograma,
                btnVerCronograma,
                pdfPickerLauncherCronograma
        );

        // ====== CARD 2: Formato evaluación ======
        btnSubirEval = view.findViewById(R.id.btnSubirFormatoEval);
        LinearLayout btnVerEval   = view.findViewById(R.id.btnVerFormatoEval);
        TextView tvEstadoEval     = view.findViewById(R.id.tvEstadoFormatoEval);

        configurarCardTramite(
                "formato_evaluacion",
                tvEstadoEval,
                btnSubirEval,
                btnVerEval,
                pdfPickerLauncherEval
        );

        // ====== CARD 3: Formato seguimiento ======
        btnSubirSeg = view.findViewById(R.id.btnSubirFormatoSeg);
        LinearLayout btnVerSeg   = view.findViewById(R.id.btnVerFormatoSeg);
        TextView tvEstadoSeg     = view.findViewById(R.id.tvEstadoFormatoSeg);

        configurarCardTramite(
                "formato_seguimiento",
                tvEstadoSeg,
                btnSubirSeg,
                btnVerSeg,
                pdfPickerLauncherSeg
        );

        // ====== CARD 4: Resumen de reportes ======
        tvRep1      = view.findViewById(R.id.tvReporte1Resumen);
        tvRep2      = view.findViewById(R.id.tvReporte2Resumen);
        tvRepFinal  = view.findViewById(R.id.tvReporteFinalResumen);

        View btnVerReportes = view.findViewById(R.id.btnVerReportes);
        btnVerReportes.setOnClickListener(v -> {
            NavHostFragment.findNavController(TramitesDuranteFragment.this)
                    .navigate(R.id.page_calendario);
        });
    }

    /**
     * Configura cada card: estado + click subir/ver.
     */
    private void configurarCardTramite(String idDocumento,
                                       TextView tvEstado,
                                       View btnSubir,
                                       View btnVer,
                                       ActivityResultLauncher<String> launcher) {

        if (usuarioRef == null) return;

        // Cargar estado inicial
        cargarTramite(idDocumento, tvEstado, btnSubir);

        // SUBIR PDF
        if ("cronograma".equals(idDocumento)) {
            // ⬇️ IMPORTANTE:
            // El click de Cronograma se controla aparte en configurarBotonCronogramaSegunPrevio()
        } else {
            btnSubir.setOnClickListener(v -> {
                Boolean aprobado = (Boolean) btnSubir.getTag();
                if (aprobado != null && aprobado) {
                    Toast.makeText(getContext(),
                            "Este documento ya fue aprobado. No puedes subir otro.",
                            Toast.LENGTH_SHORT).show();
                } else {
                    launcher.launch("application/pdf");
                }
            });
        }

        // VER PDF (igual para todos)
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

    /**
     * Lee un trámite y actualiza:
     * - texto de estado
     * - flag de aprobado
     * - bloqueo de botones según la secuencia
     */
    private void cargarTramite(String idDocumento,
                               TextView tvEstado,
                               View btnSubir) {

        usuarioRef.collection("tramites")
                .document(idDocumento)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String estadoRaw = doc.getString("estado"); // EN_REVISION, APROBADO, RECHAZADO, null

                        String textoBonito = formatearEstadoParaAlumno(estadoRaw);
                        tvEstado.setText("Estado: " + textoBonito);

                        // Colores como en 'Antes'
                        if ("RECHAZADO".equalsIgnoreCase(estadoRaw)) {
                            tvEstado.setTextColor(0xFFB00020);  // rojo

                            new AlertDialog.Builder(requireContext())
                                    .setTitle("Trámite rechazado")
                                    .setMessage("Tu archivo fue rechazado. Sube una nueva versión para que pueda ser evaluada de nuevo.")
                                    .setPositiveButton("Entendido", null)
                                    .show();

                        } else if ("APROBADO".equalsIgnoreCase(estadoRaw)) {
                            tvEstado.setTextColor(0xFF357844);  // verde
                        } else if ("EN_REVISION".equalsIgnoreCase(estadoRaw)) {
                            tvEstado.setTextColor(0xFF555555);  // gris
                        } else {
                            tvEstado.setTextColor(0xFF555555);  // Sin enviar u otro -> gris
                        }

                        boolean aprobado = "APROBADO".equalsIgnoreCase(estadoRaw);
                        btnSubir.setAlpha(aprobado ? 0.5f : 1f);
                        btnSubir.setTag(aprobado);

                        // Actualizamos flags de la secuencia
                        if ("cronograma".equals(idDocumento)) {
                            cronogramaAprobado = aprobado;
                        } else if ("formato_evaluacion".equals(idDocumento)) {
                            formatoEvalAprobado = aprobado;
                        } else if ("formato_seguimiento".equals(idDocumento)) {
                            formatoSegAprobado = aprobado;
                        }

                    } else {
                        tvEstado.setText("Sin enviar");
                        tvEstado.setTextColor(0xFF555555); // gris
                        btnSubir.setAlpha(1f);
                        btnSubir.setTag(false);

                        if ("cronograma".equals(idDocumento)) {
                            cronogramaAprobado = false;
                        } else if ("formato_evaluacion".equals(idDocumento)) {
                            formatoEvalAprobado = false;
                        } else if ("formato_seguimiento".equals(idDocumento)) {
                            formatoSegAprobado = false;
                        }
                    }

                    // Después de cada carga, recalculamos la secuencia
                    actualizarBloqueoSecuenciaDurante();
                });
    }

    /**
     * Misma idea que en AntesFragment, pero para DURANTE:
     * - Cronograma primero.
     * - Formato evaluación solo si cronograma aprobado.
     * - Formato seguimiento solo si formato evaluación aprobado.
     */
    private void actualizarBloqueoSecuenciaDurante() {

        // 1) Cronograma: siempre se puede subir mientras NO esté aprobado
        if (btnSubirCronograma != null) {
            if (cronogramaAprobado) {
                btnSubirCronograma.setEnabled(false);
                btnSubirCronograma.setAlpha(0.5f);
            } else {
                btnSubirCronograma.setEnabled(true);
                // El alpha final lo ajusta también configurarBotonCronogramaSegunPrevio()
            }
        }

        // 2) Formato evaluación
        if (btnSubirEval != null) {
            if (!cronogramaAprobado) {
                btnSubirEval.setEnabled(false);
                btnSubirEval.setAlpha(0.3f);
            } else if (formatoEvalAprobado) {
                btnSubirEval.setEnabled(false);
                btnSubirEval.setAlpha(0.5f);
            } else {
                btnSubirEval.setEnabled(true);
                btnSubirEval.setAlpha(1f);
            }
        }

        // 3) Formato seguimiento
        if (btnSubirSeg != null) {
            if (!formatoEvalAprobado) {
                btnSubirSeg.setEnabled(false);
                btnSubirSeg.setAlpha(0.3f);
            } else if (formatoSegAprobado) {
                btnSubirSeg.setEnabled(false);
                btnSubirSeg.setAlpha(0.5f);
            } else {
                btnSubirSeg.setEnabled(true);
                btnSubirSeg.setAlpha(1f);
            }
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
                return estado;
        }
    }

    /**
     * Sube un trámite de DURANTE
     */
    private void subirTramiteAFirebase(Uri pdfUri,
                                       String idDocumento,
                                       String tipo) {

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
                                                "Archivo enviado.",
                                                Toast.LENGTH_SHORT).show();
                                    });
                        }))
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(),
                                "Error al subir: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }

    private void cargarResumenReportes() {
        if (usuarioRef == null) return;

        usuarioRef.collection("seguimiento")
                .get()
                .addOnSuccessListener(query -> {

                    String estado1 = "-";
                    String estado2 = "-";
                    String estado3 = "-";

                    for (DocumentSnapshot d : query) {
                        String id = d.getId(); // ej: "actividad1", "actividad2", "actividad3"
                        String est = d.getString("estado"); // ACEPTADO / EN_REVISION / RECHAZADO...

                        String bonito;
                        if ("ACEPTADO".equalsIgnoreCase(est)) bonito = "Aceptado";
                        else if ("RECHAZADO".equalsIgnoreCase(est)) bonito = "Rechazado";
                        else if ("EN_REVISION".equalsIgnoreCase(est)) bonito = "En revisión";
                        else bonito = "Pendiente";

                        switch (id) {
                            case "actividad1":
                                estado1 = bonito;
                                break;
                            case "actividad2":
                                estado2 = bonito;
                                break;
                            case "actividad3":
                                estado3 = bonito;
                                break;
                        }
                    }

                    tvRep1.setText("Reporte 1: " + estado1);
                    tvRep2.setText("Reporte 2: " + estado2);
                    tvRepFinal.setText("Reporte final: " + estado3);
                });
    }

    // ─────────────────────────────────────
    // NUEVO: Controlar botón de CRONOGRAMA según "Antes"
    // ─────────────────────────────────────
    private void configurarBotonCronogramaSegunPrevio() {
        if (usuarioRef == null || btnSubirCronograma == null) return;

        // Al inicio lo dejamos "apagado"
        btnSubirCronograma.setEnabled(true);  // para que pueda dar click y ver el aviso
        btnSubirCronograma.setAlpha(0.3f);

        usuarioRef.collection("tramites")
                .get()
                .addOnSuccessListener(query -> {
                    Map<String, String> estados = new HashMap<>();

                    for (DocumentSnapshot d : query) {
                        String idDoc = d.getId();              // ej: "solicitud_residencia"
                        String estado = d.getString("estado"); // APROBADO / EN_REVISION / RECHAZADO / null
                        estados.put(idDoc, estado);
                    }

                    boolean previosOk =
                            esAprobadoAlumno(estados, "solicitud_residencia") &&
                                    esAprobadoAlumno(estados, "carta_presentacion") &&
                                    esAprobadoAlumno(estados, "carta_aceptacion");

                    if (previosOk) {
                        // ✅ Ya puede usar Cronograma normalmente
                        btnSubirCronograma.setAlpha(1f);
                        btnSubirCronograma.setOnClickListener(v -> {
                            Boolean aprobado = (Boolean) btnSubirCronograma.getTag();
                            if (aprobado != null && aprobado) {
                                Toast.makeText(getContext(),
                                        "Este documento ya fue aprobado. No puedes subir otro.",
                                        Toast.LENGTH_SHORT).show();
                            } else {
                                pdfPickerLauncherCronograma.launch("application/pdf");
                            }
                        });
                    } else {
                        // ❌ No cumple: sigue "gris" y solo muestra aviso
                        btnSubirCronograma.setAlpha(0.3f);
                        btnSubirCronograma.setOnClickListener(v -> {
                            new AlertDialog.Builder(requireContext())
                                    .setTitle("Cronograma no disponible")
                                    .setMessage(
                                            "Para poder subir el cronograma, primero deben estar " +
                                                    "aprobadas tu solicitud de residencias, carta de presentación " +
                                                    "y carta de aceptación en la pestaña \"Antes\"."
                                    )
                                    .setPositiveButton("Entendido", null)
                                    .show();
                        });
                    }
                });
    }

    private boolean esAprobadoAlumno(Map<String, String> estados, String idDoc) {
        String estado = estados.get(idDoc);
        return estado != null && estado.equalsIgnoreCase("APROBADO");
    }
}
