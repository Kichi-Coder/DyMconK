package com.example.dymconk.ui; // ⬅️ CAMBIO: Importante, la actividad está ahora en 'ui'

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.Toast;
import android.Manifest;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.dymconk.R; // Asegúrate de que esta importación exista
import com.example.dymconk.data.UserRepository; // ⬅️ CAMBIO CLAVE: Usamos el Repositorio
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashMap;
import java.util.Map;

public class PerfilActivity extends AppCompatActivity {

    // ⬅️ CAMBIO: ELIMINAMOS las instancias directas de Firebase
    private UserRepository userRepository; // ⬅️ Instancia del Repositorio

    // Vistas (se mantienen)
    private ImageButton btnVolver;
    private ImageView ivProfileImage;
    private MaterialButton btnChangeImage;
    private EditText etNombrePerfil;
    private EditText etEmailPerfil;
    private EditText etEdadPerfil;
    private MaterialButton btnGuardarCambios;
    private MaterialButton btnCerrarSesion;

    // Lógica de permisos (se mantiene)
    private final String GALLERY_PERMISSION =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ?
                    Manifest.permission.READ_MEDIA_IMAGES :
                    Manifest.permission.READ_EXTERNAL_STORAGE;
    private ActivityResultLauncher<String> requestPermissionLauncher;
    private ActivityResultLauncher<String> pickImageLauncher;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil);

        // ⬅️ CAMBIO: Inicializar el Repositorio en lugar de Firebase
        userRepository = new UserRepository();

        initViews();
        initLaunchers();
        setupListeners();
        cargarDatosUsuario();
    }

    // (Métodos initViews y initLaunchers se mantienen sin cambios)

    private void initViews() {
        btnVolver = findViewById(R.id.btnVolver);
        ivProfileImage = findViewById(R.id.ivProfileImage);
        btnChangeImage = findViewById(R.id.btnChangeImage);
        etNombrePerfil = findViewById(R.id.etProfileNombre);
        etEmailPerfil = findViewById(R.id.etProfileEmail);
        etEdadPerfil = findViewById(R.id.etProfileEdad);
        btnGuardarCambios = findViewById(R.id.btnGuardarCambios);
        btnCerrarSesion = findViewById(R.id.btnLogout);
    }

    private void initLaunchers() {
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        ivProfileImage.setImageURI(uri);
                        Toast.makeText(this, "Imagen seleccionada. Faltaría subirla a Storage.", Toast.LENGTH_LONG).show();
                    }
                }
        );

        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        pickImageLauncher.launch("image/*");
                    } else {
                        Toast.makeText(this, "Permiso de Galería denegado. No se puede seleccionar imagen.", Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void setupListeners() {
        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> finish());
        }
        if (btnChangeImage != null) {
            btnChangeImage.setOnClickListener(v -> checkAndRequestGalleryPermission());
        }
        if (btnGuardarCambios != null) {
            btnGuardarCambios.setOnClickListener(v -> guardarCambios());
        }
        if (btnCerrarSesion != null) {
            btnCerrarSesion.setOnClickListener(v -> mostrarDialogoCerrarSesion());
        }
    }

    private void checkAndRequestGalleryPermission() {
        if (ContextCompat.checkSelfPermission(this, GALLERY_PERMISSION) == PackageManager.PERMISSION_GRANTED) {
            pickImageLauncher.launch("image/*");
        } else {
            requestPermissionLauncher.launch(GALLERY_PERMISSION);
        }
    }

    // --- CARGAR DATOS DEL USUARIO ---
    private void cargarDatosUsuario() {
        FirebaseUser currentUser = userRepository.getCurrentUser(); // ⬅️ CAMBIO: Usamos Repositorio
        if (currentUser == null) {
            Toast.makeText(this, "Error: Usuario no autenticado.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String userId = currentUser.getUid();
        String email = currentUser.getEmail();

        if (etEmailPerfil != null && email != null) {
            etEmailPerfil.setText(email);
        }

        // Cargar datos adicionales desde Firestore usando el Repositorio
        userRepository.getUserProfile(userId) // ⬅️ CAMBIO: Llamada a Repositorio
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String nombre = documentSnapshot.getString("nombre");
                        Long edad = documentSnapshot.getLong("edad");
                        String fotoUrl = documentSnapshot.getString("fotoUrl");

                        if (etNombrePerfil != null && nombre != null) {
                            etNombrePerfil.setText(nombre);
                        }

                        if (etEdadPerfil != null && edad != null) {
                            etEdadPerfil.setText(String.valueOf(edad));
                        }

                        // TODO: Implementar carga de foto (e.g., con Glide)
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al cargar datos del perfil", Toast.LENGTH_SHORT).show();
                });
    }

    // --- GUARDAR CAMBIOS ---
    private void guardarCambios() {
        FirebaseUser currentUser = userRepository.getCurrentUser(); // ⬅️ CAMBIO: Usamos Repositorio
        if (currentUser == null) {
            Toast.makeText(this, "Error: Usuario no autenticado.", Toast.LENGTH_SHORT).show();
            return;
        }

        String nombre = etNombrePerfil.getText().toString().trim();
        String email = etEmailPerfil.getText().toString().trim();
        String edadStr = etEdadPerfil.getText().toString().trim();
        String oldEmail = currentUser.getEmail(); // Correo actual

        // Validaciones (se mantienen)
        if (TextUtils.isEmpty(nombre)) {
            etNombrePerfil.setError("El nombre es obligatorio");
            etNombrePerfil.requestFocus();
            return;
        }
        // ... (otras validaciones de email y edad) ...

        // Validar edad si se ingresó
        Integer edad = null;
        if (!TextUtils.isEmpty(edadStr) && !edadStr.equals("No especificada")) {
            try {
                edad = Integer.parseInt(edadStr);
                if (edad < 0 || edad > 120) {
                    etEdadPerfil.setError("Ingresa una edad válida");
                    etEdadPerfil.requestFocus();
                    return;
                }
            } catch (NumberFormatException e) {
                etEdadPerfil.setError("Ingresa un número válido");
                etEdadPerfil.requestFocus();
                return;
            }
        }

        // --- PREPARAR ACTUALIZACIONES ---
        String userId = currentUser.getUid();
        Map<String, Object> updates = new HashMap<>();
        updates.put("nombre", nombre);
        if (edad != null) {
            updates.put("edad", edad);
        }

        // 1. Actualizar en Firestore (usando Repositorio)
        userRepository.updateProfileData(userId, updates) // ⬅️ CAMBIO: Llamada a Repositorio
                .addOnSuccessListener(aVoid -> {
                    // 2. Si el email cambió, actualizar en Auth (usando Repositorio)
                    if (!email.equals(oldEmail)) {
                        userRepository.updateAuthEmail(email) // ⬅️ CAMBIO: Llamada a Repositorio
                                .addOnSuccessListener(aVoid1 -> {
                                    Toast.makeText(this, "Cambios guardados exitosamente", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Error al actualizar email: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        Toast.makeText(this, "Cambios guardados exitosamente", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al guardar cambios: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // --- CERRAR SESIÓN ---
    private void mostrarDialogoCerrarSesion() {
        new AlertDialog.Builder(this)
                .setTitle("Cerrar Sesión")
                .setMessage("¿Estás seguro de que quieres cerrar sesión?")
                .setPositiveButton("Sí, cerrar sesión", (dialog, which) -> cerrarSesion())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void cerrarSesion() {
        // Cerrar sesión usando el Repositorio
        userRepository.signOut(); // ⬅️ CAMBIO: Usamos Repositorio
        Toast.makeText(this, "Sesión cerrada exitosamente", Toast.LENGTH_SHORT).show();

        // Redirigir al login (la clase AuthActivity también debe moverse a 'ui')
        Intent intent = new Intent(PerfilActivity.this, AuthActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}