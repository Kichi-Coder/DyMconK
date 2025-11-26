package com.example.dymconk.ui;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.dymconk.R;
import com.example.dymconk.data.HuertoRepository; // ⬅️ Repositorio de Cultivos
import com.example.dymconk.data.UserRepository; // ⬅️ Repositorio de Usuario
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Calendar;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

/**
 * Activity para mostrar y editar el detalle de un cultivo.
 * Utiliza HuertoRepository para todas las operaciones de datos.
 */
public class DetalleActivity extends AppCompatActivity {

    // ⬅️ CAMBIO: Usamos Repositorios en lugar de instancias directas de Firebase
    private UserRepository userRepository;
    private HuertoRepository huertoRepository;

    // 1. Vistas
    private ImageButton btnVolver;
    private TextView tvEstadoArduino, tvTemperatura, tvHumedad, tvCultivoID;
    private TextView tvTituloDetalle;
    private CardView cardAlertaAgua;
    private TextInputEditText etNombreDetalle, etCampo2Detalle, etCampo3Detalle, etCampo4Detalle, etCampo5Detalle;
    private TextInputLayout tilCampo2, tilCampo3, tilCampo4, tilCampo5;
    private MaterialButton btnActualizarCultivo, btnEliminarCultivo;

    // Variables de estado
    private boolean isHuerto = false;
    private String cultivoId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle_cultivo);

        // ⬅️ CAMBIO: Inicializamos los Repositorios
        userRepository = new UserRepository();
        huertoRepository = new HuertoRepository();

        // ⬅️ CAMBIO: Verificación de sesión usando Repositorio
        FirebaseUser currentUser = userRepository.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Error: Sesión expirada.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        cultivoId = getIntent().getStringExtra("CULTIVO_ID");
        isHuerto = getIntent().getBooleanExtra("IS_HUERTO", false);

        initViews();
        setupUIByCultivoType();
        setupDatePickerFields();
        loadCultivoData(cultivoId);
        setupListeners();
    }

    // --- (Métodos initViews, setupListeners, setupUIByCultivoType y DatePicker se mantienen sin cambios) ---

    private void initViews() {
        btnVolver = findViewById(R.id.btnVolver);
        tvCultivoID = findViewById(R.id.tvCultivoID);
        tvTituloDetalle = findViewById(R.id.tvTituloDetalle);

        tvEstadoArduino = findViewById(R.id.tvEstadoArduino);
        tvTemperatura = findViewById(R.id.tvTemperatura);
        tvHumedad = findViewById(R.id.tvHumedad);
        cardAlertaAgua = findViewById(R.id.cardAlertaAgua);

        etNombreDetalle = findViewById(R.id.etNombreDetalle);
        etCampo2Detalle = findViewById(R.id.etCampo2Detalle);
        etCampo3Detalle = findViewById(R.id.etCampo3Detalle);
        etCampo4Detalle = findViewById(R.id.etCampo4Detalle);
        etCampo5Detalle = findViewById(R.id.etCampo5Detalle);

        tilCampo2 = findViewById(R.id.tilCampo2);
        tilCampo3 = findViewById(R.id.tilCampo3);
        tilCampo4 = findViewById(R.id.tilCampo4);
        tilCampo5 = findViewById(R.id.tilCampo5);

        btnActualizarCultivo = findViewById(R.id.btnActualizarCultivo);
        btnEliminarCultivo = findViewById(R.id.btnEliminarCultivo);
    }

    private void setupListeners() {
        btnVolver.setOnClickListener(v -> finish());
        btnActualizarCultivo.setOnClickListener(v -> attemptUpdateCultivo());
        btnEliminarCultivo.setOnClickListener(v -> showDeleteConfirmationDialog());
    }

    private void setupUIByCultivoType() {
        if (isHuerto) {
            if (tvTituloDetalle != null) tvTituloDetalle.setText(R.string.detalle_del_huerto);
            if (tilCampo2 != null) tilCampo2.setHint(R.string.dimension_hint);
            if (tilCampo3 != null) tilCampo3.setHint(R.string.cultivo_anterior_hint);
            if (tilCampo4 != null) tilCampo4.setHint(R.string.fecha_siembra_hint);
            if (tilCampo5 != null) tilCampo5.setHint(R.string.fecha_cosecha_hint);
            if (tilCampo5 != null) tilCampo5.setVisibility(View.VISIBLE);
        } else {
            if (tvTituloDetalle != null) tvTituloDetalle.setText(R.string.detalle_de_la_planta);
            if (tilCampo2 != null) tilCampo2.setHint(R.string.tamano_hint);
            if (tilCampo3 != null) tilCampo3.setHint(R.string.lugar_hint);
            if (tilCampo4 != null) tilCampo4.setHint(R.string.fecha_adquisicion_hint);
            if (tilCampo5 != null) tilCampo5.setVisibility(View.GONE);
        }
    }

    private void setupDatePickerFields() {
        etCampo4Detalle.setOnClickListener(v -> showDatePickerDialog(etCampo4Detalle, true));
        etCampo4Detalle.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) showDatePickerDialog(etCampo4Detalle, true);
        });

        etCampo5Detalle.setOnClickListener(v -> showDatePickerDialog(etCampo5Detalle, false));
        etCampo5Detalle.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) showDatePickerDialog(etCampo5Detalle, false);
        });

        etCampo4Detalle.setKeyListener(null);
        etCampo5Detalle.setKeyListener(null);
    }

    private void showDatePickerDialog(final TextInputEditText targetEditText, boolean limitToToday) {
        final Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String date = String.format(Locale.getDefault(), "%02d / %02d / %d", selectedDay, selectedMonth + 1, selectedYear);
                    targetEditText.setText(date);
                },
                year, month, day);

        if (limitToToday) {
            datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        }

        datePickerDialog.show();
    }

    // --- CARGA DE DATOS USANDO REPOSITORIO ---

    private void loadCultivoData(String id) {
        if (id == null) {
            Toast.makeText(this, "Error: ID de cultivo nulo.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // ⬅️ CAMBIO CLAVE: Usamos un método abstracto del Repositorio para obtener la Tarea
        huertoRepository.getCultivoById(id, isHuerto)
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        tvCultivoID.setText("ID: " + id);
                        bindDataToViews(documentSnapshot);
                        Toast.makeText(this, "Datos cargados correctamente.", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Cultivo no encontrado.", Toast.LENGTH_LONG).show();
                        finish();
                    }
                }).addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al cargar datos: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    finish();
                });
    }

    private void bindDataToViews(DocumentSnapshot documentSnapshot) {
        etNombreDetalle.setText(documentSnapshot.getString("nombre"));

        if (isHuerto) {
            etCampo2Detalle.setText(documentSnapshot.getString("dimension"));
            etCampo3Detalle.setText(documentSnapshot.getString("cultivoAnterior"));
            etCampo4Detalle.setText(documentSnapshot.getString("fechaSiembra"));
            etCampo5Detalle.setText(documentSnapshot.getString("fechaCosecha"));
        } else {
            etCampo2Detalle.setText(documentSnapshot.getString("tamano"));
            etCampo3Detalle.setText(documentSnapshot.getString("lugar"));
            etCampo4Detalle.setText(documentSnapshot.getString("fechaAdquisicion"));
        }
    }

    // --- LÓGICA DE EDICIÓN Y ELIMINACIÓN CON REPOSITORIO ---

    private void attemptUpdateCultivo() {
        String nombre = etNombreDetalle.getText().toString().trim();
        if (nombre.isEmpty()) {
            etNombreDetalle.setError("El nombre es obligatorio.");
            etNombreDetalle.requestFocus();
            return;
        }

        Map<String, Object> updateData = new HashMap<>();
        updateData.put("nombre", nombre);

        if (isHuerto) {
            updateData.put("dimension", etCampo2Detalle.getText().toString());
            updateData.put("cultivoAnterior", etCampo3Detalle.getText().toString());
            updateData.put("fechaSiembra", etCampo4Detalle.getText().toString());
            updateData.put("fechaCosecha", etCampo5Detalle.getText().toString());
        } else {
            updateData.put("tamano", etCampo2Detalle.getText().toString());
            updateData.put("lugar", etCampo3Detalle.getText().toString());
            updateData.put("fechaAdquisicion", etCampo4Detalle.getText().toString());
        }

        updateCultivoInDatabase(updateData, nombre);
    }

    private void updateCultivoInDatabase(Map<String, Object> updateData, String nombre) {
        // ⬅️ CAMBIO: Llamada al Repositorio
        huertoRepository.updateCultivo(cultivoId, updateData, isHuerto)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Cultivo '" + nombre + "' actualizado con éxito!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al actualizar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void showDeleteConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Confirmar Eliminación")
                .setMessage("¿Estás seguro de que deseas eliminar este cultivo? Esta acción no se puede deshacer.")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    deleteCultivoFromDatabase();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void deleteCultivoFromDatabase() {
        // ⬅️ CAMBIO: Llamada al Repositorio
        huertoRepository.deleteCultivo(cultivoId, isHuerto)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Cultivo eliminado permanentemente.", Toast.LENGTH_LONG).show();
                    finish(); // Cierra la actividad de detalle
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error al eliminar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}