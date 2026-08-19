package com.example.proyectoresidencia;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class DocenteFragment extends Fragment {

    private RecyclerView recyclerAlumnos;
    private AlumnoAdapter adapter;
    private final List<Alumno> listaAlumnos = new ArrayList<>();

    public DocenteFragment() {}

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_docente, container, false);

        recyclerAlumnos = view.findViewById(R.id.recyclerAlumnos);
        recyclerAlumnos.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AlumnoAdapter(listaAlumnos, this);
        recyclerAlumnos.setAdapter(adapter);

        cargarAlumnosAsesorados();

        return view;
    }

    private void cargarAlumnosAsesorados() {
        listaAlumnos.clear();
        adapter.notifyDataSetChanged();

        PrefManager prefManager = new PrefManager(requireContext());
        String nombreDocente = prefManager.obtenerSesionActiva();

        if (nombreDocente == null) {
            Toast.makeText(getContext(), "Sesión no activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("usuario")
                .whereEqualTo("rol", "Estudiante")
                .whereEqualTo("estado", "Aceptado")
                .get()
                .addOnSuccessListener(usuarios -> {
                    for (DocumentSnapshot userDoc : usuarios) {
                        String asesor = userDoc.getString("asesor");
                        if (asesor != null && asesor.equalsIgnoreCase(nombreDocente)) {
                            String nombre = userDoc.getString("nombre");
                            String noControl = userDoc.getString("noControl");
                            String proyecto = userDoc.getString("proyecto");
                            String foto = userDoc.getString("foto");
                            String uid = userDoc.getId();
                            String carrera  = userDoc.getString("carrera");

                            Alumno alumno = new Alumno(nombre, carrera, noControl, proyecto, foto);
                            alumno.uid = uid;
                            listaAlumnos.add(alumno);
                        }
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(), "Error al cargar alumnos", Toast.LENGTH_SHORT).show();
                });
    }
}
