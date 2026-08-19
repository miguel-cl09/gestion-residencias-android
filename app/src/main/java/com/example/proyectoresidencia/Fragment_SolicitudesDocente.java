package com.example.proyectoresidencia;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.List;

public class Fragment_SolicitudesDocente extends Fragment {
    private RecyclerView recyclerView;
    private SolicitudAdapter adapter;
    private List<Solicitud> listaSolicitudes = new ArrayList<>();
    private FirebaseFirestore db;
    private String correoDocente;

    private TextView tvEmpty;

    public Fragment_SolicitudesDocente() {}

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_solicitudes_docente, container, false);

        recyclerView = view.findViewById(R.id.recyclerViewSolicitudes);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new SolicitudAdapter(listaSolicitudes, getContext());
        recyclerView.setAdapter(adapter);
        tvEmpty = view.findViewById(R.id.tvEmptySolicitudes);

        db = FirebaseFirestore.getInstance();
        PrefManager pref = new PrefManager(requireContext());
        correoDocente = pref.obtenerSesionActiva();

        cargarSolicitudes();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        //AQUÍ va la X
        ImageButton btnCerrar = view.findViewById(R.id.btnCerrarSolicitudes);

        btnCerrar.setOnClickListener(v -> {
            NavController navController =
                    NavHostFragment.findNavController(Fragment_SolicitudesDocente.this);

            // Si quieres volver a la pantalla anterior:
            navController.popBackStack();

            // Si prefieres que SIEMPRE vaya a la lista de alumnos del docente:
            // navController.navigate(R.id.nav_docente_lista);
        });

        // Aquí sigues con la carga de datos de Firestore (si la tienes aparte)
    }

    private void cargarSolicitudes() {
        db.collection("docente")
                .whereEqualTo("usuario", correoDocente)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        String idDocente = snapshot.getDocuments().get(0).getId();

                        db.collection("docente").document(idDocente)
                                .collection("solicitudes")
                                .get()
                                .addOnSuccessListener(snapshots -> {
                                    listaSolicitudes.clear();
                                    for (DocumentSnapshot doc : snapshots) {
                                        Solicitud solicitud = doc.toObject(Solicitud.class);
                                        if (solicitud != null) {
                                            String uid = doc.getString("uid");
                                            solicitud.setUid(uid); // UID correcto desde campo
                                            listaSolicitudes.add(solicitud);
                                        }
                                    }
                                    adapter.notifyDataSetChanged();

                                    if (listaSolicitudes.isEmpty()) {
                                        tvEmpty.setVisibility(View.VISIBLE);
                                        recyclerView.setVisibility(View.GONE);
                                    } else {
                                        tvEmpty.setVisibility(View.GONE);
                                        recyclerView.setVisibility(View.VISIBLE);
                                    }
                                });
                    }
                });
    }
}
