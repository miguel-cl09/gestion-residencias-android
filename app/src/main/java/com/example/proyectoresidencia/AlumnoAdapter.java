package com.example.proyectoresidencia;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AlumnoAdapter extends RecyclerView.Adapter<AlumnoAdapter.AlumnoViewHolder> {

    private final List<Alumno> listaAlumnos;
    private final Fragment fragment;


    public AlumnoAdapter(List<Alumno> listaAlumnos, Fragment fragment) {
        this.listaAlumnos = listaAlumnos;
        this.fragment = fragment;
    }

    private void verificarPermisoAsignarFechas(String uidAlumno, AlumnoViewHolder holder) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference usuarioRef = db.collection("usuario").document(uidAlumno);

        // 1) Leer asesorInterno
        usuarioRef.get()
                .addOnSuccessListener(doc -> {
                    String asesor = doc.getString("asesorInterno");
                    boolean tieneAsesor = asesor != null && !asesor.trim().isEmpty();

                    // 2) Leer trámites
                    usuarioRef.collection("tramites")
                            .get()
                            .addOnSuccessListener(query -> {
                                Map<String, String> estados = new HashMap<>();

                                for (DocumentSnapshot d : query) {
                                    estados.put(d.getId(), d.getString("estado"));
                                }

                                boolean todosPreviosAprobados =
                                        esAprobado(estados, "solicitud_residencia") &&
                                                esAprobado(estados, "carta_presentacion") &&
                                                esAprobado(estados, "carta_aceptacion");

                                // 🔹 Regla final:
                                holder.puedeAsignarFechas = tieneAsesor && todosPreviosAprobados;
                                if (holder.puedeAsignarFechas) {
                                    holder.agregarFechas.setAlpha(1f);      // se ve normal
                                } else {
                                    holder.agregarFechas.setAlpha(0.5f);    // se ve apagado pero SÍ responde al click
                                }
                            })
                            .addOnFailureListener(e -> {
                                holder.puedeAsignarFechas = false;
                                holder.agregarFechas.setAlpha(0.5f);
                            });
                })
                .addOnFailureListener(e -> {
                    holder.puedeAsignarFechas = false;
                    holder.agregarFechas.setAlpha(0.5f);
                });
    }

    private boolean esAprobado(Map<String, String> estados, String idDoc) {
        String estado = estados.get(idDoc);
        return estado != null && estado.equalsIgnoreCase("APROBADO");
    }


    @NonNull
    @Override
    public AlumnoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_lista_alumnos, parent, false);
        return new AlumnoViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull AlumnoViewHolder holder, int position) {
        Alumno alumno = listaAlumnos.get(position);

        holder.etNombreAlumno.setText(alumno.nombre);
        holder.etCarreraAlumno.setText(alumno.carrera);
        holder.etControlAlumno.setText(alumno.numeroControl);
        holder.etNombreProyecto.setText(alumno.proyecto);

        // Carrera: solo mostrar si hay algo real
        if (alumno.carrera == null
                || alumno.carrera.trim().isEmpty()
                || alumno.carrera.equalsIgnoreCase("desconocida")) {
            holder.etCarreraAlumno.setVisibility(View.GONE);
        } else {
            holder.etCarreraAlumno.setVisibility(View.VISIBLE);
            holder.etCarreraAlumno.setText(alumno.carrera);
        }

        Glide.with(holder.itemView.getContext())
                .load(alumno.foto)
                .placeholder(R.mipmap.ic_launcher_round)
                .into(holder.imgFoto);

        holder.btnOcultar.setOnClickListener(v -> {
            if (holder.layoutDetalles.getVisibility() == View.VISIBLE) {
                holder.layoutDetalles.setVisibility(View.GONE);
                holder.btnOcultar.setImageResource(R.drawable.baseline_expand_more_24);
            } else {
                holder.layoutDetalles.setVisibility(View.VISIBLE);
                holder.btnOcultar.setImageResource(R.drawable.ocultar);
            }
        });

        //btn ver perfil del alumno
        holder.verPerfil.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("uidAlumno", alumno.uid);
            NavHostFragment.findNavController(fragment)
                    .navigate(R.id.page_seguimiento_docente, args);
        });

        holder.btnTramites.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("uidAlumno", alumno.uid);

            NavHostFragment.findNavController(fragment)
                    .navigate(R.id.page_tramites_docente, args);
        });

        holder.puedeAsignarFechas = false;
        holder.agregarFechas.setAlpha(0.5f);
        verificarPermisoAsignarFechas(alumno.uid, holder);

        //btn asignar fechas al alumno
        holder.agregarFechas.setOnClickListener(v -> {
            if (holder.puedeAsignarFechas) {
                // Aquí va la navegación que YA TENÍAS para asignar fechas
                Bundle args = new Bundle();
                args.putString("uidAlumno", alumno.uid);
                NavHostFragment.findNavController(fragment)
                        .navigate(R.id.page_calendario_docente, args); // usa tu id real
            } else {
                // Aún no cumple -> mostrar alerta
                new androidx.appcompat.app.AlertDialog.Builder(v.getContext())
                        .setTitle("No puedes asignar fechas")
                        .setMessage("Los trámites previos del alumno todavía no han sido aprobados o no se ha asignado el asesor interno.")
                        .setPositiveButton("Aceptar", null)
                        .show();
            }
        });

    }

    @Override
    public int getItemCount() {
        return listaAlumnos.size();
    }

    static class AlumnoViewHolder extends RecyclerView.ViewHolder {
        TextView etNombreAlumno, etCarreraAlumno, etControlAlumno, etNombreProyecto;
        ImageView imgFoto, btnOcultar;
        LinearLayout layoutDetalles;
        Button verPerfil, agregarFechas, btnTramites;
        boolean puedeAsignarFechas = false;


        public AlumnoViewHolder(@NonNull View itemView) {
            super(itemView);
            etNombreAlumno = itemView.findViewById(R.id.etNombreAlumno);
            etCarreraAlumno = itemView.findViewById(R.id.etCarreraAlumno);
            etControlAlumno = itemView.findViewById(R.id.etNo_ControlAlumno);
            etNombreProyecto = itemView.findViewById(R.id.etNombreProyectoAlumno);
            imgFoto = itemView.findViewById(R.id.imageView);
            btnOcultar = itemView.findViewById(R.id.btnOcultar);
            layoutDetalles = itemView.findViewById(R.id.layoutDetalles);
            verPerfil = itemView.findViewById(R.id.verPerfil);
            agregarFechas = itemView.findViewById(R.id.agregarFechas);
            btnTramites = itemView.findViewById(R.id.btnTramites);
        }
    }
}
