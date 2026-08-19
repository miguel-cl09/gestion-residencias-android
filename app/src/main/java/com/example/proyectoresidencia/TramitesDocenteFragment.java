package com.example.proyectoresidencia;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class TramitesDocenteFragment extends Fragment {

    private RecyclerView rvTramites;
    private FirebaseFirestore db;
    private DocumentReference usuarioRef;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_tramites_docente, container, false);

        rvTramites = view.findViewById(R.id.rvTramitesDocente);
        rvTramites.setLayoutManager(new LinearLayoutManager(getContext()));
        TextView tvEmpty = view.findViewById(R.id.tvEmptyTramites);
        RecyclerView rvTramites = view.findViewById(R.id.rvTramitesDocente);

        db = FirebaseFirestore.getInstance();

        // 🔹 leer uidAlumno que mandaste desde el adapter
        Bundle args = getArguments();
        if (args == null) return view;

        String uidAlumno = args.getString("uidAlumno");
        if (uidAlumno == null) return view;

        // 🔹 referencia al doc del alumno
        usuarioRef = db.collection("usuario").document(uidAlumno);

        usuarioRef.collection("tramites")
                .get()
                .addOnSuccessListener(query -> {

                    List<TramiteDocenteItem> lista = new ArrayList<>();

                    for (DocumentSnapshot d : query) {
                        String idDoc  = d.getId();              // ej: "solicitud_residencia"
                        String tipo   = d.getString("tipo");    // ej: "SOLICITUD"
                        String titulo;

                        // Puedes mapear por idDoc o por tipo, como prefieras
                        switch (idDoc) {
                            case "solicitud_residencia":
                                titulo = "Solicitud de residencias";
                                break;
                            case "carta_presentacion":
                                titulo = "Carta de presentación";
                                break;
                            case "carta_aceptacion":
                                titulo = "Carta de aceptación";
                                break;
                            case "cronograma":
                                titulo = "Cronograma";
                                break;
                            case "formato_evaluacion":
                                titulo = "Formato de evaluación";
                                break;
                            case "formato_seguimiento":
                                titulo = "Formato de seguimiento";
                                break;
                            case "carta_termino":
                                titulo = "Carta de término";
                                break;
                            default:
                                // por si luego agregas otros trámites
                                titulo = idDoc;
                                break;
                        }

                        lista.add(new TramiteDocenteItem(idDoc, titulo, tipo));
                    }

                    if (lista.isEmpty()) {
                        rvTramites.setVisibility(View.GONE);
                        tvEmpty.setVisibility(View.VISIBLE);
                    } else {
                        rvTramites.setVisibility(View.VISIBLE);
                        tvEmpty.setVisibility(View.GONE);

                    TramitesDocenteAdapter adapter =
                            new TramitesDocenteAdapter(lista, usuarioRef, requireContext());
                    rvTramites.setAdapter(adapter);
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(getContext(),
                            "Error al cargar trámites: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });

        ImageButton btnCerrar = view.findViewById(R.id.btnCerrarTramitesDocente);
        btnCerrar.setOnClickListener(v ->
                        requireActivity().getSupportFragmentManager().popBackStack()
                // o con NavController:
                // NavHostFragment.findNavController(this).navigateUp()
        );

        return view;
    }
}
