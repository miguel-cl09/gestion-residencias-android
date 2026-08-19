package com.example.proyectoresidencia;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SolicitudAdapter extends RecyclerView.Adapter<SolicitudAdapter.ViewHolder> {

    private List<Solicitud> lista;
    private Context context;

    public SolicitudAdapter(List<Solicitud> lista, Context context) {
        this.lista = lista;
        this.context = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_lista_solicitudes, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Solicitud solicitud = lista.get(position);

        holder.nombre.setText(solicitud.getNombre());
        holder.noControl.setText(solicitud.getNoControl());
        holder.proyecto.setText(solicitud.getProyecto());

        holder.btnOcultar.setOnClickListener(v -> {
            if (holder.layoutDetalles.getVisibility() == View.GONE) {
                holder.layoutDetalles.setVisibility(View.VISIBLE);
                holder.btnOcultar.setRotation(180);
            } else {
                holder.layoutDetalles.setVisibility(View.GONE);
                holder.btnOcultar.setRotation(0);
            }
        });

        holder.aceptarRegistro.setOnClickListener(v -> {
            if (solicitud.getUid() == null || solicitud.getUid().isEmpty()) {
                Toast.makeText(context, "UID del alumno no encontrado", Toast.LENGTH_SHORT).show();
                return;
            }

            FirebaseFirestore db = FirebaseFirestore.getInstance();
            PrefManager pref = new PrefManager(context);
            String correoDocente = pref.obtenerSesionActiva();

            // Mapa de cambios: estado + asesor
            Map<String, Object> cambios = new HashMap<>();
            cambios.put("estado", "Aceptado");
            cambios.put("asesor", correoDocente);

            db.collection("usuario")
                    .document(solicitud.getUid())
                    .update(cambios)
                    .addOnSuccessListener(aVoid -> {
                        // Eliminar solicitud del docente
                        eliminarSolicitudDeDocente(db, solicitud.getUid());

                        Toast.makeText(context, "Alumno aceptado", Toast.LENGTH_SHORT).show();

                        int pos = holder.getAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) {
                            lista.remove(pos);
                            notifyItemRemoved(pos);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(context, "Error al aceptar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        Log.e("AceptarError", "Error al actualizar estado/asesor", e);
                    });
        });

        holder.rechazarRegistro.setOnClickListener(v -> {
            if (solicitud.getUid() == null || solicitud.getUid().isEmpty()) {
                Toast.makeText(context, "UID del alumno no encontrado", Toast.LENGTH_SHORT).show();
                return;
            }

            FirebaseFirestore db = FirebaseFirestore.getInstance();

            // Cambios a aplicar: estado + mensaje fijo
            Map<String, Object> cambios = new HashMap<>();
            cambios.put("estado", "Rechazado");
            cambios.put("motivoRechazo", "Tu registro fue rechazado. Corrige tus datos e inténtalo de nuevo.");

            db.collection("usuario")
                    .document(solicitud.getUid())
                    .update(cambios)
                    .addOnSuccessListener(aVoid -> {
                        // Eliminar la solicitud de la subcolección del docente
                        eliminarSolicitudDeDocente(db, solicitud.getUid());

                        Toast.makeText(context, "Solicitud rechazada", Toast.LENGTH_SHORT).show();

                        int pos = holder.getAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) {
                            lista.remove(pos);
                            notifyItemRemoved(pos);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(context, "Error al rechazar: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        Log.e("RechazarError", "Error al actualizar estado/motivo", e);
                    });
        });
    }

    private void eliminarSolicitudDeDocente(FirebaseFirestore db, String uidAlumno) {
        PrefManager pref = new PrefManager(context);
        String correoDocente = pref.obtenerSesionActiva();

        db.collection("docente")
                .whereEqualTo("usuario", correoDocente)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        String idDocente = query.getDocuments().get(0).getId();
                        db.collection("docente")
                                .document(idDocente)
                                .collection("solicitudes")
                                .document(uidAlumno)
                                .delete()
                                .addOnSuccessListener(unused ->
                                        Log.d("SolicitudAdapter", "Solicitud eliminada")
                                )
                                .addOnFailureListener(e ->
                                        Log.e("SolicitudAdapter", "Error al eliminar solicitud", e)
                                );
                    }
                });
    }


    @Override
    public int getItemCount() {
        return lista.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView nombre, noControl, proyecto;
        LinearLayout layoutDetalles;
        ImageView btnOcultar;
        Button aceptarRegistro, rechazarRegistro;

        public ViewHolder(View itemView) {
            super(itemView);
            nombre = itemView.findViewById(R.id.etNombreAlumnoSolicitud);
            noControl = itemView.findViewById(R.id.etNoControlAlumnoSolicitud);
            proyecto = itemView.findViewById(R.id.etNombreProyectoAlumnoSolicitud);
            layoutDetalles = itemView.findViewById(R.id.layoutDetalles);
            btnOcultar = itemView.findViewById(R.id.btnOcultar);
            aceptarRegistro = itemView.findViewById(R.id.aceptarRegistro);
            rechazarRegistro = itemView.findViewById(R.id.rechazarRegistro);
        }
    }
}
