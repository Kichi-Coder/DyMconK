package com.example.dymconk.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.example.dymconk.R;
import com.example.dymconk.data.UserRepository; // ⬅️ CAMBIO CLAVE: Repositorio
import com.google.firebase.auth.FirebaseUser;

/**
 * Actividad principal (Dashboard) con integración Firebase
 * Utiliza UserRepository para manejar la sesión y cargar datos.
 */
public class MainActivity extends AppCompatActivity {

    // ⬅️ CAMBIO: Usamos Repositorio, eliminamos las instancias directas de Firebase
    private UserRepository userRepository;

    // Vistas
    private ImageButton btnPerfil;
    private TextView tvBienvenida;
    private LinearLayout btnAgregarPlanta;
    private LinearLayout btnAgregarHuerto;
    private LinearLayout btnVerCultivos;

    // Manejo del botón Atrás
    private OnBackPressedCallback backPressedCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // ⬅️ CAMBIO: Inicializar Repositorio
        userRepository = new UserRepository();

        // Verificar si el usuario está autenticado usando el Repositorio
        FirebaseUser currentUser = userRepository.getCurrentUser();
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        initViews();
        setupListeners();
        setupBackPressedHandler();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Cargar datos del usuario cada vez que vuelve a esta actividad
        cargarDatosUsuario();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (backPressedCallback != null) {
            backPressedCallback.remove();
        }
    }

    private void initViews() {
        btnPerfil = findViewById(R.id.btnPerfil);
        tvBienvenida = findViewById(R.id.tvBienvenida);
        btnAgregarPlanta = findViewById(R.id.btnAgregarPlanta);
        btnAgregarHuerto = findViewById(R.id.btnAgregarHuerto);
        btnVerCultivos = findViewById(R.id.btnVerCultivos);
    }

    private void setupListeners() {
        // Las Activities destino ya están en el paquete 'ui'
        btnPerfil.setOnClickListener(v -> navigateTo(PerfilActivity.class, false));
        btnAgregarPlanta.setOnClickListener(v -> navigateTo(RegistroPlantaActivity.class, true));
        btnAgregarHuerto.setOnClickListener(v -> navigateTo(RegistroHuertoActivity.class, true));
        btnVerCultivos.setOnClickListener(v -> navigateTo(ListaCultivosActivity.class, true));
    }

    // --- FIREBASE: CARGAR DATOS DEL USUARIO (USANDO REPOSITORIO) ---

    private void cargarDatosUsuario() {
        FirebaseUser currentUser = userRepository.getCurrentUser(); // ⬅️ CAMBIO
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        String userId = currentUser.getUid();

        // Obtener datos del usuario desde Firestore usando el Repositorio
        userRepository.getUserProfile(userId) // ⬅️ CAMBIO CLAVE
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String nombre = documentSnapshot.getString("nombre");
                        mostrarMensajeBienvenida(nombre);
                    } else {
                        // Documento no existe, usar email como fallback
                        String email = currentUser.getEmail();
                        mostrarMensajeBienvenida(email);
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al cargar datos del usuario", Toast.LENGTH_SHORT).show();
                    // Usar email como fallback
                    String email = currentUser.getEmail();
                    mostrarMensajeBienvenida(email);
                });
    }

    private void mostrarMensajeBienvenida(String nombre) {
        if (tvBienvenida != null && nombre != null && !nombre.trim().isEmpty()) {
            tvBienvenida.setText(getString(R.string.bienvenido_de_vuelta_con_nombre, nombre));
        } else {
            tvBienvenida.setText(R.string.bienvenido_de_vuelta);
        }
    }

    // --- NAVEGACIÓN (Se mantiene) ---

    private void navigateTo(Class<?> targetActivity, boolean useAnimation) {
        Intent intent = new Intent(MainActivity.this, targetActivity);
        startActivity(intent);
        if (useAnimation) {
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }
    }

    private void redirectToLogin() {
        Intent intent = new Intent(MainActivity.this, AuthActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // --- MANEJO DEL BOTÓN ATRÁS (Se mantiene) ---

    private void setupBackPressedHandler() {
        backPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitConfirmationDialog();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backPressedCallback);
    }

    private void showExitConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Confirmar Salida")
                .setMessage("¿Estás seguro de que quieres salir de la aplicación?")
                .setPositiveButton("Sí, salir", (dialog, which) -> finishAffinity())
                .setNegativeButton("Cancelar", null)
                .show();
    }
}