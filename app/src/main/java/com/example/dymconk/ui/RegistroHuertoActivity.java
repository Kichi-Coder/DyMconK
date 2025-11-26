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
import com.example.dymconk.data.HuertoRepository; // ⬅️ CAMBIO CLAVE: Importamos el Repositorio
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseUser;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Activity para registrar un nuevo huerto en Firebase Firestore
 */
public class RegistroHuertoActivity extends AppCompatActivity {

    // ⬅️ CAMBIO: ELIMINAMOS mAuth y db (acceso directo a Firebase)
    private HuertoRepository huertoRepository; // ⬅️ Utilizamos el Repositorio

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

        // ⬅️ CAMBIO: Inicializar el Repositorio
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
        etFechaSiembra.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) showDatePickerDialog(etFechaSiembra);
        });

        etFechaCosecha.setOnClickListener(v -> showDatePickerDialog(etFechaCosecha));
        etFechaCosecha.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) showDatePickerDialog(etFechaCosecha);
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
            etNombreHuerto.setError("El nombre de la zona es obligatorio.");
            focusView = etNombreHuerto;
            cancel = true;
        } else if (TextUtils.isEmpty(dimension)) {
            etDimension.setError("La dimensión es obligatoria.");
            focusView = etDimension;
            cancel = true;
        } else if (TextUtils.isEmpty(fechaSiembra) /* || fechaSiembra.equals(getString(R.string.hint_fecha_adquisicion))*/) {
            etFechaSiembra.setError("La fecha de siembra es obligatoria.");
            focusView = etFechaSiembra;
            cancel = true;
        } else if (TextUtils.isEmpty(fechaCosecha) /* || fechaCosecha.equals(getString(R.string.hint_fecha_adquisicion))*/) {
            etFechaCosecha.setError("La fecha de cosecha estimada es obligatoria.");
            focusView = etFechaCosecha;
            cancel = true;
        }

        // Validación lógica de fechas
        if (!cancel) {
            try {
                Date siembra = dateFormat.parse(fechaSiembra);
                Date cosecha = dateFormat.parse(fechaCosecha);

                if (siembra == null || cosecha == null || cosecha.before(siembra)) {
                    etFechaCosecha.setError("La fecha de cosecha no puede ser anterior a la fecha de siembra.");
                    focusView = etFechaCosecha;
                    cancel = true;
                }
            } catch (ParseException e) {
                etFechaSiembra.setError("Error en el formato de fecha.");
                cancel = true;
            }
        }

        if (cancel) {
            if (focusView != null) {
                focusView.requestFocus();
            }
        } else {
            // Guardar en Firebase
            saveHuertoToFirebase(nombre, dimension, cultivoAnterior, fechaSiembra, fechaCosecha);
        }
    }

    private void clearErrors() {
        etNombreHuerto.setError(null);
        etDimension.setError(null);
        etFechaSiembra.setError(null);
        etFechaCosecha.setError(null);
    }

    // --- FIREBASE FIRESTORE con REPOSITORIO ---

    private void saveHuertoToFirebase(String nombre, String dimension, String cultivoAnterior,
                                      String fechaSiembra, String fechaCosecha) {

        // ⬅️ BUENA PRÁCTICA: Toda la verificación de autenticación se podría mover al Repositorio
        // Por ahora, verificamos si hay algún usuario logueado.
        try {
            // Crear datos del huerto
            Map<String, Object> huertoData = new HashMap<>();
            huertoData.put("nombre", nombre);
            huertoData.put("dimension", dimension);
            huertoData.put("cultivoAnterior", cultivoAnterior);
            huertoData.put("fechaSiembra", fechaSiembra);
            huertoData.put("fechaCosecha", fechaCosecha);
            huertoData.put("fechaCreacion", Timestamp.now());

            // Deshabilitar botón
            btnGuardarHuerto.setEnabled(false);
            btnGuardarHuerto.setText(getString(R.string.guardando_huerto_progress)); // Asegúrate de que este String exista

            // ⬅️ CAMBIO CLAVE: Llamada al Repositorio
            huertoRepository.addHuerto(huertoData)
                    .addOnSuccessListener(documentReference -> {
                        // El método addHuerto en el repositorio usa add() en Firestore.
                        // Ahora necesitamos el ID para actualizar el documento, como hacías antes.

                        // 1. Obtener el ID del documento recién creado
                        String huertoId = documentReference.getId();

                        // 2. Actualizar el documento con su propio ID (esto es específico de tu lógica)
                        documentReference.update("huertoId", huertoId)
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(RegistroHuertoActivity.this,
                                            "Huerto '" + nombre + "' registrado con éxito!",
                                            Toast.LENGTH_LONG).show();
                                    finish();
                                });
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(RegistroHuertoActivity.this,
                                "Error al registrar huerto: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();

                        btnGuardarHuerto.setEnabled(true);
                        btnGuardarHuerto.setText(getString(R.string.btn_guardar_huerto)); // Asegúrate de que este String exista
                    });
        } catch (IllegalStateException e) {
            Toast.makeText(this, "Error de autenticación: " + e.getMessage(), Toast.LENGTH_LONG).show();
            btnGuardarHuerto.setEnabled(true);
            btnGuardarHuerto.setText(getString(R.string.btn_guardar_huerto));
        }
    }
}