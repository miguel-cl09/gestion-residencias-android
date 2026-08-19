package com.example.proyectoresidencia;

import static androidx.core.content.ContentProviderCompat.requireContext;

import static java.security.AccessController.getContext;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.content.FileProvider;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.bumptech.glide.Glide;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.itextpdf.text.Element;
import com.itextpdf.text.Image;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfContentByte;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PdfStamper;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URL;


public class MainActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private ActivityResultLauncher<Intent> galeriaLauncher;
    private ActivityResultLauncher<Uri> camaraLauncher;
    private Uri fotoUri;
    private ImageView imageView;
    private NavHostFragment navHostFragment;
    private ListenerRegistration calendarioListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        FirebaseApp.initializeApp(this);
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        //Dar permisos de camara
        if (checkSelfPermission(android.Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.CAMERA}, 100);
        }

        // Launchers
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

        //Abrir fragmento de calendario en DOCUMENTOS
        setupNavegacion();
        String abrir = getIntent().getStringExtra("abrir_fragmento");

        if ("documentos".equals(abrir)) {
            NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                    .findFragmentById(R.id.nav_hostfragment);
            if (navHostFragment != null) {
                NavController navController = navHostFragment.getNavController();

                Bundle args = new Bundle();
                args.putString("mostrar", "documentos");
                navController.navigate(R.id.page_calendario, args);
            }
        }

        ImageView btnMenu = findViewById(R.id.btnMenu);
        DrawerLayout drawerLayout = findViewById(R.id.drawer_layout);

        btnMenu.setOnClickListener(v -> {
            drawerLayout.openDrawer(GravityCompat.START);
        });

        // Cargar datos del usuario en el header del NavigationView
        NavigationView navigationView = findViewById(R.id.nav_view);
        View headerView = navigationView.getHeaderView(0);
        cargarDatosNavHeader(headerView);

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            NavController navController = navHostFragment.getNavController();

            // Cerrar sesión
            if (id == R.id.page_CerrarSsion) {
                cerrarSesion();
                drawerLayout.closeDrawer(GravityCompat.START);
                return true;
            }

            // Generar PDF
            if (id == R.id.page_pdf) {
                generarYVisualizarPDF();
                drawerLayout.closeDrawer(GravityCompat.START);
                return true;
            }

            // ✅ Caso especial: Estado de mi residencia
            if (id == R.id.nav_estado) {
                // Intentamos regresar a ese fragment si ya está en el back stack
                boolean pudoHacerPop = navController.popBackStack(R.id.nav_estado, false);

                // Si no estaba, navegamos normal
                if (!pudoHacerPop) {
                    navController.navigate(R.id.nav_estado);
                }

                drawerLayout.closeDrawer(GravityCompat.START);
                return true;
            }

            // (Opcional: puedes hacer lo mismo para nav_perfil o nav_contacto si ves comportamientos raros)

            // Resto de opciones: navegación automática normal
            boolean handled = NavigationUI.onNavDestinationSelected(item, navController);

            if (handled) {
                drawerLayout.closeDrawer(GravityCompat.START);
                return true;
            }
            return handled;
        });


    }
    private void cerrarSesion() {
        PrefManager prefManager = new PrefManager(this);
        prefManager.cerrarSesion();

        FirebaseAuth.getInstance().signOut();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        GoogleSignInClient googleSignInClient = GoogleSignIn.getClient(this, gso);

        googleSignInClient.revokeAccess().addOnCompleteListener(task -> {
            googleSignInClient.signOut().addOnCompleteListener(task2 -> {
                Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, SesionActivity.class));
                finish();
            });
        });
    }
    private void generarYVisualizarPDF(){
        PrefManager prefManager = new PrefManager(this);
        String nombreUsuario = prefManager.obtenerSesionActiva();

        if (nombreUsuario == null) {
            Toast.makeText(this, "Sesión no activa", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("usuario").whereEqualTo("usuario", nombreUsuario).get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        DocumentReference userRef = querySnapshot.getDocuments().get(0).getReference();
                        String fotoUrl = querySnapshot.getDocuments().get(0).getString("foto");

                        Task<DocumentSnapshot> personalTask = userRef.collection("perfil").document("informacion_personal").get();
                        Task<DocumentSnapshot> contactoTask = userRef.collection("perfil").document("datos_contacto").get();

                        Tasks.whenAllSuccess(personalTask, contactoTask).addOnSuccessListener(results -> {
                            DocumentSnapshot personal = (DocumentSnapshot) results.get(0);
                            DocumentSnapshot contacto = (DocumentSnapshot) results.get(1);

                            if (!personal.exists() || !contacto.exists()) {
                                Toast.makeText(this, "Faltan datos para generar el PDF", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            new Thread(() -> {
                                try {
                                    // Descargar imagen desde URL
                                    Bitmap bitmap = null;
                                    if (fotoUrl != null && !fotoUrl.isEmpty()) {
                                        InputStream input = new URL(fotoUrl).openStream();
                                        bitmap = BitmapFactory.decodeStream(input);
                                    }

                                    File outputFile = new File(this.getExternalFilesDir(null), "ContactoAlumno.pdf");
                                    InputStream is = this.getAssets().open("Organizador de Información de contacto alumnos morado simple (1).pdf");
                                    PdfReader reader = new PdfReader(is);
                                    PdfStamper stamper = new PdfStamper(reader, new FileOutputStream(outputFile));
                                    PdfContentByte canvas = stamper.getOverContent(1);
                                    BaseFont font = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);

                                    // Dibujar foto
                                    if (bitmap != null) {
                                        ByteArrayOutputStream stream = new ByteArrayOutputStream();
                                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
                                        Image img = Image.getInstance(stream.toByteArray());
                                        img.setAbsolutePosition(80f, 506f); // Posición personalizada
                                        img.scaleAbsolute(157f, 156f); // Tamaño personalizado
                                        canvas.addImage(img);
                                    }

                                    canvas.setFontAndSize(font, 12);
                                    canvas.beginText();

                                    // INFORMACIÓN PERSONAL
                                    canvas.showTextAligned(Element.ALIGN_LEFT, personal.getString("nombre"), 290f, 628f, 0);

                                    // SEXO
                                    String sexo = personal.getString("sexo");
                                    switch (sexo) {
                                        case "Masculino":
                                            canvas.showTextAligned(Element.ALIGN_LEFT, sexo, 290f, 572f, 0);
                                            break;
                                        case "Femenino":
                                            canvas.showTextAligned(Element.ALIGN_LEFT, sexo, 290f, 572f, 0);
                                            break;
                                        default:
                                            canvas.showTextAligned(Element.ALIGN_LEFT, "", 290f, 572f, 0);
                                            break;
                                    }

                                    canvas.showTextAligned(Element.ALIGN_LEFT, personal.getString("numeroControl"), 424f, 572f, 0);

                                    // CARRERA
                                    String carrera = personal.getString("carrera");
                                    switch (carrera) {
                                        case "Ingeniería en Sistemas Computacionales":
                                        case "Ingeniería en Gestión Empresarial":
                                        case "Ingeniería Informática":
                                        case "Contador Público":
                                            canvas.showTextAligned(Element.ALIGN_LEFT, carrera, 290f, 515f, 0);
                                            break;
                                        default:
                                            canvas.showTextAligned(Element.ALIGN_LEFT, "", 290f, 515f, 0);
                                            break;
                                    }

                                    canvas.showTextAligned(Element.ALIGN_LEFT, personal.getString("curp"), 60f, 442f, 0);
                                    canvas.showTextAligned(Element.ALIGN_LEFT, personal.getString("fechaNacimiento"), 60f, 380f, 0);
                                    canvas.showTextAligned(Element.ALIGN_LEFT, personal.getString("condicionesMedicas"), 290f, 330f, 0);

                                    // INFORMACIÓN DE CONTACTO
                                    canvas.showTextAligned(Element.ALIGN_LEFT, contacto.getString("email"), 297f, 400f, 0);
                                    canvas.showTextAligned(Element.ALIGN_LEFT, contacto.getString("telefono"), 297, 458f, 0);

                                    // CONTACTO DE EMERGENCIA
                                    canvas.showTextAligned(Element.ALIGN_LEFT, contacto.getString("nombreEmergencia"), 60f, 152f, 0);
                                    canvas.showTextAligned(Element.ALIGN_LEFT, contacto.getString("telefonoEmergencia"), 360f, 152f, 0);

                                    canvas.endText();
                                    stamper.close();
                                    reader.close();

                                    Uri uri = FileProvider.getUriForFile(this,
                                            this.getPackageName() + ".provider", outputFile);

                                    Intent intent = new Intent(Intent.ACTION_VIEW);
                                    intent.setDataAndType(uri, "application/pdf");
                                    intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NO_HISTORY);
                                    this.runOnUiThread(() ->
                                            startActivity(Intent.createChooser(intent, "Abrir PDF con")));

                                } catch (Exception e) {
                                    e.printStackTrace();
                                    this.runOnUiThread(() ->
                                            Toast.makeText(this, "Error generando PDF", Toast.LENGTH_SHORT).show());
                                }
                            }).start();
                        });
                    }
                }).addOnFailureListener(e ->
                        Toast.makeText(this, "Error al buscar datos", Toast.LENGTH_SHORT).show()
                );
    }
    private void cargarDatosNavHeader(View headerView) {
        TextView textUsuario = headerView.findViewById(R.id.textUsuario);
        this.imageView = headerView.findViewById(R.id.imageView);

        ImageView btnEditarImagen = headerView.findViewById(R.id.btnEditarImagen);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        FirebaseAuth auth = FirebaseAuth.getInstance();
        String uid = null;
        String correo = null;

        if (auth.getCurrentUser() != null) {
            // Usuario con Google
            uid = auth.getCurrentUser().getUid();
            correo = auth.getCurrentUser().getEmail();
        } else {
            // Usuario normal: recuperar correo desde PrefManager
            PrefManager pref = new PrefManager(this);
            correo = pref.obtenerSesionActiva();
        }

        if (correo == null) {
            textUsuario.setText("Sin sesión");
            imageView.setImageResource(R.mipmap.ic_launcher_round);
            return;
        }

        // Buscar documento donde usuario == correo
        db.collection("usuario")
                .whereEqualTo("usuario", correo)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.isEmpty()) {
                        String nombre = snapshot.getDocuments().get(0).getString("usuario");
                        String fotoUrl = snapshot.getDocuments().get(0).getString("foto");

                        textUsuario.setText(nombre != null ? nombre : "Usuario");

                        if (fotoUrl != null && !fotoUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(fotoUrl)
                                    .placeholder(R.mipmap.ic_launcher_round)
                                    .error(R.mipmap.ic_launcher_round)
                                    .into(imageView);
                        } else {
                            imageView.setImageResource(R.mipmap.ic_launcher_round);
                        }
                    } else {
                        textUsuario.setText("No encontrado");
                        imageView.setImageResource(R.mipmap.ic_launcher_round);
                    }
                    // Siempre asignar la acción de clic
                    btnEditarImagen.setOnClickListener(v -> mostrarOpcionesFoto());
                    imageView.setOnClickListener(v -> mostrarOpcionesFoto());
                })
                .addOnFailureListener(e -> {
                    textUsuario.setText("Error");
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
        String uid;
        String correo;

        if (auth.getCurrentUser() != null) {
            uid = auth.getCurrentUser().getUid();
            correo = auth.getCurrentUser().getEmail();
        } else {
            PrefManager pref = new PrefManager(this);
            correo = pref.obtenerSesionActiva();
            uid = null;
        }

        if (correo == null) return;

        String nombreArchivo = "perfil_" + System.currentTimeMillis() + ".jpg";
        StorageReference storageRef = FirebaseStorage.getInstance().getReference("fotos_perfil/" + nombreArchivo);

        storageRef.putFile(uriImagen)
                .addOnSuccessListener(taskSnapshot ->
                        storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                            String urlDescargada = uri.toString();

                            if (uid != null) {
                                // Buscar el documento donde el campo "usuario" coincide con el correo
                                db.collection("usuario")
                                        .whereEqualTo("usuario", correo)
                                        .get()
                                        .addOnSuccessListener(snapshot -> {
                                            if (!snapshot.isEmpty()) {
                                                DocumentReference docRef = snapshot.getDocuments().get(0).getReference();
                                                docRef.update("foto", urlDescargada);
                                            }
                                        });
                            } else {
                                db.collection("usuario")
                                        .whereEqualTo("usuario", correo)
                                        .get()
                                        .addOnSuccessListener(snapshot -> {
                                            if (!snapshot.isEmpty()) {
                                                DocumentReference docRef = snapshot.getDocuments().get(0).getReference();
                                                docRef.update("foto", urlDescargada);
                                            }
                                        });
                            }

                            Toast.makeText(this, "Foto actualizada correctamente", Toast.LENGTH_SHORT).show();
                        }))
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al subir imagen: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void setupNavegacion() {
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);
        NavigationView navigationView = findViewById(R.id.nav_view);

        navHostFragment = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_hostfragment);

        if (navHostFragment != null) {
            NavigationUI.setupWithNavController(bottomNavigationView, navHostFragment.getNavController());
            NavigationUI.setupWithNavController(navigationView, navHostFragment.getNavController());
        }
    }
}