package com.example.dymconk.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dymconk.R;
import com.example.dymconk.data.HuertoRepository; // ⬅️ CAMBIO CLAVE: Importamos el Repositorio
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseUser;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Activity para registrar una nueva planta en Firebase Firestore
 */
public class RegistroPlantaActivity extends AppCompatActivity {

    // ⬅️ CAMBIO: ELIMINAMOS mAuth y db. Usamos el Repositorio
    private HuertoRepository huertoRepository;

    // Vistas
    private ImageButton btnVolver;
    private EditText etNombrePlanta;
    private Spinner spinnerTamano;
    private Spinner spinnerLugar;
    private EditText etFechaAdquisicion;
    private MaterialButton btnGuardarPlanta;

    // Constantes
    private static final String PLACEHOLDER_TAMANO = "Selecciona un tamaño";
    private static final String PLACEHOLDER_LUGAR = "Selecciona una ubicación";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro_planta);

        // ⬅️ CAMBIO: Inicializar el Repositorio
        huertoRepository = new HuertoRepository();

        initViews();
        setupSpinners();
        setupListeners();
    }

    private void initViews() {
        btnVolver = findViewById(R.id.btnVolver);
        etNombrePlanta = findViewById(R.id.etNombrePlanta);
        spinnerTamano = findViewById(R.id.spinnerTamano);
        spinnerLugar = findViewById(R.id.spinnerLugar);
        etFechaAdquisicion = findViewById(R.id.etFechaAdquisicion);
        btnGuardarPlanta = findViewById(R.id.btnGuardarPlanta);
    }

    private void setupSpinners() {
        // Spinner Tamaño (asumiendo que R.array.tamanos_maceta existe)
        ArrayAdapter<CharSequence> adapterTamano = ArrayAdapter.createFromResource(
                this,
                R.array.tamanos_maceta,
                android.R.layout.simple_spinner_item
        );
        adapterTamano.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerTamano.setAdapter(adapterTamano);

        // Spinner Lugar (asumiendo que R.array.lugares existe)
        ArrayAdapter<CharSequence> adapterLugar = ArrayAdapter.createFromResource(
                this,
                R.array.lugares,
                android.R.layout.simple_spinner_item
        );
        adapterLugar.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerLugar.setAdapter(adapterLugar);
    }

    private void setupListeners() {
        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> finish());
        }

        etFechaAdquisicion.setOnClickListener(v -> showDatePickerDialog());
        etFechaAdquisicion.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) showDatePickerDialog();
        });

        btnGuardarPlanta.setOnClickListener(v -> attemptSavePlanta());
    }

    private void showDatePickerDialog() {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String date = String.format(Locale.getDefault(), "%02d / %02d / %d",
                            selectedDay, selectedMonth + 1, selectedYear);
                    etFechaAdquisicion.setText(date);
                },
                year, month, day);

        datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        datePickerDialog.show();
    }

    // --- VALIDACIÓN Y GUARDADO ---

    private void attemptSavePlanta() {
        etNombrePlanta.setError(null);
        etFechaAdquisicion.setError(null);

        String nombre = etNombrePlanta.getText().toString().trim();
        String tamano = spinnerTamano.getSelectedItem().toString();
        String lugar = spinnerLugar.getSelectedItem().toString();
        String fecha = etFechaAdquisicion.getText().toString().trim();

        boolean cancel = false;
        View focusView = null;

        // Validación de Nombre
        if (TextUtils.isEmpty(nombre)) {
            etNombrePlanta.setError("El nombre de la planta es obligatorio.");
            focusView = etNombrePlanta;
            cancel = true;
        }

        // Validación de Spinners
        if (tamano.equals(PLACEHOLDER_TAMANO)) {
            Toast.makeText(this, "Debe seleccionar un tamaño de maceta.", Toast.LENGTH_SHORT).show();
            cancel = true;
        }
        if (lugar.equals(PLACEHOLDER_LUGAR)) {
            Toast.makeText(this, "Debe seleccionar una ubicación.", Toast.LENGTH_SHORT).show();
            cancel = true;
        }

        // Validación de Fecha
        if (TextUtils.isEmpty(fecha) || fecha.equals(getString(R.string.hint_fecha_adquisicion))) {
            etFechaAdquisicion.setError("La fecha de adquisición es obligatoria.");
            focusView = etFechaAdquisicion;
            cancel = true;
        }

        if (cancel) {
            if (focusView != null) {
                focusView.requestFocus();
            }
        } else {
            // Guardar en Firebase
            savePlantaToFirebase(nombre, tamano, lugar, fecha);
        }
    }

    // --- FIREBASE FIRESTORE con REPOSITORIO ---

    private void savePlantaToFirebase(String nombre, String tamano, String lugar, String fecha) {

        // Deshabilitar botón
        btnGuardarPlanta.setEnabled(false);
        btnGuardarPlanta.setText("Guardando...");

        // Crear datos de la planta
        Map<String, Object> plantaData = new HashMap<>();
        plantaData.put("nombre", nombre);
        plantaData.put("tamano", tamano);
        plantaData.put("lugar", lugar);
        plantaData.put("fechaAdquisicion", fecha);
        plantaData.put("fechaCreacion", Timestamp.now());

        try {
            // ⬅️ CAMBIO CLAVE: Llamada al Repositorio
            huertoRepository.addPlanta(plantaData)
                    .addOnSuccessListener(documentReference -> {
                        // Éxito al guardar
                        String plantaId = documentReference.getId();

                        // Actualizar el documento con su propio ID (lógica de tu aplicación)
                        documentReference.update("plantaId", plantaId)
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(RegistroPlantaActivity.this,
                                            "Planta '" + nombre + "' registrada con éxito!",
                                            Toast.LENGTH_LONG).show();
                                    finish();
                                });
                    })
                    .addOnFailureListener(e -> {
                        // Error al guardar o Task fallida por falta de autenticación
                        Toast.makeText(RegistroPlantaActivity.this,
                                "Error al registrar planta: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();

                        btnGuardarPlanta.setEnabled(true);
                        btnGuardarPlanta.setText("Guardar Planta");
                    });
        } catch (IllegalStateException e) {
            // Captura el error si el Repositorio falla por falta de usuario autenticado
            Toast.makeText(this, "Error de sesión: " + e.getMessage(), Toast.LENGTH_LONG).show();
            btnGuardarPlanta.setEnabled(true);
            btnGuardarPlanta.setText("Guardar Planta");
        }
    }
}