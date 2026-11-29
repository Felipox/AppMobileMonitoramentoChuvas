package com.example.warningrs.ui;

import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.warningrs.R;

// Esse código das bordas estava na MainActivity. Trouxe pra cá
// pra não copiar e colar em todas as telas.
public abstract class BaseActivity extends AppCompatActivity {

    protected void montarTela(int layout) {
        EdgeToEdge.enable(this);
        setContentView(layout);
        View raiz = findViewById(R.id.main);
        // guardo o padding do XML pra somar com o das barras do sistema
        int esquerda = raiz.getPaddingLeft();
        int cima = raiz.getPaddingTop();
        int direita = raiz.getPaddingRight();
        int baixo = raiz.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(esquerda + barras.left, cima + barras.top,
                    direita + barras.right, baixo + barras.bottom);
            return insets;
        });
    }
}
