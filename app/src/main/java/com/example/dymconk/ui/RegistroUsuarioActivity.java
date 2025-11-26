package com.example.dymconk.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dymconk.R;
import com.example.dymconk.data.UserRepository; // ⬅️ CAMBIO CLAVE: Repositorio
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

/**
 * Activity para registrar nuevos usuarios con Firebase Authentication y Firestore
 * Utiliza UserRepository para la lógica de negocio.
 */
public class RegistroUsuarioActivity extends AppCompatActivity {

    // ⬅️ CAMBIO: Usamos Repositorio, eliminamos las instancias directas de Firebase
    private UserRepository userRepository;

    // Vistas
    private EditText etNombre, etEmail, etEdad, etPassword;
    private Button btnRegistrar;
    private TextView tvGoToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro_usuario);

        // ⬅️ CAMBIO: Inicializar el Repositorio
        userRepository = new UserRepository();

        initViews();
        setupListeners();
    }

    private void initViews() {
        etNombre = findViewById(R.id.etNombreRegistro);
        etEmail = findViewById(R.id.etEmailRegistro);
        etEdad = findViewById(R.id.etEdadRegistro);
        etPassword = findViewById(R.id.etPasswordRegistro);
        btnRegistrar = findViewById(R.id.btnRegistrarUsuario);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);
    }

    private void setupListeners() {
        btnRegistrar.setOnClickListener(v -> attemptRegistration());
        tvGoToLogin.setOnClickListener(v -> finish());
    }

    // --- VALIDACIÓN Y REGISTRO ---

    private void attemptRegistration() {
        clearErrors();

        String nombre = etNombre.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String edadStr = etEdad.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        boolean cancel = false;
        View focusView = null;

        // Validación de Contraseña
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("La contraseña es obligatoria.");
            focusView = etPassword;
            cancel = true;
        } else if (!isPasswordSecure(password)) {
            etPassword.setError("Contraseña insegura. Mínimo 8 caracteres, incluyendo letras y números.");
            focusView = etPassword;
            cancel = true;
        }

        // Validación de Edad
        int edad = 0;
        if (TextUtils.isEmpty(edadStr)) {
            etEdad.setError("La edad es obligatoria.");
            focusView = etEdad;
            cancel = true;
        } else {
            try {
                edad = Integer.parseInt(edadStr);
                if (edad < 10 || edad > 100) {
                    etEdad.setError("La edad debe estar entre 10 y 100 años.");
                    focusView = etEdad;
                    cancel = true;
                }
            } catch (NumberFormatException e) {
                etEdad.setError("Formato de edad inválido.");
                focusView = etEdad;
                cancel = true;
            }
        }

        // Validación de Email
        if (TextUtils.isEmpty(email)) {
            etEmail.setError("El correo electrónico es obligatorio.");
            focusView = etEmail;
            cancel = true;
        } else if (!isEmailValid(email)) {
            etEmail.setError("Por favor, introduce un formato de correo válido.");
            focusView = etEmail;
            cancel = true;
        }

        // Validación de Nombre
        if (TextUtils.isEmpty(nombre)) {
            etNombre.setError("El nombre es obligatorio.");
            focusView = etNombre;
            cancel = true;
        } else if (nombre.length() < 3) {
            etNombre.setError("El nombre debe tener al menos 3 caracteres.");
            focusView = etNombre;
            cancel = true;
        }

        if (cancel) {
            if (focusView != null) {
                focusView.requestFocus();
            }
        } else {
            // Proceder con el registro
            performFirebaseRegistration(nombre, email, edad, password);
        }
    }

    // --- FIREBASE REGISTRATION (Usando Repositorio) ---

    private void performFirebaseRegistration(String nombre, String email, int edad, String password) {
        // Deshabilitar botón mientras procesa
        btnRegistrar.setEnabled(false);
        btnRegistrar.setText("Registrando...");

        // ⬅️ CAMBIO CLAVE: Llamada al método encapsulado en el Repositorio
        userRepository.registerUser(nombre, email, edad, password)
                .addOnCompleteListener(task -> {
                    btnRegistrar.setEnabled(true);
                    btnRegistrar.setText("Registrar");

                    if (task.isSuccessful()) {
                        Toast.makeText(RegistroUsuarioActivity.this,
                                "¡Registro exitoso! Bienvenido, " + nombre,
                                Toast.LENGTH_LONG).show();
                        navigateToMainScreen();
                    } else {
                        // Manejo centralizado de errores de Auth
                        String errorMessage = getFriendlyErrorMessage(task.getException());
                        Toast.makeText(RegistroUsuarioActivity.this,
                                errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // --- MÉTODOS DE UTILIDAD ---

    private String getFriendlyErrorMessage(Exception e) {
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "Este correo ya está registrado.";
        } else if (e instanceof FirebaseAuthWeakPasswordException) {
            return "La contraseña es muy débil.";
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return "El formato de correo es inválido.";
        } else if (e != null && e.getMessage() != null && e.getMessage().contains("network")) {
            return "Error de conexión. Verifica tu internet.";
        }
        return "Error al registrar usuario.";
    }

    private void clearErrors() {
        etNombre.setError(null);
        etEmail.setError(null);
        etEdad.setError(null);
        etPassword.setError(null);
    }

    private boolean isEmailValid(String email) {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    private boolean isPasswordSecure(String password) {
        // Mantenemos la validación: mínimo 8 caracteres, letra y número.
        if (password.length() < 8) return false;
        return password.matches("^(?=.*[a-zA-Z])(?=.*[0-9]).+$");
    }

    // --- NAVEGACIÓN ---

    private void navigateToMainScreen() {
        Intent intent = new Intent(RegistroUsuarioActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}