package com.example.proyectoresidencia;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class SeguimientoDocenteAdapter extends RecyclerView.Adapter<SeguimientoDocenteAdapter.ViewHolder> {

    private List<SeguimientoItem> lista;
    private Context context;
    private String uidAlumno;
    private FirebaseFirestore db;

    public SeguimientoDocenteAdapter(List<SeguimientoItem> lista, Context context, String uidAlumno) {
        this.lista = lista;
        this.context = context;
        this.uidAlumno = uidAlumno;
        this.db = FirebaseFirestore.getInstance();
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_seguimiento_docente, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        SeguimientoItem item = lista.get(position);

        // Título
        holder.etTituloActividad.setText(item.getTitulo() != null ? item.getTitulo() : "");
        // Nombre de archivo
        holder.etNombreArchivo.setText(item.getNombreArchivo() != null ? item.getNombreArchivo() : "");
        // Comentarios actuales
        holder.etComentariosActividad.setText(
                item.getComentariosDocente() != null ? item.getComentariosDocente() : ""
        );

        // ====== ESTADO + ICONO ======
        String estado = item.getEstado();
        if (estado == null) estado = "EN_REVISION";

        switch (estado) {
            case "ACEPTADO":
                holder.tvEstadoActividadDocente.setText("Aceptado");
                holder.ivEstadoActividadDocente.setImageResource(R.drawable.aceptado);
                break;
            case "RECHAZADO":
                holder.tvEstadoActividadDocente.setText("Rechazado");
                holder.ivEstadoActividadDocente.setImageResource(R.drawable.rechazado);
                break;
            case "EN_REVISION":
            default:
                holder.tvEstadoActividadDocente.setText("En revisión");
                holder.ivEstadoActividadDocente.setImageResource(R.drawable.revision);
                break;
        }

        // 🔒 Lógica de bloqueo
        boolean finalizada =
                "ACEPTADO".equalsIgnoreCase(estado) ||
                        "RECHAZADO".equalsIgnoreCase(estado);

        if (finalizada) {
            // No permitir más cambios a esta versión
            holder.btnAceptar.setEnabled(false);
            holder.btnRechazar.setEnabled(false);
            holder.etComentariosActividad.setEnabled(false);

            holder.btnAceptar.setAlpha(0.5f);
            holder.btnRechazar.setAlpha(0.5f);
            holder.etComentariosActividad.setAlpha(0.8f);
        } else {
            // EN_REVISION → se puede decidir
            holder.btnAceptar.setEnabled(true);
            holder.btnRechazar.setEnabled(true);
            holder.etComentariosActividad.setEnabled(true);

            holder.btnAceptar.setAlpha(1f);
            holder.btnRechazar.setAlpha(1f);
            holder.etComentariosActividad.setAlpha(1f);
        }

        // Visualizar PDF
        holder.btnVisualizar.setOnClickListener(v -> {
            String url = item.getUrlPdf();
            if (url == null || url.isEmpty()) {
                Toast.makeText(context, "No hay PDF para esta actividad", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(Uri.parse(url), "application/pdf");
            intent.setFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
            context.startActivity(intent);
        });

        // ACEPTAR
        holder.btnAceptar.setOnClickListener(v -> {
            if (finalizada) return;

            String comentario = holder.etComentariosActividad.getText().toString().trim();
            if (comentario.isEmpty()) {
                comentario = "Aceptado sin comentarios";
            }

            actualizarActividad(item, "ACEPTADO", comentario);
        });

        // RECHAZAR
        holder.btnRechazar.setOnClickListener(v -> {
            if (finalizada) return;

            String comentario = holder.etComentariosActividad.getText().toString().trim();
            if (comentario.isEmpty()) {
                Toast.makeText(context,
                        "Escribe un comentario para poder rechazar la actividad",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            actualizarActividad(item, "RECHAZADO", comentario);
        });
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        TextView etTituloActividad, etNombreArchivo, etComentariosActividad;
        TextView tvEstadoActividadDocente;
        ImageView btnVisualizar, ivEstadoActividadDocente;
        Button btnAceptar, btnRechazar;

        ViewHolder(View itemView) {
            super(itemView);
            etTituloActividad = itemView.findViewById(R.id.etTituloActividad);
            etNombreArchivo = itemView.findViewById(R.id.etNombreArchivo);
            etComentariosActividad = itemView.findViewById(R.id.etComentariosActividad);

            tvEstadoActividadDocente = itemView.findViewById(R.id.tvEstadoActividadDocente);
            ivEstadoActividadDocente = itemView.findViewById(R.id.ivEstadoActividadDocente);

            btnVisualizar = itemView.findViewById(R.id.visualizar1);
            btnAceptar = itemView.findViewById(R.id.aceptarActividad);
            btnRechazar = itemView.findViewById(R.id.rechazarActividad);

            etComentariosActividad.setOnTouchListener((v, event) -> {
                // Permitir scroll dentro del EditText
                if (v.canScrollVertically(1) || v.canScrollVertically(-1)) {
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    if (event.getAction() == MotionEvent.ACTION_UP
                            || event.getAction() == MotionEvent.ACTION_CANCEL) {
                        v.getParent().requestDisallowInterceptTouchEvent(false);
                    }
                }
                return false;
            });
        }
    }

    private void actualizarActividad(SeguimientoItem item, String nuevoEstado, String comentario) {
        db.collection("usuario")
                .document(uidAlumno)
                .collection("seguimiento")
                .document(item.getId())
                .update(
                        "estado", nuevoEstado,
                        "comentariosDocente", comentario
                )
                .addOnSuccessListener(aVoid -> {
                    item.setEstado(nuevoEstado);
                    item.setComentariosDocente(comentario);
                    notifyDataSetChanged();
                    Toast.makeText(context,
                            "Actividad " + nuevoEstado.toLowerCase(),
                            Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(context, "Error al actualizar", Toast.LENGTH_SHORT).show()
                );
    }
}