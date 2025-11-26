package com.example.dymconk.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.dymconk.R;
import com.example.dymconk.data.HuertoRepository; // ⬅️ CAMBIO CLAVE: Repositorio
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks; // Necesario para Tasks.whenAll
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Activity que muestra la lista de plantas y huertos del usuario
 * Utiliza HuertoRepository para cargar los datos
 */
public class ListaCultivosActivity extends AppCompatActivity {

    // --- CLASE INTERNA PARA ALMACENAR DATOS CLAVE ---
    private static class CultivoItem {
        String firebaseId;
        String displayText;
        boolean isHuerto;

        public CultivoItem(String firebaseId, String displayText, boolean isHuerto) {
            this.firebaseId = firebaseId;
            this.displayText = displayText;
            this.isHuerto = isHuerto;
        }

        @Override
        public String toString() {
            return displayText;
        }
    }
    // --- FIN CLASE INTERNA ---

    // ⬅️ CAMBIO: Usamos Repositorio
    private HuertoRepository huertoRepository;

    private ListView listViewCultivos;
    private LinearLayout tvListaVacia;
    private TextView tvContador;
    private ImageButton btnVolver;
    private ImageButton btnBuscar;
    private MaterialButton btnAgregarPrimero;
    private FloatingActionButton fabAgregar;

    private List<CultivoItem> listaCultivosItems;
    private ArrayAdapter<CultivoItem> adapter;
    private List<CultivoItem> listaCultivosCompleta;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lista_cultivos);

        // ⬅️ CAMBIO: Inicializar Repositorio
        huertoRepository = new HuertoRepository();

        initViews();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recargar datos cada vez que la actividad vuelve a ser visible
        cargarDatosDesdeFirebase();
    }

    private void initViews() {
        listViewCultivos = findViewById(R.id.listViewCultivos);
        tvListaVacia = findViewById(R.id.tvListaVacia);
        tvContador = findViewById(R.id.tvContador);
        btnVolver = findViewById(R.id.btnVolver);
        btnBuscar = findViewById(R.id.btnBuscar);
        btnAgregarPrimero = findViewById(R.id.btnAgregarPrimero);
        fabAgregar = findViewById(R.id.fabAgregar);

        listaCultivosItems = new ArrayList<>();
        listaCultivosCompleta = new ArrayList<>();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listaCultivosItems);
        listViewCultivos.setAdapter(adapter);
    }

    private void setupListeners() {
        btnVolver.setOnClickListener(v -> finish());
        btnAgregarPrimero.setOnClickListener(v -> mostrarOpcionesAgregar());
        fabAgregar.setOnClickListener(v -> mostrarOpcionesAgregar());
        btnBuscar.setOnClickListener(v -> mostrarDialogoBusqueda());

        listViewCultivos.setOnItemClickListener((parent, view, position, id) -> {
            CultivoItem selectedItem = listaCultivosItems.get(position);
            Intent intent = new Intent(this, DetalleActivity.class);
            intent.putExtra("CULTIVO_ID", selectedItem.firebaseId);
            intent.putExtra("IS_HUERTO", selectedItem.isHuerto);
            startActivity(intent);
            Toast.makeText(this, "Cargando detalle de: " + selectedItem.displayText, Toast.LENGTH_SHORT).show();
        });
    }

    // --- IMPLEMENTACIÓN DE BÚSQUEDA (Sin cambios) ---

    private void mostrarDialogoBusqueda() {
        final EditText input = new EditText(this);
        input.setHint(R.string.buscar); // Asumiendo que el String R.string.buscar existe
        input.setSingleLine(true);

        new AlertDialog.Builder(this)
                .setTitle("Buscar Cultivo")
                .setMessage("Introduce el nombre de la planta o huerto:")
                .setView(input)
                .setPositiveButton("Buscar", (dialog, which) -> {
                    String query = input.getText().toString().trim();
                    aplicarFiltro(query);
                })
                .setNegativeButton("Cancelar", null)
                .setNeutralButton("Mostrar Todos", (dialog, which) -> aplicarFiltro(""))
                .show();
    }

    private void aplicarFiltro(String query) {
        listaCultivosItems.clear();

        if (query.isEmpty()) {
            listaCultivosItems.addAll(listaCultivosCompleta);
            Toast.makeText(this, "Mostrando todos los cultivos.", Toast.LENGTH_SHORT).show();
        } else {
            String lowerCaseQuery = query.toLowerCase(Locale.getDefault());
            for (CultivoItem item : listaCultivosCompleta) {
                if (item.displayText.toLowerCase(Locale.getDefault()).contains(lowerCaseQuery)) {
                    listaCultivosItems.add(item);
                }
            }
            Toast.makeText(this, "Resultados para: " + query, Toast.LENGTH_SHORT).show();
        }

        actualizarVista();
    }

    // --- CARGAR DATOS DESDE FIREBASE (USANDO REPOSITORIO) ---

    private void cargarDatosDesdeFirebase() {
        // Limpiar ambas listas antes de cargar
        listaCultivosItems.clear();
        listaCultivosCompleta.clear();

        // 1. Obtener las tareas de carga del Repositorio
        Task<QuerySnapshot> taskPlantas = huertoRepository.getAllPlantas(); // ⬅️ CAMBIO
        Task<QuerySnapshot> taskHuertos = huertoRepository.getAllHuertos(); // ⬅️ CAMBIO

        // 2. Usar Tasks.whenAllSuccess para esperar ambas tareas
        Tasks.whenAllSuccess(taskPlantas, taskHuertos)
                .addOnSuccessListener(results -> {
                    // Resultados es una lista de los resultados de las tareas, en el orden en que se pasaron
                    QuerySnapshot snapshotPlantas = (QuerySnapshot) results.get(0);
                    QuerySnapshot snapshotHuertos = (QuerySnapshot) results.get(1);

                    // Procesar Plantas
                    procesarSnapshot(snapshotPlantas, false);
                    // Procesar Huertos
                    procesarSnapshot(snapshotHuertos, true);

                    // 3. Después de procesar ambos, actualizar la vista
                    actualizarVistaDespuesDeCarga();
                })
                .addOnFailureListener(e -> {
                    // Manejo centralizado de errores (incluyendo error de autenticación del Repositorio)
                    Toast.makeText(this, "Error al cargar datos: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    actualizarVistaDespuesDeCarga(); // Mostrar lista vacía si hay error
                });
    }

    private void procesarSnapshot(QuerySnapshot snapshot, boolean isHuerto) {
        if (snapshot == null) return;

        for (QueryDocumentSnapshot document : snapshot) {
            String firebaseId = document.getId();
            String nombre = document.getString("nombre");
            String displayText;

            if (isHuerto) {
                String dimension = document.getString("dimension");
                String fechaSiembra = document.getString("fechaSiembra");
                displayText = String.format("🌾 %s | %s | Siembra: %s", nombre, dimension, fechaSiembra);
            } else {
                String lugar = document.getString("lugar");
                String tamano = document.getString("tamano");
                displayText = String.format("🌱 %s | %s | %s", nombre, lugar, tamano);
            }

            listaCultivosCompleta.add(new CultivoItem(firebaseId, displayText, isHuerto));
        }
    }

    private void actualizarVistaDespuesDeCarga() {
        listaCultivosItems.clear();
        listaCultivosItems.addAll(listaCultivosCompleta);
        actualizarVista();
    }

    private void actualizarVista() {
        adapter.notifyDataSetChanged();

        if (listaCultivosItems.isEmpty()) {
            listViewCultivos.setVisibility(View.GONE);
            tvListaVacia.setVisibility(View.VISIBLE);
            fabAgregar.setVisibility(View.VISIBLE);
            tvContador.setText(R.string.contador_plantas); // Asegúrate que este String exista
        } else {
            tvListaVacia.setVisibility(View.GONE);
            listViewCultivos.setVisibility(View.VISIBLE);
            fabAgregar.setVisibility(View.VISIBLE);
            tvContador.setText(getString(R.string.x_cultivos_registrados, listaCultivosItems.size())); // Asegúrate que este String exista
        }
    }

    // --- NAVEGACIÓN (Sin cambios) ---
    private void mostrarOpcionesAgregar() {
        new AlertDialog.Builder(this)
                .setTitle("¿Qué deseas agregar?")
                .setItems(new String[]{"🌱 Planta", "🌾 Huerto"}, (dialog, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(this, RegistroPlantaActivity.class);
                        startActivity(intent);
                    } else {
                        Intent intent = new Intent(this, RegistroHuertoActivity.class);
                        startActivity(intent);
                    }
                })
                .show();
    }
}