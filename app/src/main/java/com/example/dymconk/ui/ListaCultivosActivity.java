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
import com.example.dymconk.data.HuertoRepository;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Activity que muestra la lista de plantas y huertos del usuario
 * CORREGIDO: Soluciona NullPointerException y problema de Modo Oscuro.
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

        huertoRepository = new HuertoRepository();

        initViews();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarDatosDesdeFirebase();
    }

    private void initViews() {
        // 1. Encontrar las vistas (IMPORTANTE: No borrar estas líneas)
        listViewCultivos = findViewById(R.id.listViewCultivos);
        tvListaVacia = findViewById(R.id.tvListaVacia);
        tvContador = findViewById(R.id.tvContador);
        btnVolver = findViewById(R.id.btnVolver);
        btnBuscar = findViewById(R.id.btnBuscar);
        btnAgregarPrimero = findViewById(R.id.btnAgregarPrimero);
        fabAgregar = findViewById(R.id.fabAgregar);

        // 2. Inicializar listas
        listaCultivosItems = new ArrayList<>();
        listaCultivosCompleta = new ArrayList<>();

        // 3. Configurar adaptador con diseño personalizado (item_cultivo_lista)
        // Esto arregla el problema de las letras invisibles en modo oscuro
        adapter = new ArrayAdapter<>(
                this,
                R.layout.item_cultivo_lista, // Tu XML de la fila
                R.id.tvNombreCultivo,        // El ID del TextView dentro de ese XML
                listaCultivosItems
        );

        // 4. Asignar adaptador (Ahora listViewCultivos NO es null)
        listViewCultivos.setAdapter(adapter);
    }

    private void setupListeners() {
        if (btnVolver != null) btnVolver.setOnClickListener(v -> finish());

        // Botones para agregar
        if (btnAgregarPrimero != null) btnAgregarPrimero.setOnClickListener(v -> mostrarOpcionesAgregar());
        if (fabAgregar != null) fabAgregar.setOnClickListener(v -> mostrarOpcionesAgregar());

        // Botón buscar
        if (btnBuscar != null) btnBuscar.setOnClickListener(v -> mostrarDialogoBusqueda());

        // Clic en la lista para ver detalle
        listViewCultivos.setOnItemClickListener((parent, view, position, id) -> {
            CultivoItem selectedItem = listaCultivosItems.get(position);
            Intent intent = new Intent(this, DetalleActivity.class);
            intent.putExtra("CULTIVO_ID", selectedItem.firebaseId);
            intent.putExtra("IS_HUERTO", selectedItem.isHuerto);
            startActivity(intent);
        });
    }

    // --- CARGAR DATOS ---

    private void cargarDatosDesdeFirebase() {
        // Limpiar
        listaCultivosItems.clear();
        listaCultivosCompleta.clear();

        Task<QuerySnapshot> taskPlantas = huertoRepository.getAllPlantas();
        Task<QuerySnapshot> taskHuertos = huertoRepository.getAllHuertos();

        Tasks.whenAllSuccess(taskPlantas, taskHuertos)
                .addOnSuccessListener(results -> {
                    QuerySnapshot snapshotPlantas = (QuerySnapshot) results.get(0);
                    QuerySnapshot snapshotHuertos = (QuerySnapshot) results.get(1);

                    procesarSnapshot(snapshotPlantas, false);
                    procesarSnapshot(snapshotHuertos, true);

                    actualizarVistaDespuesDeCarga();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error cargando datos: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    actualizarVistaDespuesDeCarga();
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
            tvContador.setText("0 cultivos");
        } else {
            tvListaVacia.setVisibility(View.GONE);
            listViewCultivos.setVisibility(View.VISIBLE);
            tvContador.setText(listaCultivosItems.size() + " cultivos registrados");
        }
    }

    // --- NAVEGACIÓN Y BÚSQUEDA ---

    private void mostrarOpcionesAgregar() {
        new AlertDialog.Builder(this)
                .setTitle("¿Qué deseas agregar?")
                .setItems(new String[]{"🌱 Planta", "🌾 Huerto"}, (dialog, which) -> {
                    if (which == 0) {
                        startActivity(new Intent(this, RegistroPlantaActivity.class));
                    } else {
                        startActivity(new Intent(this, RegistroHuertoActivity.class));
                    }
                })
                .show();
    }

    private void mostrarDialogoBusqueda() {
        final EditText input = new EditText(this);
        input.setHint("Nombre de planta o huerto");
        input.setSingleLine(true);

        new AlertDialog.Builder(this)
                .setTitle("Buscar Cultivo")
                .setView(input)
                .setPositiveButton("Buscar", (dialog, which) -> {
                    String query = input.getText().toString().trim();
                    aplicarFiltro(query);
                })
                .setNegativeButton("Cancelar", null)
                .setNeutralButton("Ver Todos", (dialog, which) -> aplicarFiltro(""))
                .show();
    }

    private void aplicarFiltro(String query) {
        listaCultivosItems.clear();
        if (query.isEmpty()) {
            listaCultivosItems.addAll(listaCultivosCompleta);
        } else {
            String lowerCaseQuery = query.toLowerCase(Locale.getDefault());
            for (CultivoItem item : listaCultivosCompleta) {
                if (item.displayText.toLowerCase(Locale.getDefault()).contains(lowerCaseQuery)) {
                    listaCultivosItems.add(item);
                }
            }
        }
        actualizarVista();
    }
}