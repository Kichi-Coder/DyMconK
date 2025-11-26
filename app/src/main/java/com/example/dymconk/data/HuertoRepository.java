package com.example.dymconk.data;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.Map;

/**
 * Repositorio central para manejar todas las operaciones CRUD (Crear, Leer, Actualizar, Borrar)
 * relacionadas con Huertos y Plantas en Firebase Firestore.
 * Sigue la estructura: users/{userId}/huertos y users/{userId}/plantas.
 */
public class HuertoRepository {

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;
    private final String COLLECTION_USERS = "users";
    private final String COLLECTION_HUERTOS = "huertos";
    private final String SUBCOLLECTION_PLANTAS = "plantas";

    public HuertoRepository() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    // ------------------------------------------------------------------------
    // MÉTODOS DE SOPORTE Y REFERENCIA
    // ------------------------------------------------------------------------

    /**
     * Obtiene la referencia a la colección de huertos del usuario actual.
     * @throws IllegalStateException Si no hay un usuario autenticado.
     */
    private CollectionReference getHuertosCollection() throws IllegalStateException {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            return db.collection(COLLECTION_USERS)
                    .document(user.getUid())
                    .collection(COLLECTION_HUERTOS);
        }
        throw new IllegalStateException("Usuario no autenticado. No se puede acceder a huertos.");
    }

    /**
     * Obtiene la referencia a la colección de plantas del usuario actual (a nivel de usuario).
     * @throws IllegalStateException Si no hay un usuario autenticado.
     */
    private CollectionReference getPlantaCollection() throws IllegalStateException {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            return db.collection(COLLECTION_USERS)
                    .document(user.getUid())
                    .collection(SUBCOLLECTION_PLANTAS);
        }
        throw new IllegalStateException("Usuario no autenticado. No se puede acceder a plantas.");
    }

    /**
     * Obtiene la referencia del documento del cultivo (Huerto o Planta) por su ID.
     * @param cultivoId ID del documento.
     * @param isHuerto true si es Huerto (colección 'huertos'), false si es Planta (colección 'plantas').
     * @throws IllegalStateException Si no hay usuario autenticado.
     */
    private DocumentReference getCultivoDocument(String cultivoId, boolean isHuerto) throws IllegalStateException {
        if (isHuerto) {
            return getHuertosCollection().document(cultivoId);
        } else {
            return getPlantaCollection().document(cultivoId);
        }
    }

    // ------------------------------------------------------------------------
    // MÉTODOS CRUD GENERALES (DetalleActivity)
    // ------------------------------------------------------------------------

    /**
     * Carga los datos de un cultivo específico por su ID.
     */
    public Task<DocumentSnapshot> getCultivoById(String cultivoId, boolean isHuerto) {
        try {
            return getCultivoDocument(cultivoId, isHuerto).get();
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    /**
     * Actualiza los datos de un cultivo existente.
     */
    public Task<Void> updateCultivo(String cultivoId, Map<String, Object> updateData, boolean isHuerto) {
        try {
            return getCultivoDocument(cultivoId, isHuerto).update(updateData);
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    /**
     * Elimina un cultivo específico.
     */
    public Task<Void> deleteCultivo(String cultivoId, boolean isHuerto) {
        try {
            return getCultivoDocument(cultivoId, isHuerto).delete();
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }


    // ------------------------------------------------------------------------
    // MÉTODOS ESPECÍFICOS (Registro y Listado)
    // ------------------------------------------------------------------------

    /**
     * Recupera todos los huertos del usuario actual.
     */
    public Task<QuerySnapshot> getAllHuertos() {
        try {
            return getHuertosCollection().get();
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    /**
     * Agrega un nuevo huerto (DocumentReference es necesario para obtener el ID).
     */
    public Task<DocumentReference> addHuerto(Map<String, Object> huertoData) {
        try {
            return getHuertosCollection().add(huertoData);
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    /**
     * Recupera todas las plantas del usuario actual (Colección principal).
     */
    public Task<QuerySnapshot> getAllPlantas() {
        try {
            return getPlantaCollection().get();
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    /**
     * Agrega una nueva planta (DocumentReference es necesario para obtener el ID).
     */
    public Task<DocumentReference> addPlanta(Map<String, Object> plantaData) {
        try {
            return getPlantaCollection().add(plantaData);
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    /**
     * Recupera todas las plantas de un huerto específico (si están anidadas).
     */
    public Task<QuerySnapshot> getPlantsForHuerto(String huertoId) {
        try {
            // users/{userId}/huertos/{huertoId}/plantas
            return getHuertosCollection().document(huertoId)
                    .collection(SUBCOLLECTION_PLANTAS)
                    .get();
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }
}