package com.example.dymconk.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dymconk.R;
import com.example.dymconk.data.HuertoRepository;
import com.example.dymconk.models.Huerto; // ⬅️ IMPORTANTE: Usamos tu modelo
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Activity para registrar un nuevo huerto en Firebase Firestore
 * ACTUALIZADO: Usa el modelo Huerto y el Repositorio corregido.
 */
public class RegistroHuertoActivity extends AppCompatActivity {

    private HuertoRepository huertoRepository;

    // Vistas
    private ImageButton btnVolver;
    private EditText etNombreHuerto, etDimension, etCultivoAnterior;
    private EditText etFechaSiembra, etFechaCosecha;
    private MaterialButton btnGuardarHuerto;

    // Formato de fecha
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd / MM / yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro_huerto);

        huertoRepository = new HuertoRepository();

        initViews();
        setupListeners();
    }

    private void initViews() {
        btnVolver = findViewById(R.id.btnVolver);
        etNombreHuerto = findViewById(R.id.etNombreHuerto);
        etDimension = findViewById(R.id.etDimension);
        etCultivoAnterior = findViewById(R.id.etCultivoAnterior);
        etFechaSiembra = findViewById(R.id.etFechaSiembra);
        etFechaCosecha = findViewById(R.id.etFechaCosecha);
        btnGuardarHuerto = findViewById(R.id.btnGuardarHuerto);
    }

    private void setupListeners() {
        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> finish());
        }

        etFechaSiembra.setOnClickListener(v -> showDatePickerDialog(etFechaSiembra));
        // Fix para foco
        etFechaSiembra.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                showDatePickerDialog(etFechaSiembra);
                etFechaSiembra.clearFocus();
            }
        });

        etFechaCosecha.setOnClickListener(v -> showDatePickerDialog(etFechaCosecha));
        // Fix para foco
        etFechaCosecha.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                showDatePickerDialog(etFechaCosecha);
                etFechaCosecha.clearFocus();
            }
        });

        btnGuardarHuerto.setOnClickListener(v -> attemptSaveHuerto());
    }

    private void showDatePickerDialog(final EditText targetEditText) {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String date = String.format(Locale.getDefault(), "%02d / %02d / %d",
                            selectedDay, selectedMonth + 1, selectedYear);
                    targetEditText.setText(date);
                },
                year, month, day);

        if (targetEditText.getId() == R.id.etFechaSiembra) {
            datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        }

        datePickerDialog.show();
    }

    // --- VALIDACIÓN Y GUARDADO ---

    private void attemptSaveHuerto() {
        clearErrors();

        String nombre = etNombreHuerto.getText().toString().trim();
        String dimension = etDimension.getText().toString().trim();
        String cultivoAnterior = etCultivoAnterior.getText().toString().trim();
        String fechaSiembra = etFechaSiembra.getText().toString().trim();
        String fechaCosecha = etFechaCosecha.getText().toString().trim();

        boolean cancel = false;
        View focusView = null;

        // Validación básica
        if (TextUtils.isEmpty(nombre)) {
            etNombreHuerto.setError("El nombre es obligatorio.");
            focusView = etNombreHuerto;
            cancel = true;
        } else if (TextUtils.isEmpty(dimension)) {
            etDimension.setError("La dimensión es obligatoria.");
            focusView = etDimension;
            cancel = true;
        } else if (TextUtils.isEmpty(fechaSiembra)) {
            etFechaSiembra.setError("Fecha de siembra obligatoria.");
            focusView = etFechaSiembra;
            cancel = true;
        } else if (TextUtils.isEmpty(fechaCosecha)) {
            etFechaCosecha.setError("Fecha de cosecha obligatoria.");
            focusView = etFechaCosecha;
            cancel = true;
        }

        // Validación lógica de fechas
        if (!cancel) {
            try {
                Date siembra = dateFormat.parse(fechaSiembra);
                Date cosecha = dateFormat.parse(fechaCosecha);

                if (siembra != null && cosecha != null && cosecha.before(siembra)) {
                    etFechaCosecha.setError("La cosecha no puede ser antes de la siembra.");
                    focusView = etFechaCosecha;
                    cancel = true;
                }
            } catch (ParseException e) {
                etFechaSiembra.setError("Error en formato de fecha.");
                cancel = true;
            }
        }

        if (cancel) {
            if (focusView != null) {
                focusView.requestFocus();
            }
        } else {
            // Guardar usando el nuevo método
            saveHuertoToFirebase(nombre, dimension, cultivoAnterior, fechaSiembra, fechaCosecha);
        }
    }

    private void clearErrors() {
        etNombreHuerto.setError(null);
        etDimension.setError(null);
        etFechaSiembra.setError(null);
        etFechaCosecha.setError(null);
    }

    // --- FIREBASE FIRESTORE ---

    private void saveHuertoToFirebase(String nombre, String dimension, String cultivoAnterior,
                                      String fechaSiembra, String fechaCosecha) {

        // 1. Bloquear botón
        btnGuardarHuerto.setEnabled(false);
        btnGuardarHuerto.setText("Guardando...");
        Toast.makeText(this, "Guardando huerto...", Toast.LENGTH_SHORT).show();

        // 2. Crear objeto HUERTO usando tu Modelo
        Huerto nuevoHuerto = new Huerto(
                null, // ID nulo, Firebase lo crea
                nombre,
                dimension,
                cultivoAnterior,
                fechaSiembra,
                fechaCosecha,
                Timestamp.now()
        );

        // 3. Llamar al repositorio
        try {
            huertoRepository.addHuerto(nuevoHuerto)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            // --- ÉXITO ---
                            DocumentReference docRef = task.getResult();
                            String nuevoId = docRef.getId();

                            // Actualizar el documento con su ID
                            docRef.update("huertoId", nuevoId);
                            nuevoHuerto.setHuertoId(nuevoId);

                            Toast.makeText(RegistroHuertoActivity.this, "✅ Huerto guardado con éxito!", Toast.LENGTH_LONG).show();
                            finish();
                        } else {
                            // --- ERROR ---
                            btnGuardarHuerto.setEnabled(true);
                            btnGuardarHuerto.setText("Guardar Huerto");

                            String errorMsg = "Desconocido";
                            if (task.getException() != null) {
                                errorMsg = task.getException().getMessage();
                                task.getException().printStackTrace();
                            }
                            Toast.makeText(RegistroHuertoActivity.this, "❌ Error: " + errorMsg, Toast.LENGTH_LONG).show();
                        }
                    });
        } catch (Exception e) {
            btnGuardarHuerto.setEnabled(true);
            btnGuardarHuerto.setText("Guardar Huerto");
            Toast.makeText(this, "Error local: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}