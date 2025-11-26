package com.example.dymconk.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dymconk.R;
import com.example.dymconk.data.UserRepository;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.Timestamp; // ⬅️ IMPORTAR
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference; // ⬅️ IMPORTAR
import com.google.firebase.firestore.DocumentSnapshot; // ⬅️ IMPORTAR
import com.google.firebase.firestore.FirebaseFirestore; // ⬅️ IMPORTAR

import java.util.HashMap;
import java.util.Map;

/**
 * Activity para manejar la autenticación de usuarios con Firebase
 * ACTUALIZADO: Crea automáticamente el usuario en Firestore al entrar con Google.
 */
public class AuthActivity extends AppCompatActivity {

    private static final String TAG = "AuthActivity";
    private static final int RC_SIGN_IN = 9001;

    private UserRepository userRepository;
    private GoogleSignInClient mGoogleSignInClient;

    // Vistas
    private EditText etEmail, etPassword;
    private Button btnLogin;
    private LinearLayout btnGoogleSignIn;
    private TextView tvSignUp, tvForgotPassword;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);

        userRepository = new UserRepository();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        initViews();
        setupListeners();
    }

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser currentUser = userRepository.getCurrentUser();
        if (currentUser != null) {
            navigateToMainScreen();
        }
    }

    private void initViews() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        tvSignUp = findViewById(R.id.tvSignUp);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        progressBar = findViewById(R.id.progressBar);

        if (progressBar != null) {
            progressBar.setVisibility(View.GONE);
        }
    }

    private void setupListeners() {
        btnLogin.setOnClickListener(v -> attemptLogin());
        btnGoogleSignIn.setOnClickListener(v -> signInWithGoogle());
        tvSignUp.setOnClickListener(v -> navigateToSignUp());
        tvForgotPassword.setOnClickListener(v -> handleForgotPassword());
    }

    // --- LOGIN EMAIL/PASSWORD ---
    private void attemptLogin() {
        // ... (Tu lógica existente de validación, sin cambios) ...
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Completa los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        performFirebaseLogin(email, password);
    }

    private void performFirebaseLogin(String email, String password) {
        showLoading(true);
        userRepository.signIn(email, password)
                .addOnCompleteListener(this, task -> {
                    showLoading(false);
                    if (task.isSuccessful()) {
                        navigateToMainScreen();
                    } else {
                        Toast.makeText(AuthActivity.this, "Error al iniciar sesión.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- GOOGLE SIGN-IN ---

    private void signInWithGoogle() {
        showLoading(true); // Mostrar carga mientras se abre Google
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                firebaseAuthWithGoogle(account.getIdToken());
            } catch (ApiException e) {
                showLoading(false);
                Log.w(TAG, "Google sign in failed", e);
                Toast.makeText(this, "Falló Google Sign-In", Toast.LENGTH_SHORT).show();
            }
        } else {
            showLoading(false); // Si cancelan, quitar carga
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        userRepository.signInWithGoogleCredential(idToken)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = userRepository.getCurrentUser();

                        // AQUÍ ESTÁ EL CAMBIO CLAVE:
                        // No vamos directo al Main, primero verificamos/creamos la BD
                        checkAndSaveGoogleUser(user);

                    } else {
                        showLoading(false);
                        Toast.makeText(AuthActivity.this, "Error autenticación Firebase", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- MÉTODO NUEVO: Verificar y Guardar en Firestore ---
    private void checkAndSaveGoogleUser(FirebaseUser user) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference userRef = db.collection("users").document(user.getUid());

        userRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                // CASO 1: El usuario ya existe en la BD. ¡Perfecto!
                Toast.makeText(AuthActivity.this, "¡Bienvenido de nuevo " + user.getDisplayName() + "!", Toast.LENGTH_SHORT).show();
                navigateToMainScreen();
            } else {
                // CASO 2: Es la primera vez que entra. Crear documento.
                Map<String, Object> userData = new HashMap<>();
                userData.put("uid", user.getUid());
                userData.put("nombre", user.getDisplayName()); // Nombre de Google
                userData.put("email", user.getEmail());       // Email de Google
                userData.put("fechaCreacion", Timestamp.now());
                userData.put("role", "usuario");              // Rol por defecto

                userRef.set(userData)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(AuthActivity.this, "Cuenta creada exitosamente", Toast.LENGTH_SHORT).show();
                            navigateToMainScreen();
                        })
                        .addOnFailureListener(e -> {
                            showLoading(false);
                            Toast.makeText(AuthActivity.this, "Error al guardar datos: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        });
            }
        }).addOnFailureListener(e -> {
            showLoading(false);
            Toast.makeText(AuthActivity.this, "Error de conexión: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    // --- OTROS MÉTODOS (Sin cambios mayores) ---

    private void handleForgotPassword() {
        // ... (Tu código existente) ...
    }

    private void showLoading(boolean show) {
        if (show) {
            if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        } else {
            if (progressBar != null) progressBar.setVisibility(View.GONE);
        }
    }

    private void navigateToMainScreen() {
        showLoading(false);
        Intent intent = new Intent(AuthActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void navigateToSignUp() {
        Intent intent = new Intent(AuthActivity.this, RegistroUsuarioActivity.class);
        startActivity(intent);
    }
}