package com.example.proyectoresidencia;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class SeguimientoAlumnoAdapter extends RecyclerView.Adapter<SeguimientoAlumnoAdapter.ViewHolder> {

    private List<SeguimientoItem> lista;
    private Context context;

    public SeguimientoAlumnoAdapter(List<SeguimientoItem> lista, Context context) {
        this.lista = lista;
        this.context = context;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_seguimiento_alumno, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        SeguimientoItem item = lista.get(position);

        // Número + título, por ejemplo: "1. Seguimiento"
        String tituloBase = (item.getNumero() > 0 ? item.getNumero() + ". " : "");
        String titulo = item.getTitulo() != null ? item.getTitulo() : "";
        holder.tvTitulo.setText(tituloBase + titulo);

        // Comentario del docente
        holder.tvComentario.setText(
                item.getComentariosDocente() != null ? item.getComentariosDocente() : ""
        );

        // Estado + icono
        String estado = item.getEstado();
        if (estado == null) estado = "EN_REVISION";

        switch (estado) {
            case "EN_REVISION":
                holder.tvEstado.setText("En revisión");
                holder.ivEstado.setImageResource(R.drawable.revision);
                break;
            case "ACEPTADO":
                holder.tvEstado.setText("Aceptado");
                holder.ivEstado.setImageResource(R.drawable.aceptado);
                break;
            case "RECHAZADO":
                holder.tvEstado.setText("Rechazado");
                holder.ivEstado.setImageResource(R.drawable.rechazado);
                break;
            default:
                holder.tvEstado.setText("En revisión");
                holder.ivEstado.setImageResource(R.drawable.revision);
                break;
        }
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitulo, tvEstado, tvComentario;
        ImageView ivEstado;

        ViewHolder(View itemView) {
            super(itemView);
            tvTitulo = itemView.findViewById(R.id.tvTituloActividadAlumno);
            tvEstado = itemView.findViewById(R.id.tvEstadoActividadAlumno);
            tvComentario = itemView.findViewById(R.id.tvComentariosActividadAlumno);
            ivEstado = itemView.findViewById(R.id.ivEstadoActividadAlumno);
        }
    }
}
