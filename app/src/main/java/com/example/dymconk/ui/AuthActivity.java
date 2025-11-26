package com.example.dymconk.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar; // ⬅️ IMPORTACIÓN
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
import com.google.firebase.auth.FirebaseUser;

/**
 * Activity para manejar la autenticación de usuarios con Firebase
 * Ahora utiliza UserRepository para toda la lógica de Firebase Auth.
 */
public class AuthActivity extends AppCompatActivity {

    private static final String TAG = "AuthActivity";
    private static final int RC_SIGN_IN = 9001;

    // Repositorio
    private UserRepository userRepository;

    // Google Sign-In
    private GoogleSignInClient mGoogleSignInClient;

    // Vistas (Se añade ProgressBar aquí, corregido el error de 'cannot find symbol')
    private EditText etEmail, etPassword;
    private Button btnLogin;
    private LinearLayout btnGoogleSignIn;
    private TextView tvSignUp, tvForgotPassword;
    private ProgressBar progressBar; // ⬅️ Declaración correcta a nivel de clase

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);

        userRepository = new UserRepository();

        // Configurar Google Sign-In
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

        // ⬅️ CORRECCIÓN: Inicialización simple y correcta del ProgressBar.
        // Asume que R.id.progressBar existe en activity_auth.xml.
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

    // --- VALIDACIÓN Y LOGIN ---

    private void attemptLogin() {
        etEmail.setError(null);
        etPassword.setError(null);

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        boolean cancel = false;
        View focusView = null;

        if (TextUtils.isEmpty(password)) {
            etPassword.setError("La contraseña es obligatoria.");
            focusView = etPassword;
            cancel = true;
        } else if (!isPasswordValid(password)) {
            etPassword.setError("La contraseña debe tener al menos 6 caracteres.");
            focusView = etPassword;
            cancel = true;
        }

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("El correo electrónico es obligatorio.");
            focusView = etEmail;
            cancel = true;
        } else if (!isEmailValid(email)) {
            etEmail.setError("Por favor, introduce un correo electrónico válido.");
            focusView = etEmail;
            cancel = true;
        }

        if (cancel) {
            if (focusView != null) {
                focusView.requestFocus();
            }
        } else {
            performFirebaseLogin(email, password);
        }
    }

    // --- FIREBASE AUTHENTICATION (USANDO REPOSITORIO) ---

    private void performFirebaseLogin(String email, String password) {
        showLoading(true);

        userRepository.signIn(email, password)
                .addOnCompleteListener(this, task -> {
                    showLoading(false);

                    if (task.isSuccessful()) {
                        FirebaseUser user = userRepository.getCurrentUser();
                        Toast.makeText(AuthActivity.this,
                                "¡Bienvenido de nuevo! " + user.getEmail(),
                                Toast.LENGTH_SHORT).show();
                        navigateToMainScreen();
                    } else {
                        String errorMessage = "Error al iniciar sesión. Verifica tus credenciales.";
                        if (task.getException() != null) {
                            String error = task.getException().getMessage();
                            if (error != null) {
                                if (error.contains("password") || error.contains("wrong")) {
                                    errorMessage = "Contraseña incorrecta.";
                                } else if (error.contains("no user") || error.contains("not found")) {
                                    errorMessage = "No existe una cuenta con este correo.";
                                } else if (error.contains("network")) {
                                    errorMessage = "Error de conexión. Verifica tu internet.";
                                }
                            }
                        }

                        Toast.makeText(AuthActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // --- GOOGLE SIGN-IN ---

    private void signInWithGoogle() {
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
                Log.d(TAG, "firebaseAuthWithGoogle: " + account.getId());
                firebaseAuthWithGoogle(account.getIdToken());
            } catch (ApiException e) {
                Log.w(TAG, "Google sign in failed", e);
                Toast.makeText(this, "Error al iniciar sesión con Google: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        userRepository.signInWithGoogleCredential(idToken)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "signInWithCredential:success");
                        FirebaseUser user = userRepository.getCurrentUser();
                        Toast.makeText(AuthActivity.this,
                                "¡Bienvenido! " + user.getDisplayName(),
                                Toast.LENGTH_SHORT).show();
                        // TODO: Si es un usuario nuevo, la Activity necesita guardar datos en Firestore
                        navigateToMainScreen();
                    } else {
                        Log.w(TAG, "signInWithCredential:failure", task.getException());
                        Toast.makeText(AuthActivity.this,
                                "Error en la autenticación con Google",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // --- RECUPERACIÓN DE CONTRASEÑA (USANDO REPOSITORIO) ---

    private void handleForgotPassword() {
        String email = etEmail.getText().toString().trim();

        if (TextUtils.isEmpty(email) || !isEmailValid(email)) {
            Toast.makeText(this, "Por favor, introduce un correo electrónico válido para recuperar la contraseña.",
                    Toast.LENGTH_SHORT).show();
            etEmail.requestFocus();
            return;
        }

        userRepository.sendPasswordResetEmail(email)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(AuthActivity.this,
                                "Correo de recuperación enviado a " + email,
                                Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(AuthActivity.this,
                                "Error al enviar correo de recuperación.",
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }


    // --- MÉTODOS DE UTILIDAD ---

    private boolean isEmailValid(String email) {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    private boolean isPasswordValid(String password) {
        return password.length() >= 6;
    }

    private void showLoading(boolean show) {
        if (show) {
            btnLogin.setEnabled(false);
            btnLogin.setText("Iniciando sesión...");
            if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        } else {
            btnLogin.setEnabled(true);
            btnLogin.setText("Iniciar Sesión");
            if (progressBar != null) progressBar.setVisibility(View.GONE);
        }
    }

    // --- NAVEGACIÓN ---

    private void navigateToMainScreen() {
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