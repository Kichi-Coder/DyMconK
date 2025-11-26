package com.example.dymconk.ui;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.dymconk.R;
import com.example.dymconk.data.UserRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView; // Importante
import com.google.firebase.auth.FirebaseUser;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

public class PerfilActivity extends AppCompatActivity {

    private UserRepository userRepository;

    // Vistas
    private ImageButton btnVolver;
    private ShapeableImageView ivProfileImage; // Usamos el tipo correcto
    private MaterialButton btnChangeImage;
    private EditText etNombrePerfil;
    private EditText etEmailPerfil;
    private EditText etEdadPerfil;
    private MaterialButton btnGuardarCambios;
    private ImageButton btnCerrarSesion; // Cambiado a ImageButton según tu XML

    // Permisos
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

        userRepository = new UserRepository();

        initViews();
        initLaunchers();
        setupListeners();

        // 1. Cargar datos de Firebase
        cargarDatosUsuario();

        // 2. Cargar foto guardada localmente
        cargarFotoDeLocal();
    }

    private void initViews() {
        btnVolver = findViewById(R.id.btnVolver);
        // Asegúrate que estos IDs coinciden con tu XML
        ivProfileImage = findViewById(R.id.ivProfileImage);
        btnChangeImage = findViewById(R.id.btnChangeImage);
        etNombrePerfil = findViewById(R.id.etProfileNombre);
        etEmailPerfil = findViewById(R.id.etProfileEmail);
        etEdadPerfil = findViewById(R.id.etProfileEdad);
        btnGuardarCambios = findViewById(R.id.btnGuardarCambios);
        btnCerrarSesion = findViewById(R.id.btnLogout);
    }

    private void initLaunchers() {
        // AL SELECCIONAR UNA IMAGEN DE LA GALERÍA
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        // 1. Copiamos la imagen a la memoria interna de la app
                        Uri imagenInterna = copiarImagenInternamente(uri);

                        if (imagenInterna != null) {
                            // 2. Mostramos la imagen copiada
                            ivProfileImage.setImageURI(imagenInterna);

                            // 3. Guardamos la ruta de la COPIA en SharedPreferences
                            guardarRutaLocal(imagenInterna.toString());

                            Toast.makeText(this, "Foto actualizada", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "Error al guardar la imagen", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );

        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        pickImageLauncher.launch("image/*");
                    } else {
                        Toast.makeText(this, "Permiso denegado", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    // --- NUEVO MÉTODO MÁGICO PARA COPIAR IMAGEN ---
    private Uri copiarImagenInternamente(Uri uriOrigen) {
        try {
            // Crear un archivo vacío en la carpeta privada de la app
            File archivoDestino = new File(getFilesDir(), "foto_perfil.jpg");

            // Abrir flujos de lectura y escritura
            InputStream inputStream = getContentResolver().openInputStream(uriOrigen);
            OutputStream outputStream = new FileOutputStream(archivoDestino);

            // Copiar los bits
            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }

            // Cerrar y guardar
            outputStream.close();
            inputStream.close();

            // Devolver la URI del nuevo archivo local
            return Uri.fromFile(archivoDestino);

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    // --- GUARDAR RUTA EN PREFERENCES ---
    private void guardarRutaLocal(String path) {
        SharedPreferences prefs = getSharedPreferences("MisPreferencias", MODE_PRIVATE);
        prefs.edit().putString("foto_perfil_path", path).apply();
    }

    // --- CARGAR FOTO AL INICIAR ---
    private void cargarFotoDeLocal() {
        SharedPreferences prefs = getSharedPreferences("MisPreferencias", MODE_PRIVATE);
        String path = prefs.getString("foto_perfil_path", null);

        if (path != null) {
            try {
                // Convertimos el String guardado a URI y lo ponemos
                ivProfileImage.setImageURI(Uri.parse(path));
            } catch (Exception e) {
                e.printStackTrace(); // Si el archivo se borró, no pasa nada
            }
        }
    }

    private void setupListeners() {
        if (btnVolver != null) btnVolver.setOnClickListener(v -> finish());
        if (btnChangeImage != null) btnChangeImage.setOnClickListener(v -> checkAndRequestGalleryPermission());
        if (btnGuardarCambios != null) btnGuardarCambios.setOnClickListener(v -> guardarCambios());
        if (btnCerrarSesion != null) btnCerrarSesion.setOnClickListener(v -> mostrarDialogoCerrarSesion());
    }

    private void checkAndRequestGalleryPermission() {
        if (ContextCompat.checkSelfPermission(this, GALLERY_PERMISSION) == PackageManager.PERMISSION_GRANTED) {
            pickImageLauncher.launch("image/*");
        } else {
            requestPermissionLauncher.launch(GALLERY_PERMISSION);
        }
    }

    // --- CARGAR DATOS TEXTO (FIREBASE) ---
    private void cargarDatosUsuario() {
        FirebaseUser currentUser = userRepository.getCurrentUser();
        if (currentUser == null) return;

        String userId = currentUser.getUid();
        String email = currentUser.getEmail();
        if (etEmailPerfil != null) etEmailPerfil.setText(email);

        userRepository.getUserProfile(userId)
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String nombre = documentSnapshot.getString("nombre");
                        Long edad = documentSnapshot.getLong("edad");

                        if (etNombrePerfil != null && nombre != null) etNombrePerfil.setText(nombre);
                        if (etEdadPerfil != null && edad != null) etEdadPerfil.setText(String.valueOf(edad));
                    }
                });
    }

    // --- GUARDAR CAMBIOS TEXTO (FIREBASE) ---
    private void guardarCambios() {
        FirebaseUser currentUser = userRepository.getCurrentUser();
        if (currentUser == null) return;

        String nombre = etNombrePerfil.getText().toString().trim();
        String email = etEmailPerfil.getText().toString().trim();
        String edadStr = etEdadPerfil.getText().toString().trim();
        String oldEmail = currentUser.getEmail();

        if (TextUtils.isEmpty(nombre)) {
            etNombrePerfil.setError("Nombre obligatorio");
            return;
        }

        Integer edad = null;
        if (!TextUtils.isEmpty(edadStr) && !edadStr.equals("No especificada")) {
            try {
                edad = Integer.parseInt(edadStr);
            } catch (NumberFormatException e) {
                etEdadPerfil.setError("Número inválido");
                return;
            }
        }

        String userId = currentUser.getUid();
        Map<String, Object> updates = new HashMap<>();
        updates.put("nombre", nombre);
        if (edad != null) updates.put("edad", edad);

        userRepository.updateProfileData(userId, updates)
                .addOnSuccessListener(aVoid -> {
                    if (!email.equals(oldEmail)) {
                        userRepository.updateAuthEmail(email)
                                .addOnSuccessListener(v -> Toast.makeText(this, "Datos actualizados", Toast.LENGTH_SHORT).show());
                    } else {
                        Toast.makeText(this, "Datos actualizados", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void mostrarDialogoCerrarSesion() {
        new AlertDialog.Builder(this)
                .setTitle("Cerrar Sesión")
                .setMessage("¿Salir de la cuenta?")
                .setPositiveButton("Salir", (dialog, which) -> cerrarSesion())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void cerrarSesion() {
        userRepository.signOut();
        Intent intent = new Intent(PerfilActivity.this, AuthActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}