package com.example.proyectoresidencia;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.File;

public class MainActivity2 extends AppCompatActivity {

    private ImageView imageView;
    private Uri fotoUri;
    private ActivityResultLauncher<Intent> galeriaLauncher;
    private ActivityResultLauncher<Uri> camaraLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main2);

        setupNavegacion();

        // Botón hamburguesa
        ImageView btnMenu = findViewById(R.id.btnMenu);
        DrawerLayout drawerLayout = findViewById(R.id.drawer_layout);

        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        // Permiso de cámara
        if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.CAMERA}, 100);
        }

        // Inicializar launchers
        galeriaLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) {
                            imageView.setImageURI(uri);
                            subirImagenAFirebase(uri);
                        }
                    }
                });

        camaraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                result -> {
                    if (result) {
                        imageView.setImageURI(fotoUri);
                        subirImagenAFirebase(fotoUri);
                    }
                });

        // Cargar datos en header del nav
        NavigationView navigationView = findViewById(R.id.nav_view);
        imageView = navigationView.getHeaderView(0).findViewById(R.id.imageView);
        View headerView = navigationView.getHeaderView(0);
        cargarDatosNavHeader(headerView);

        navigationView.setNavigationItemSelectedListener(item -> {
            if (item.getItemId() == R.id.page_CerrarSsion) {
                cerrarSesion();
                drawerLayout.closeDrawer(GravityCompat.START);
                return true;
            }
            if (item.getItemId() == R.id.page_Solicitudes) {
                NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_hostfragment);
                if (navHostFragment != null) {
                    navHostFragment.getNavController().navigate(R.id.fragment_SolicitudesDocente);
                }
                drawerLayout.closeDrawer(GravityCompat.START);
                return true;
            }
            return false;
        });
    }
    private void setupNavegacion() {
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);
        NavigationView navigationView = findViewById(R.id.nav_view);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager().
                findFragmentById(R.id.nav_hostfragment);

        if (navHostFragment != null) {
            NavigationUI.setupWithNavController(bottomNavigationView, navHostFragment.getNavController());
            NavigationUI.setupWithNavController(navigationView, navHostFragment.getNavController());
        }
    }
    private void cargarDatosNavHeader(View headerView) {
        TextView textUsuario = headerView.findViewById(R.id.textUsuario);
        TextView textRol = headerView.findViewById(R.id.textRol); // Asegura que tengas este TextView
        ImageView btnEditarImagen = headerView.findViewById(R.id.btnEditarImagen);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        PrefManager pref = new PrefManager(this);
        String correo = pref.obtenerSesionActiva();

        if (correo == null) {
            textUsuario.setText("Sin sesión");
            textRol.setText("Docente");
            imageView.setImageResource(R.mipmap.ic_launcher_round);
            return;
        }

        db.collection("docente")
                .whereEqualTo("usuario", correo)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        String usuario = snapshot.getDocuments().get(0).getString("nombre");
                        String fotoUrl = snapshot.getDocuments().get(0).getString("foto");

                        textUsuario.setText(usuario != null ? usuario : "Docente");
                        textRol.setText("Docente");

                        if (fotoUrl != null && !fotoUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(fotoUrl)
                                    .placeholder(R.mipmap.ic_launcher_round)
                                    .into(imageView);
                        } else {
                            imageView.setImageResource(R.mipmap.ic_launcher_round);
                        }
                    } else {
                        textUsuario.setText("No encontrado");
                        textRol.setText("Docente");
                        imageView.setImageResource(R.mipmap.ic_launcher_round);
                    }

                    btnEditarImagen.setOnClickListener(v -> mostrarOpcionesFoto());
                    imageView.setOnClickListener(v -> mostrarOpcionesFoto());
                })
                .addOnFailureListener(e -> {
                    textUsuario.setText("Error");
                    textRol.setText("Docente");
                    imageView.setImageResource(R.mipmap.ic_launcher_round);
                });
    }
    private void mostrarOpcionesFoto() {
        String[] opciones = {"Seleccionar de galería", "Tomar una foto"};

        new AlertDialog.Builder(this)
                .setTitle("Cambiar foto de perfil")
                .setItems(opciones, (dialog, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(Intent.ACTION_PICK);
                        intent.setType("image/*");
                        galeriaLauncher.launch(intent);
                    } else {
                        File foto = new File(getExternalFilesDir(null), "foto_perfil.jpg");

                        fotoUri = FileProvider.getUriForFile(
                                this,
                                getPackageName() + ".provider",
                                foto
                        );

                        camaraLauncher.launch(fotoUri);
                    }
                })
                .show();
    }
    private void subirImagenAFirebase(Uri uriImagen) {
        PrefManager pref = new PrefManager(this);
        String correo = pref.obtenerSesionActiva();

        if (correo == null) return;

        String nombreArchivo = "perfil_" + System.currentTimeMillis() + ".jpg";
        StorageReference storageRef = FirebaseStorage.getInstance().getReference("fotos_perfil/" + nombreArchivo);

        storageRef.putFile(uriImagen)
                .addOnSuccessListener(taskSnapshot ->
                        storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                            String urlDescargada = uri.toString();

                            FirebaseFirestore db = FirebaseFirestore.getInstance();
                            db.collection("docente")
                                    .whereEqualTo("usuario", correo)
                                    .get()
                                    .addOnSuccessListener(snapshot -> {
                                        if (!snapshot.isEmpty()) {
                                            DocumentReference docRef = snapshot.getDocuments().get(0).getReference();
                                            docRef.update("foto", urlDescargada);
                                        }
                                    });

                            Toast.makeText(this, "Foto actualizada correctamente", Toast.LENGTH_SHORT).show();
                        }))
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al subir imagen: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
    private void cerrarSesion() {
        PrefManager prefManager = new PrefManager(this);
        prefManager.cerrarSesion();

        Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, SesionActivity.class));
        finish();
    }
}
