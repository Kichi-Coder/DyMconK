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

public class HuertoRepository {

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;

    // Nombres de colecciones (Deben coincidir con Firebase)
    private final String COLLECTION_USERS = "users";
    private final String COLLECTION_HUERTOS = "huertos";
    private final String SUBCOLLECTION_PLANTAS = "plantas";

    public HuertoRepository() {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    // ------------------------------------------------------------------------
    // MÉTODOS DE SOPORTE
    // ------------------------------------------------------------------------

    private CollectionReference getHuertosCollection() throws IllegalStateException {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            return db.collection(COLLECTION_USERS)
                    .document(user.getUid())
                    .collection(COLLECTION_HUERTOS);
        }
        throw new IllegalStateException("Usuario no autenticado.");
    }

    private CollectionReference getPlantaCollection() throws IllegalStateException {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            return db.collection(COLLECTION_USERS)
                    .document(user.getUid())
                    .collection(SUBCOLLECTION_PLANTAS);
        }
        throw new IllegalStateException("Usuario no autenticado.");
    }

    private DocumentReference getCultivoDocument(String cultivoId, boolean isHuerto) throws IllegalStateException {
        if (isHuerto) {
            return getHuertosCollection().document(cultivoId);
        } else {
            return getPlantaCollection().document(cultivoId);
        }
    }

    // ------------------------------------------------------------------------
    // MÉTODOS CRUD
    // ------------------------------------------------------------------------

    public Task<DocumentSnapshot> getCultivoById(String cultivoId, boolean isHuerto) {
        try {
            return getCultivoDocument(cultivoId, isHuerto).get();
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    public Task<Void> updateCultivo(String cultivoId, Map<String, Object> updateData, boolean isHuerto) {
        try {
            return getCultivoDocument(cultivoId, isHuerto).update(updateData);
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    public Task<Void> deleteCultivo(String cultivoId, boolean isHuerto) {
        try {
            return getCultivoDocument(cultivoId, isHuerto).delete();
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    public Task<QuerySnapshot> getAllHuertos() {
        try {
            return getHuertosCollection().get();
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    // ⚠️ CAMBIO IMPORTANTE AQUÍ: Acepta 'Object' en lugar de 'Map'
    public Task<DocumentReference> addHuerto(Object huerto) {
        try {
            return getHuertosCollection().add(huerto);
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    public Task<QuerySnapshot> getAllPlantas() {
        try {
            return getPlantaCollection().get();
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    // ⚠️ CAMBIO IMPORTANTE AQUÍ: Acepta 'Object' en lugar de 'Map'
    // Esto soluciona el error rojo que te salía
    public Task<DocumentReference> addPlanta(Object planta) {
        try {
            return getPlantaCollection().add(planta);
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }

    public Task<QuerySnapshot> getPlantsForHuerto(String huertoId) {
        try {
            return getHuertosCollection().document(huertoId)
                    .collection(SUBCOLLECTION_PLANTAS)
                    .get();
        } catch (IllegalStateException e) {
            return Tasks.forException(e);
        }
    }
}