package com.example.proyectoresidencia;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TramitesDocenteAdapter extends RecyclerView.Adapter<TramitesDocenteAdapter.TramiteViewHolder> {

    private final List<TramiteDocenteItem> tramites;
    private final DocumentReference usuarioRef;
    private final Context context;

    public TramitesDocenteAdapter(List<TramiteDocenteItem> tramites,
                                  DocumentReference usuarioRef,
                                  Context context) {
        this.tramites = tramites;
        this.usuarioRef = usuarioRef;
        this.context = context;
    }

    @NonNull
    @Override
    public TramiteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_tramites_docente, parent, false);
        return new TramiteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TramiteViewHolder holder, int position) {
        TramiteDocenteItem item = tramites.get(position);

        holder.tvTituloTramite.setText(item.getTitulo());

        // Cargar info actual del trámite
        cargarTramite(item.getIdDocumento(), holder);

        // Ver PDF
        holder.btnVer.setOnClickListener(v -> {
            if (holder.urlActual == null || holder.urlActual.isEmpty()) {
                Toast.makeText(context,
                        "Aún no hay archivo para este trámite.",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(Uri.parse(holder.urlActual), "application/pdf");
            intent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
            context.startActivity(intent);
        });

        // Aceptar
        holder.btnAceptar.setOnClickListener(v -> {
            if (holder.tieneArchivo) {
                actualizarEstado(item.getIdDocumento(), "APROBADO", holder);
            } else {
                Toast.makeText(context,
                        "No hay archivo para aceptar.",
                        Toast.LENGTH_SHORT).show();
            }
        });

        // Rechazar
        holder.btnRechazar.setOnClickListener(v -> {
            if (holder.tieneArchivo) {
                actualizarEstado(item.getIdDocumento(), "RECHAZADO", holder);
            } else {
                Toast.makeText(context,
                        "No hay archivo para rechazar.",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return tramites.size();
    }

    class TramiteViewHolder extends RecyclerView.ViewHolder {

        TextView tvTituloTramite;
        TextView tvNombreArchivo;
        TextView tvEstadoTramite;
        ImageView ivEstadoTramite;
        ImageView btnVer;
        Button btnAceptar, btnRechazar;

        // estado interno del ítem
        String urlActual;
        boolean tieneArchivo = false;
        String estadoActual = "SIN_ENVIAR";

        TramiteViewHolder(@NonNull View itemView) {
            super(itemView);

            tvTituloTramite = itemView.findViewById(R.id.tvTituloTramite);
            tvNombreArchivo = itemView.findViewById(R.id.etNombreArchivo);
            btnVer          = itemView.findViewById(R.id.visualizar1);
            btnAceptar      = itemView.findViewById(R.id.aceptarActividad);
            btnRechazar     = itemView.findViewById(R.id.rechazarActividad);
            tvEstadoTramite = itemView.findViewById(R.id.tvEstadoTramite);
            ivEstadoTramite = itemView.findViewById(R.id.ivEstadoTramite);

        }
    }

    private void cargarTramite(String idDocumento, TramiteViewHolder holder) {
        usuarioRef.collection("tramites")
                .document(idDocumento)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String urlPdf  = doc.getString("urlPdf");
                        String estado  = doc.getString("estado");
                        String nombre  = doc.getString("nombreArchivo");

                        if (nombre == null || nombre.isEmpty()) {
                            nombre = idDocumento + ".pdf";
                        }

                        holder.tieneArchivo = (urlPdf != null && !urlPdf.isEmpty());
                        holder.urlActual    = urlPdf;
                        holder.estadoActual = (estado != null) ? estado : "EN_REVISION";

                        if (!holder.tieneArchivo) {
                            // 🔹 Hay doc en Firestore pero sin PDF (raro, pero lo manejamos)
                            holder.tvNombreArchivo.setText("Sin archivo");
                            holder.tvEstadoTramite.setText("Sin archivo");
                            holder.ivEstadoTramite.setImageResource(R.drawable.revision);

                            holder.btnAceptar.setEnabled(false);
                            holder.btnRechazar.setEnabled(false);
                            holder.btnAceptar.setAlpha(0.5f);
                            holder.btnRechazar.setAlpha(0.5f);
                            return;
                        }

                        // 🔹 Sí hay archivo: mostramos nombre, estado e icono
                        holder.tvNombreArchivo.setText(nombre);

                        switch (holder.estadoActual) {
                            case "APROBADO":
                                holder.tvEstadoTramite.setText("Aprobado");
                                holder.ivEstadoTramite.setImageResource(R.drawable.aceptado);
                                break;

                            case "RECHAZADO":
                                holder.tvEstadoTramite.setText("Rechazado");
                                holder.ivEstadoTramite.setImageResource(R.drawable.rechazado);
                                break;

                            case "EN_REVISION":
                            default:
                                holder.tvEstadoTramite.setText("En revisión");
                                holder.ivEstadoTramite.setImageResource(R.drawable.revision);
                                break;
                        }

                        // 🔹 Botones según estado
                        if ("EN_REVISION".equalsIgnoreCase(holder.estadoActual)) {
                            holder.btnAceptar.setEnabled(true);
                            holder.btnRechazar.setEnabled(true);
                            holder.btnAceptar.setAlpha(1f);
                            holder.btnRechazar.setAlpha(1f);
                        } else {
                            holder.btnAceptar.setEnabled(false);
                            holder.btnRechazar.setEnabled(false);
                            holder.btnAceptar.setAlpha(0.5f);
                            holder.btnRechazar.setAlpha(0.5f);
                        }

                    } else {
                        // 🔹 No existe ese trámite aún → card “vacía”
                        holder.tieneArchivo = false;
                        holder.urlActual    = null;
                        holder.estadoActual = "SIN_ENVIAR";

                        holder.tvNombreArchivo.setText("Sin archivo");
                        holder.tvEstadoTramite.setText("Sin archivo");
                        holder.ivEstadoTramite.setImageResource(R.drawable.revision);

                        holder.btnAceptar.setEnabled(false);
                        holder.btnRechazar.setEnabled(false);
                        holder.btnAceptar.setAlpha(0.5f);
                        holder.btnRechazar.setAlpha(0.5f);
                    }
                });
    }



    private void actualizarEstado(String idDocumento,
                                  String nuevoEstado,
                                  TramiteViewHolder holder) {

        Map<String, Object> data = new HashMap<>();
        data.put("estado", nuevoEstado);

        usuarioRef.collection("tramites")
                .document(idDocumento)
                .set(data, SetOptions.merge())
                .addOnSuccessListener(unused -> {
                    Toast.makeText(context,
                            "Estado actualizado a " + nuevoEstado,
                            Toast.LENGTH_SHORT).show();

                    // Volver a cargar para refrescar botones
                    cargarTramite(idDocumento, holder);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(context,
                            "Error al actualizar estado: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }
}
