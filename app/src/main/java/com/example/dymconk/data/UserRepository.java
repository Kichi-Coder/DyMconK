package com.example.dymconk.data;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * Repositorio central para manejar todas las operaciones de datos del usuario
 * con Firebase (Authentication y Firestore).
 */
public class UserRepository {

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private final String COLLECTION_USERS = "users";

    public UserRepository() {
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
    }

    /**
     * Obtiene el usuario actualmente autenticado.
     */
    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    /**
     * Cierra la sesión del usuario en Firebase.
     */
    public void signOut() {
        auth.signOut();
    }

    // ------------------------------------------------------------------------
    // MÉTODOS DE AUTENTICACIÓN Y REGISTRO
    // ------------------------------------------------------------------------

    /**
     * Inicia sesión del usuario con email y contraseña.
     */
    public Task<AuthResult> signIn(String email, String password) {
        return auth.signInWithEmailAndPassword(email, password);
    }

    /**
     * Inicia sesión usando credenciales de Google.
     */
    public Task<AuthResult> signInWithGoogleCredential(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        return auth.signInWithCredential(credential);
    }

    /**
     * Registra un nuevo usuario en Firebase Auth y guarda su perfil inicial en Firestore.
     * @return Task<Void> que se completa cuando los datos del perfil se han guardado.
     */
    public Task<Void> registerUser(String nombre, String email, int edad, String password) {
        // 1. Crear usuario en Authentication
        return auth.createUserWithEmailAndPassword(email, password)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }

                    // 2. Obtener el usuario y preparar los datos de Firestore
                    FirebaseUser user = task.getResult().getUser();
                    if (user != null) {
                        Map<String, Object> userData = new HashMap<>();
                        userData.put("userId", user.getUid());
                        userData.put("nombre", nombre);
                        userData.put("email", email);
                        userData.put("edad", edad);
                        userData.put("fechaRegistro", Timestamp.now());

                        // 3. Guardar en Firestore y devolver la Tarea
                        return db.collection(COLLECTION_USERS)
                                .document(user.getUid())
                                .set(userData);
                    }
                    return Tasks.forException(new IllegalStateException("Usuario de Firebase nulo después del registro."));
                });
    }

    /**
     * Envía un correo de restablecimiento de contraseña.
     */
    public Task<Void> sendPasswordResetEmail(String email) {
        return auth.sendPasswordResetEmail(email);
    }


    // ------------------------------------------------------------------------
    // MÉTODOS DE PERFIL Y DATOS
    // ------------------------------------------------------------------------

    /**
     * Carga los datos adicionales del usuario (nombre, edad, fotoUrl) desde Firestore.
     */
    public Task<DocumentSnapshot> getUserProfile(String userId) {
        return db.collection(COLLECTION_USERS)
                .document(userId)
                .get();
    }

    /**
     * Actualiza los datos del perfil del usuario en Firestore.
     */
    public Task<Void> updateProfileData(String userId, Map<String, Object> updates) {
        return db.collection(COLLECTION_USERS)
                .document(userId)
                .update(updates);
    }

    /**
     * Actualiza el email de autenticación del usuario.
     */
    public Task<Void> updateAuthEmail(String newEmail) {
        FirebaseUser user = getCurrentUser();
        if (user != null) {
            return user.updateEmail(newEmail);
        }
        return Tasks.forException(new IllegalStateException("No hay usuario autenticado para actualizar el email."));
    }
}