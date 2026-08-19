package com.example.proyectoresidencia;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class SeguimientoFragment extends Fragment {

    private RecyclerView recyclerView;
    private SeguimientoAlumnoAdapter adapter;
    private List<SeguimientoItem> lista = new ArrayList<>();
    private TextView tvEmpty;

    public SeguimientoFragment() {}

    public static SeguimientoFragment newInstance(String p1, String p2) {
        return new SeguimientoFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_seguimiento, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recyclerSeguimientoAlumno);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new SeguimientoAlumnoAdapter(lista, requireContext());
        recyclerView.setAdapter(adapter);

        tvEmpty = view.findViewById(R.id.tvEmptySeguimientoAlumno);

        cargarSeguimientoAlumno();
    }

    private void cargarSeguimientoAlumno() {
        PrefManager pref = new PrefManager(requireContext());
        String usuario = pref.obtenerSesionActiva();

        if (usuario == null) {
            Toast.makeText(requireContext(), "No hay sesión activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario")
                .whereEqualTo("usuario", usuario)
                .get()
                .addOnSuccessListener(q -> {
                    if (q.isEmpty()) return;

                    String uid = q.getDocuments().get(0).getId();

                    db.collection("usuario")
                            .document(uid)
                            .collection("seguimiento")
                            .orderBy("numero")
                            .addSnapshotListener((snap, e) -> {
                                if (e != null || snap == null) return;

                                lista.clear();
                                for (DocumentSnapshot doc : snap.getDocuments()) {
                                    SeguimientoItem item = doc.toObject(SeguimientoItem.class);
                                    if (item != null) {
                                        item.setId(doc.getId());
                                        lista.add(item);
                                    }
                                }

                                adapter.notifyDataSetChanged();

                                if (lista.isEmpty()) {
                                    tvEmpty.setVisibility(View.VISIBLE);
                                    recyclerView.setVisibility(View.GONE);
                                } else {
                                    tvEmpty.setVisibility(View.GONE);
                                    recyclerView.setVisibility(View.VISIBLE);
                                }
                            });
                })
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(),
                                "Error al cargar seguimiento", Toast.LENGTH_SHORT).show()
                );
    }
}
