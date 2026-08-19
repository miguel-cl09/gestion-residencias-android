package com.example.proyectoresidencia;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import androidx.fragment.app.Fragment;

import com.google.firebase.firestore.FirebaseFirestore;

public class DocenteLoginFragment extends Fragment {

    private EditText signupEmail, signupPassword;
    private Button signupButton;
    private FirebaseFirestore db;

    public DocenteLoginFragment() {}

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_docente_login, container, false);

        signupEmail = view.findViewById(R.id.signup_email);
        signupPassword = view.findViewById(R.id.signup_password);
        signupButton = view.findViewById(R.id.signup_button);

        db = FirebaseFirestore.getInstance();

        signupButton.setOnClickListener(v -> {
            String email = signupEmail.getText().toString().trim();
            String password = signupPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(getContext(), "Llene todos los campos", Toast.LENGTH_SHORT).show();
                return;
            }

            db.collection("docente")
                    .whereEqualTo("usuario", email)
                    .whereEqualTo("contraseña", password)
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        if (!querySnapshot.isEmpty()) {
                            String rol = querySnapshot.getDocuments().get(0).getString("rol");
                            if (rol != null && rol.equalsIgnoreCase("Docente")) {
                                // Guardar sesión
                                PrefManager prefManager = new PrefManager(requireContext());
                                prefManager.guardarSesionActiva(email);
                                prefManager.guardarRol("Docente");

                                Toast.makeText(getContext(), "Inicio de sesión exitoso", Toast.LENGTH_SHORT).show();
                                startActivity(new Intent(getActivity(), MainActivity2.class));
                                requireActivity().finish();
                            } else {
                                Toast.makeText(getContext(), "Solo los docentes pueden iniciar sesión", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(getContext(), "Usuario o contraseña incorrectos", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> Toast.makeText(getContext(), "Error al verificar credenciales", Toast.LENGTH_SHORT).show());
        });

        ImageView togglePasswordView = view.findViewById(R.id.iv_toggle_password_signup);
        final boolean[] isPasswordVisible = {false};

        togglePasswordView.setOnClickListener(v -> {
            if (isPasswordVisible[0]) {
                signupPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                togglePasswordView.setImageResource(R.drawable.baseline_visibility_off_24);
            } else {
                signupPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                togglePasswordView.setImageResource(R.drawable.baseline_visibility_24);
            }
            signupPassword.setSelection(signupPassword.getText().length());
            isPasswordVisible[0] = !isPasswordVisible[0];
        });

        return view;
    }
}
