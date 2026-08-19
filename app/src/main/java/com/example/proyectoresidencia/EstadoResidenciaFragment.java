package com.example.proyectoresidencia;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

public class EstadoResidenciaFragment extends Fragment {

    // Ahora la barra se basa en 3 grandes fases:
    // 1) PREVIO (3 trámites aprobados)
    // 2) DURANTE (3 actividades aceptadas)
    // 3) FINAL   (carta de término aprobada + calificación final registrada)
    private static final int TOTAL_FASES = 3;

    private ProgressBar progress;
    private TextView tvChip;
    private TextView tvDetalle;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_estado_residencia, container, false);

        tvChip   = view.findViewById(R.id.tvChipEstadoResidencia);
        progress = view.findViewById(R.id.progressResidencia);
        tvDetalle = view.findViewById(R.id.tvProgresoDetalle);

        PrefManager pref = new PrefManager(requireContext());
        String usuarioActual = pref.obtenerSesionActiva();

        if (usuarioActual == null) {
            Toast.makeText(getContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show();
            return view;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // 1) buscar doc del usuario
        db.collection("usuario")
                .whereEqualTo("usuario", usuarioActual)
                .get()
                .addOnSuccessListener(query -> {
                    if (query.isEmpty()) {
                        Toast.makeText(getContext(),
                                "Usuario no encontrado en Firestore",
                                Toast.LENGTH_SHORT).show();
                        mostrarProgreso(0, false, false, false);
                        return;
                    }

                    DocumentReference docRef = query.getDocuments().get(0).getReference();
                    // 2) Calcular progreso general con FASES
                    calcularProgresoGeneral(docRef);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(),
                            "Error al leer usuario: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                    mostrarProgreso(0, false, false, false);
                });

        // Botón cerrar
        view.findViewById(R.id.btnCerrar).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        // Botón para ir a Trámites y formatos
        Button btnTramites = view.findViewById(R.id.btnTramitesFormatos);
        btnTramites.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.nav_tramites)
        );

        return view;
    }

    /**
     * Orquesta la lectura de:
     *  - subcolección "tramites"  (para PREVIO + carta término)
     *  - subcolección "seguimiento" (para DURANTE)
     *  - documento principal (para calificacionFinal / estatusFinal)
     */
    private void calcularProgresoGeneral(DocumentReference docRef) {

        // Primero leemos los trámites
        docRef.collection("tramites")
                .get()
                .addOnSuccessListener(tramitesSnap -> {

                    boolean fasePrevioOk  = false;
                    boolean cartaTerminoOk = false;

                    if (tramitesSnap != null && !tramitesSnap.isEmpty()) {

                        String estSol  = obtenerEstadoTramite(tramitesSnap, "solicitud_residencia");
                        String estPres = obtenerEstadoTramite(tramitesSnap, "carta_presentacion");
                        String estAcept = obtenerEstadoTramite(tramitesSnap, "carta_aceptacion");
                        String estCartaTerm = obtenerEstadoTramite(tramitesSnap, "carta_termino");

                        fasePrevioOk =
                                esAprobado(estSol) &&
                                        esAprobado(estPres) &&
                                        esAprobado(estAcept);

                        cartaTerminoOk = esAprobado(estCartaTerm);
                    }

                    final boolean previoOkFinal = fasePrevioOk;
                    final boolean cartaTerminoOkFinal = cartaTerminoOk;

                    // Luego leemos el seguimiento (DURANTE)
                    docRef.collection("seguimiento")
                            .get()
                            .addOnSuccessListener(segSnap -> {

                                boolean faseDuranteOk = false;

                                if (segSnap != null && !segSnap.isEmpty()) {
                                    boolean act1Ok = esActividadAceptada(segSnap, "actividad1");
                                    boolean act2Ok = esActividadAceptada(segSnap, "actividad2");
                                    boolean act3Ok = esActividadAceptada(segSnap, "actividad3");

                                    faseDuranteOk = act1Ok && act2Ok && act3Ok;
                                }

                                final boolean duranteOkFinal = faseDuranteOk;

                                // Finalmente leemos el documento principal para la calificación
                                docRef.get()
                                        .addOnSuccessListener(doc -> {

                                            boolean faseFinalOk = false;

                                            if (doc.exists()) {
                                                Double calif = doc.getDouble("calificacionFinal");
                                                String estatusFinal = doc.getString("estatusFinal");

                                                // Regla: fase final OK si hay calificación y la carta de término está aprobada
                                                if (calif != null && cartaTerminoOkFinal) {
                                                    faseFinalOk = true;
                                                }

                                                // Si aparte usas estatusFinal = LIBERADA, puedes hacer más estricto:
                                                // if (calif != null && cartaTerminoOkFinal &&
                                                //     "LIBERADA".equalsIgnoreCase(estatusFinal)) { ... }
                                            }

                                            // Ya tenemos las 3 fases
                                            mostrarProgreso(TOTAL_FASES, previoOkFinal, duranteOkFinal, faseFinalOk);
                                        })
                                        .addOnFailureListener(e -> {
                                            Toast.makeText(getContext(),
                                                    "Error al leer datos finales: " + e.getMessage(),
                                                    Toast.LENGTH_SHORT).show();
                                            mostrarProgreso(TOTAL_FASES, previoOkFinal, duranteOkFinal, false);
                                        });

                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(getContext(),
                                        "Error al leer seguimiento: " + e.getMessage(),
                                        Toast.LENGTH_SHORT).show();
                                mostrarProgreso(TOTAL_FASES, previoOkFinal, false, false);
                            });

                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(),
                            "Error al leer trámites: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                    mostrarProgreso(TOTAL_FASES, false, false, false);
                });
    }

    // ---------- Helpers de lectura ----------

    private String obtenerEstadoTramite(QuerySnapshot snap, String idDoc) {
        DocumentSnapshot d = snap.getDocuments()
                .stream()
                .filter(doc -> idDoc.equals(doc.getId()))
                .findFirst()
                .orElse(null);

        return (d != null) ? d.getString("estado") : null;
    }

    private boolean esAprobado(String estado) {
        return estado != null && estado.equalsIgnoreCase("APROBADO");
    }

    private boolean esActividadAceptada(QuerySnapshot snap, String idDoc) {
        DocumentSnapshot d = snap.getDocuments()
                .stream()
                .filter(doc -> idDoc.equals(doc.getId()))
                .findFirst()
                .orElse(null);

        if (d == null) return false;
        String est = d.getString("estado");
        return est != null && est.equalsIgnoreCase("ACEPTADO");
    }

    // ---------- Mostrar progreso en UI ----------

    private void mostrarProgreso(int totalFases,
                                 boolean previoOk,
                                 boolean duranteOk,
                                 boolean finalOk) {

        int completadas = 0;
        if (previoOk)  completadas++;
        if (duranteOk) completadas++;
        if (finalOk)   completadas++;

        int porcentaje;
        if (totalFases <= 0) {
            porcentaje = 0;
        } else {
            porcentaje = (int) ((completadas * 100.0f) / totalFases);
        }

        progress.setMax(100);
        progress.setProgress(porcentaje);

        // Texto de detalle, algo tipo "2 / 3 fases completadas (66%)"
        tvDetalle.setText(
                completadas + " / " + totalFases +
                        " fases completadas (" + porcentaje + "%)"
        );

        // Ahora mapeamos a un estado general
        String estadoGeneral = calcularEstadoGeneral(previoOk, duranteOk, finalOk, porcentaje);
        tvChip.setText(estadoGeneral.toUpperCase());
    }

    /**
     * Estado general más amigable usando las 3 fases.
     */
    private String calcularEstadoGeneral(boolean previoOk,
                                         boolean duranteOk,
                                         boolean finalOk,
                                         int porcentaje) {

        if (!previoOk && !duranteOk && !finalOk) {
            return "No iniciada";
        }

        if (previoOk && !duranteOk && !finalOk) {
            return "En trámite (previo)";
        }

        if (previoOk && duranteOk && !finalOk) {
            return "En curso";
        }

        if (finalOk && porcentaje == 100) {
            return "Concluida / liberada";
        }

        // Caso intermedio raro → usamos el porcentaje
        if (porcentaje < 50) return "En curso";
        if (porcentaje < 100) return "En revisión";

        return "Concluida";
    }
}
