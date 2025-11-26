package com.example.dymconk.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.dymconk.R;
import com.example.dymconk.data.HuertoRepository;
import com.example.dymconk.models.Planta; // ⬅️ IMPORTANTE: Usamos tu modelo
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;

import java.util.Calendar;
import java.util.Locale;

/**
 * Activity para registrar una nueva planta en Firebase Firestore
 * Versión Final: Integra AutoCompleteTextView, Validaciones y Modelo Planta.
 */
public class RegistroPlantaActivity extends AppCompatActivity {

    private HuertoRepository huertoRepository;

    // Vistas
    private ImageButton btnVolver;
    private EditText etNombrePlanta;
    private AutoCompleteTextView autoCompleteTamano;
    private AutoCompleteTextView autoCompleteLugar;
    private EditText etFechaAdquisicion;
    private MaterialButton btnGuardarPlanta;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro_planta);

        huertoRepository = new HuertoRepository();

        initViews();
        setupDropdowns();
        setupListeners();
    }

    private void initViews() {
        btnVolver = findViewById(R.id.btnVolver);
        etNombrePlanta = findViewById(R.id.etNombrePlanta);
        autoCompleteTamano = findViewById(R.id.spinnerTamano);
        autoCompleteLugar = findViewById(R.id.spinnerLugar);
        etFechaAdquisicion = findViewById(R.id.etFechaAdquisicion);
        btnGuardarPlanta = findViewById(R.id.btnGuardarPlanta);
    }

    private void setupDropdowns() {
        // 1. Configurar TAMAÑO
        ArrayAdapter<CharSequence> adapterTamano = ArrayAdapter.createFromResource(
                this,
                R.array.tamanos_maceta,
                android.R.layout.simple_dropdown_item_1line
        );
        autoCompleteTamano.setAdapter(adapterTamano);

        // 2. Configurar LUGAR
        ArrayAdapter<CharSequence> adapterLugar = ArrayAdapter.createFromResource(
                this,
                R.array.lugares,
                android.R.layout.simple_dropdown_item_1line
        );
        autoCompleteLugar.setAdapter(adapterLugar);

        // Asegurar que se abran al hacer click
        autoCompleteTamano.setOnClickListener(v -> autoCompleteTamano.showDropDown());
        autoCompleteLugar.setOnClickListener(v -> autoCompleteLugar.showDropDown());
    }

    private void setupListeners() {
        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> finish());
        }

        etFechaAdquisicion.setOnClickListener(v -> showDatePickerDialog());
        // Fix para que funcione tanto al click como al recibir foco
        etFechaAdquisicion.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                showDatePickerDialog();
                etFechaAdquisicion.clearFocus();
            }
        });

        // Click limpio para guardar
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

    // --- VALIDACIÓN ---

    private void attemptSavePlanta() {
        // 1. Resetear errores visuales
        etNombrePlanta.setError(null);

        // 2. Obtener textos
        String nombre = etNombrePlanta.getText().toString().trim();
        String tamano = autoCompleteTamano.getText().toString().trim();
        String lugar = autoCompleteLugar.getText().toString().trim();
        String fecha = etFechaAdquisicion.getText().toString().trim();

        // 3. Validaciones
        if (TextUtils.isEmpty(nombre)) {
            etNombrePlanta.setError("Escribe un nombre");
            Toast.makeText(this, "❌ Falta el nombre de la planta", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(tamano) || tamano.equals("Selecciona un tamaño")) {
            Toast.makeText(this, "❌ Selecciona un TAMAÑO válido", Toast.LENGTH_SHORT).show();
            autoCompleteTamano.showDropDown(); // Ayudamos al usuario abriendo la lista
            return;
        }

        if (TextUtils.isEmpty(lugar) || lugar.equals("Selecciona una ubicación")) {
            Toast.makeText(this, "❌ Selecciona una UBICACIÓN válida", Toast.LENGTH_SHORT).show();
            autoCompleteLugar.showDropDown();
            return;
        }

        if (TextUtils.isEmpty(fecha)) {
            Toast.makeText(this, "❌ Falta la fecha de adquisición", Toast.LENGTH_SHORT).show();
            return;
        }

        // Si todo está bien, guardamos
        savePlantaToFirebase(nombre, tamano, lugar, fecha);
    }

    // --- GUARDADO EN FIREBASE ---

    private void savePlantaToFirebase(String nombre, String tamano, String lugar, String fecha) {

        // Bloqueamos botón para evitar doble click
        btnGuardarPlanta.setEnabled(false);
        btnGuardarPlanta.setText("Guardando...");
        Toast.makeText(this, "Guardando planta...", Toast.LENGTH_SHORT).show();

        // 1. Creamos el objeto usando TU MODELO 'Planta'
        Planta nuevaPlanta = new Planta(
                null,           // El ID es null por ahora, Firebase lo generará
                nombre,
                tamano,
                lugar,
                fecha,
                Timestamp.now() // Fecha de creación automática
        );

        // 2. Enviamos al repositorio
        huertoRepository.addPlanta(nuevaPlanta)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // --- ÉXITO ---
                        DocumentReference docRef = task.getResult();
                        String nuevoId = docRef.getId();

                        // Actualizamos el documento para que contenga su propio ID
                        docRef.update("plantaId", nuevoId);

                        // Si tienes el método setPlantaId en tu modelo local, lo actualizamos también (opcional)
                        nuevaPlanta.setPlantaId(nuevoId);

                        Toast.makeText(RegistroPlantaActivity.this, "✅ ¡Planta guardada con éxito!", Toast.LENGTH_LONG).show();
                        finish(); // Cerramos la pantalla

                    } else {
                        // --- ERROR ---
                        // Reactivamos el botón para que el usuario pueda intentar de nuevo
                        btnGuardarPlanta.setEnabled(true);
                        btnGuardarPlanta.setText("Guardar Planta");

                        String errorMsg = "Error desconocido";
                        if (task.getException() != null) {
                            errorMsg = task.getException().getMessage();
                            task.getException().printStackTrace(); // Ver error en logcat
                        }

                        Toast.makeText(RegistroPlantaActivity.this, "❌ Error al guardar: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }
}