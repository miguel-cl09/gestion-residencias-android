package com.example.proyectoresidencia;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.gms.auth.api.signin.*;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.*;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class EstudianteLoginFragment extends Fragment {

    private EditText loginEmail, loginPassword;
    private Button loginButton;
    private TextView googleLogin;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private GoogleSignInClient mGoogleSignInClient;
    private static final int RC_SIGN_IN = 123;

    public EstudianteLoginFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_login_estudiante, container, false);

        loginEmail = view.findViewById(R.id.login_email);
        loginPassword = view.findViewById(R.id.login_password);
        loginButton = view.findViewById(R.id.login_button);
        googleLogin = view.findViewById(R.id.sesionGoogle);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        TextView registrarse = view.findViewById(R.id.registrarse);
        registrarse.setOnClickListener(v -> {
            FragmentTransaction transaction = getActivity().getSupportFragmentManager().beginTransaction();
            transaction.replace(R.id.fragment_container, new RegistroEstudianteFragment());
            transaction.addToBackStack(null); // Esto permite volver al fragmento anterior
            transaction.commit();
        });


        // Lógica de login manual (Firestore)
        loginButton.setOnClickListener(v -> {
            String email = loginEmail.getText().toString().trim();
            String password = loginPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(getContext(), "Llene todos los campos", Toast.LENGTH_SHORT).show();
                return;
            }

            db.collection("usuario")
                    .whereEqualTo("usuario", email)
                    .whereEqualTo("contraseña", password)
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        if (!querySnapshot.isEmpty()) {
                            DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                            String rol = doc.getString("rol");
                            String estado = doc.getString("estado");
                            String motivoRechazo = doc.getString("motivoRechazo");

                            if (rol != null && rol.equalsIgnoreCase("Estudiante")) {
                                if (estado != null && estado.equalsIgnoreCase("Aceptado")) {

                                    //Guardar sesión con PrefManager
                                    PrefManager prefManager = new PrefManager(requireContext());
                                    prefManager.guardarSesionActiva(email);
                                    prefManager.guardarRol("Estudiante");

                                    Toast.makeText(getContext(), "Inicio de sesión exitoso", Toast.LENGTH_SHORT).show();
                                    startActivity(new Intent(getActivity(), MainActivity.class));
                                    requireActivity().finish();

                                } else if (estado != null && estado.equalsIgnoreCase("Rechazado")) {

                                    // Mensaje fijo cuando fue rechazado
                                    String mensaje = (motivoRechazo != null && !motivoRechazo.isEmpty())
                                            ? motivoRechazo
                                            : "Tu registro fue rechazado. Corrige tus datos e inténtalo de nuevo.";

                                    new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                            .setTitle("Registro rechazado")
                                            .setMessage(mensaje)
                                            .setPositiveButton("Entendido", null)
                                            .show();

                                } else {
                                    //Cualquier otro estado (Pendiente / null)
                                    Toast.makeText(getContext(), "Tu cuenta aún no ha sido aceptada", Toast.LENGTH_LONG).show();
                                }
                            } else {
                                Toast.makeText(getContext(), "Solo los estudiantes pueden iniciar sesión", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(getContext(), "Usuario o contraseña incorrectos", Toast.LENGTH_SHORT).show();
                        }
                    })

                    .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al verificar credenciales", Toast.LENGTH_SHORT).show());
        });

        // Configurar Google Sign-In
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        mGoogleSignInClient = GoogleSignIn.getClient(requireActivity(), gso);

        googleLogin.setOnClickListener(v -> {
            Intent signInIntent = mGoogleSignInClient.getSignInIntent();
            startActivityForResult(signInIntent, RC_SIGN_IN);
        });

        // Ver o ocultar contraseña
        ImageView togglePasswordView = view.findViewById(R.id.iv_toggle_password);
        boolean[] isPasswordVisible = {false};

        togglePasswordView.setOnClickListener(v -> {
            if (isPasswordVisible[0]) {
                loginPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                togglePasswordView.setImageResource(R.drawable.baseline_visibility_off_24);
            } else {
                loginPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                togglePasswordView.setImageResource(R.drawable.baseline_visibility_24);
            }
            loginPassword.setSelection(loginPassword.getText().length());
            isPasswordVisible[0] = !isPasswordVisible[0];
        });
        return view;
    }

    // Resultado del inicio con Google
    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                firebaseAuthWithGoogle(account.getIdToken());
            } catch (ApiException e) {
                Toast.makeText(getContext(), "Error al iniciar con Google", Toast.LENGTH_SHORT).show();
            }
        }
    }
    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(requireActivity(), task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();

                        // Guardar sesión
                        PrefManager prefManager = new PrefManager(requireContext());
                        prefManager.guardarSesionActiva(user.getEmail());
                        prefManager.guardarRol("Estudiante");

                        // Verificar si ya existe en Firestore
                        db.collection("usuario")
                                .whereEqualTo("usuario", user.getEmail())
                                .get()
                                .addOnSuccessListener(snapshot -> {
                                    if (snapshot.isEmpty()) {
                                        // Crear documento
                                        Map<String, Object> datos = new HashMap<>();
                                        datos.put("usuario", user.getEmail());
                                        datos.put("nombre", user.getDisplayName());
                                        datos.put("foto", user.getPhotoUrl() != null ? user.getPhotoUrl().toString() : null);
                                        datos.put("rol", "Estudiante");

                                        db.collection("usuario")
                                                .document(user.getUid())
                                                .set(datos)
                                                .addOnSuccessListener(aVoid -> {
                                                    Toast.makeText(getContext(), "Bienvenido " + user.getEmail(), Toast.LENGTH_SHORT).show();
                                                    startActivity(new Intent(getActivity(), MainActivity.class));
                                                    requireActivity().finish();
                                                })
                                                .addOnFailureListener(e -> {
                                                    Toast.makeText(getContext(), "Error al registrar usuario", Toast.LENGTH_SHORT).show();
                                                });
                                    } else {
                                        // Ya existe, verificar rol
                                        String rol = snapshot.getDocuments().get(0).getString("rol");
                                        if (rol != null && rol.equalsIgnoreCase("Estudiante")) {
                                            Toast.makeText(getContext(), "Bienvenido " + user.getEmail(), Toast.LENGTH_SHORT).show();
                                            startActivity(new Intent(getActivity(), MainActivity.class));
                                            requireActivity().finish();
                                        } else {
                                            Toast.makeText(getContext(), "Solo los estudiantes pueden iniciar sesión", Toast.LENGTH_SHORT).show();
                                            mAuth.signOut(); // Cerrar sesión en Firebase
                                        }

                                    }
                                });
                    } else {
                        Toast.makeText(getContext(), "Error con Firebase Auth", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}