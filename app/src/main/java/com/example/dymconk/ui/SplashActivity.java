package com.example.dymconk.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.example.dymconk.R;

// Importaciones de animación simplificadas para mantener el foco en la funcionalidad
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.animation.ValueAnimator;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 3500;
    private static final String PREF_NAME = "AppPrefs";
    private static final String KEY_LOGGED_IN = "USER_LOGGED_IN";

    // ... (Declaración de tus vistas) ...
    private View circleOuter, circleMiddle, iconContainer;
    private View techDot1, techDot2, techDot3, techDot4;
    private ImageView plantIcon;
    private TextView appName, subtitle, version;
    private View loadingContainer;
    private ProgressBar loadingProgress;

    // Bandera para indicar cuándo el contenido está visualmente listo
    private boolean isContentReady = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        // 1. LLAMADA A LA API OFICIAL (Debe ser la primera línea)
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);

        // 🔥 CORRECCIÓN CLAVE: Mantiene el splash del sistema (fondo verde) visible
        // hasta que isContentReady sea true.
        splashScreen.setKeepOnScreenCondition(() -> !isContentReady);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // 3. Indica que el contenido del layout ya está cargado y listo para animar.
        isContentReady = true;

        // Deshabilitar botón back
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // No hacer nada durante el splash
            }
        });

        initViews();
        startAnimations();

        // 4. Lógica de navegación con el retraso de tu animación
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent nextIntent;
            if (isUserLoggedIn()) {
                nextIntent = new Intent(SplashActivity.this, MainActivity.class);
            } else {
                nextIntent = new Intent(SplashActivity.this, AuthActivity.class);
            }

            startActivity(nextIntent);
            finish();
            // Eliminamos overridePendingTransition para evitar colisiones de animación
        }, SPLASH_DURATION);
    }

    // --- (El resto de tus métodos initViews, startAnimations, etc., se mantienen sin cambios) ---
    // Pega el resto de tus métodos aquí (isUserLoggedIn, initViews, startAnimations, animatePulseCircles, etc.)
    private boolean isUserLoggedIn() {
        SharedPreferences sharedPref = getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return sharedPref.getBoolean(KEY_LOGGED_IN, false);
    }
    // ... (Mantén el resto de los métodos privados initViews, startAnimations, etc., aquí) ...

    private void initViews() {
        circleOuter = findViewById(R.id.circle_outer);
        circleMiddle = findViewById(R.id.circle_middle);
        iconContainer = findViewById(R.id.icon_container);
        techDot1 = findViewById(R.id.tech_dot_1);
        techDot2 = findViewById(R.id.tech_dot_2);
        techDot3 = findViewById(R.id.tech_dot_3);
        techDot4 = findViewById(R.id.tech_dot_4);
        plantIcon = findViewById(R.id.plant_icon);
        appName = findViewById(R.id.app_name);
        subtitle = findViewById(R.id.subtitle);
        version = findViewById(R.id.version);
        loadingContainer = findViewById(R.id.loading_container);
        loadingProgress = findViewById(R.id.loading_progress);
    }

    private void startAnimations() {
        // Animación de círculos de pulso
        animatePulseCircles();

        // Animación del contenedor del icono
        ObjectAnimator iconContainerFade = ObjectAnimator.ofFloat(iconContainer, "alpha", 0f, 1f);
        iconContainerFade.setDuration(800);
        iconContainerFade.setStartDelay(200);

        ObjectAnimator iconContainerScale = ObjectAnimator.ofFloat(iconContainer, "scaleX", 0.5f, 1.05f, 1f);
        iconContainerScale.setDuration(1000);
        iconContainerScale.setStartDelay(200);
        iconContainerScale.setInterpolator(new OvershootInterpolator(0.5f));

        ObjectAnimator iconContainerScaleY = ObjectAnimator.ofFloat(iconContainer, "scaleY", 0.5f, 1.05f, 1f);
        iconContainerScaleY.setDuration(1000);
        iconContainerScaleY.setStartDelay(200);
        iconContainerScaleY.setInterpolator(new OvershootInterpolator(0.5f));

        AnimatorSet iconSet = new AnimatorSet();
        iconSet.playTogether(iconContainerFade, iconContainerScale, iconContainerScaleY);
        iconSet.start();

        // Animación de flotación del icono
        new Handler(Looper.getMainLooper()).postDelayed(this::animateFloatingIcon, 800);

        // Animación de puntos tech (parpadeo secuencial)
        animateTechDots();

        // Animación del nombre
        ObjectAnimator nameFade = ObjectAnimator.ofFloat(appName, "alpha", 0f, 1f);
        nameFade.setDuration(700);
        nameFade.setStartDelay(900);

        ObjectAnimator nameTranslate = ObjectAnimator.ofFloat(appName, "translationY", 30f, 0f);
        nameTranslate.setDuration(700);
        nameTranslate.setStartDelay(900);
        nameTranslate.setInterpolator(new DecelerateInterpolator());

        AnimatorSet nameSet = new AnimatorSet();
        nameSet.playTogether(nameFade, nameTranslate);
        nameSet.start();

        // Animación del subtítulo
        ObjectAnimator subtitleFade = ObjectAnimator.ofFloat(subtitle, "alpha", 0f, 1f);
        subtitleFade.setDuration(600);
        subtitleFade.setStartDelay(1200);
        subtitleFade.start();

        // Animación de la barra de carga
        ObjectAnimator loadingFade = ObjectAnimator.ofFloat(loadingContainer, "alpha", 0f, 1f);
        loadingFade.setDuration(500);
        loadingFade.setStartDelay(1500);
        loadingFade.start();

        // Progreso de carga
        new Handler(Looper.getMainLooper()).postDelayed(this::animateLoadingProgress, 1600);

        // Animación de versión
        ObjectAnimator versionFade = ObjectAnimator.ofFloat(version, "alpha", 0f, 0.6f);
        versionFade.setDuration(500);
        versionFade.setStartDelay(1800);
        versionFade.start();
    }

    private void animatePulseCircles() {
        // Círculo exterior
        ObjectAnimator pulseOuter = ObjectAnimator.ofFloat(circleOuter, "scaleX", 1f, 1.15f, 1f);
        pulseOuter.setDuration(3000);
        pulseOuter.setRepeatCount(ObjectAnimator.INFINITE);
        pulseOuter.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseOuter.start();

        ObjectAnimator pulseOuterY = ObjectAnimator.ofFloat(circleOuter, "scaleY", 1f, 1.15f, 1f);
        pulseOuterY.setDuration(3000);
        pulseOuterY.setRepeatCount(ObjectAnimator.INFINITE);
        pulseOuterY.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseOuterY.start();

        ObjectAnimator pulseOuterAlpha = ObjectAnimator.ofFloat(circleOuter, "alpha", 0.3f, 0.15f, 0.3f);
        pulseOuterAlpha.setDuration(3000);
        pulseOuterAlpha.setRepeatCount(ObjectAnimator.INFINITE);
        pulseOuterAlpha.start();

        // Círculo medio
        ObjectAnimator pulseMiddle = ObjectAnimator.ofFloat(circleMiddle, "scaleX", 1f, 1.2f, 1f);
        pulseMiddle.setDuration(3000);
        pulseMiddle.setStartDelay(1000);
        pulseMiddle.setRepeatCount(ObjectAnimator.INFINITE);
        pulseMiddle.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseMiddle.start();

        ObjectAnimator pulseMiddleY = ObjectAnimator.ofFloat(circleMiddle, "scaleY", 1f, 1.2f, 1f);
        pulseMiddleY.setDuration(3000);
        pulseMiddleY.setStartDelay(1000);
        pulseMiddleY.setRepeatCount(ObjectAnimator.INFINITE);
        pulseMiddleY.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseMiddleY.start();
    }

    private void animateFloatingIcon() {
        ObjectAnimator floatAnim = ObjectAnimator.ofFloat(plantIcon, "translationY", 0f, -10f, 0f);
        floatAnim.setDuration(2500);
        floatAnim.setRepeatCount(ObjectAnimator.INFINITE);
        floatAnim.setInterpolator(new AccelerateDecelerateInterpolator());
        floatAnim.start();
    }

    private void animateTechDots() {
        animateDotBlink(techDot1, 600, 0);
        animateDotBlink(techDot2, 600, 500);
        animateDotBlink(techDot3, 600, 1000);
        animateDotBlink(techDot4, 600, 1500);
    }

    private void animateDotBlink(View dot, long duration, long delay) {
        ObjectAnimator fadeIn = ObjectAnimator.ofFloat(dot, "alpha", 0f, 1f);
        fadeIn.setDuration(duration);
        fadeIn.setStartDelay(delay);
        fadeIn.start();

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            ObjectAnimator blink = ObjectAnimator.ofFloat(dot, "alpha", 1f, 0.3f, 1f);
            blink.setDuration(2000);
            blink.setRepeatCount(ObjectAnimator.INFINITE);
            blink.start();

            ObjectAnimator scale = ObjectAnimator.ofFloat(dot, "scaleX", 1f, 0.8f, 1f);
            scale.setDuration(2000);
            scale.setRepeatCount(ObjectAnimator.INFINITE);
            scale.start();

            ObjectAnimator scaleY = ObjectAnimator.ofFloat(dot, "scaleY", 1f, 0.8f, 1f);
            scaleY.setDuration(2000);
            scaleY.setRepeatCount(ObjectAnimator.INFINITE);
            scaleY.start();
        }, delay + duration);
    }

    private void animateLoadingProgress() {
        ValueAnimator progressAnim = ValueAnimator.ofInt(0, 100);
        progressAnim.setDuration(1800);
        progressAnim.setInterpolator(new AccelerateDecelerateInterpolator());
        progressAnim.addUpdateListener(animation -> {
            int progress = (int) animation.getAnimatedValue();
            loadingProgress.setProgress(progress);
        });
        progressAnim.start();
    }
}