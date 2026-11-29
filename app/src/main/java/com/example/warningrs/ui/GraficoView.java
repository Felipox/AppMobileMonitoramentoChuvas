package com.example.warningrs.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * HM-04: gráfico simples desenhado no Canvas (linha ou barras).
 * No Canvas o (0,0) é no canto de CIMA, então o eixo Y é "invertido".
 */
public class GraficoView extends View {

    private final Paint tintaDados = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tintaEixo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tintaTexto = new Paint(Paint.ANTI_ALIAS_FLAG);

    private List<Double> valores = new ArrayList<>(); // pode ter null (falha de leitura)
    private List<String> horarios = new ArrayList<>();
    private String unidade = "";
    private boolean barras = false;
    private int selecionado = -1;
    private final float dp;

    // esse construtor é obrigatório pra usar a View no XML
    public GraficoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        tintaDados.setColor(0xFF1976D2);
        tintaDados.setStrokeWidth(2 * dp);
        tintaEixo.setColor(0xFF9E9E9E);
        tintaEixo.setStrokeWidth(dp);
        tintaTexto.setColor(0xFF808080); // cinza aparece no tema claro e no escuro
        tintaTexto.setTextSize(11 * dp);
    }

    public void setDados(List<Double> valores, List<String> horarios, String unidade, boolean barras) {
        this.valores = valores;
        this.horarios = horarios;
        this.unidade = unidade;
        this.barras = barras;
        selecionado = -1;
        invalidate(); // chama o onDraw de novo
    }

    private float margemEsquerda() {
        return 48 * dp;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        Double min = null;
        Double max = null;
        for (Double v : valores) {
            if (v == null) continue;
            if (min == null || v < min) min = v;
            if (max == null || v > max) max = v;
        }
        if (max == null) {
            canvas.drawText("Sem dados no período", 16 * dp, getHeight() / 2f, tintaTexto);
            return;
        }

        // barra de chuva sempre começa no zero. No rio, não (senão a linha fica "reta")
        if (barras) min = 0.0;
        if (max - min < 0.01) max = min + 1; // evita divisão por zero

        float esquerda = margemEsquerda();
        float direita = getWidth() - 8 * dp;
        float cima = 20 * dp;
        float baixo = getHeight() - 22 * dp;
        float passo = (direita - esquerda) / valores.size();

        canvas.drawLine(esquerda, baixo, direita, baixo, tintaEixo);
        canvas.drawLine(esquerda, cima, esquerda, baixo, tintaEixo);
        canvas.drawText(formatar(max), 0, cima + 4 * dp, tintaTexto);
        canvas.drawText(formatar(min), 0, baixo, tintaTexto);
        canvas.drawText(unidade, 0, (cima + baixo) / 2, tintaTexto);

        Float xAnterior = null;
        Float yAnterior = null;
        for (int i = 0; i < valores.size(); i++) {
            Double v = valores.get(i);
            if (v == null) {
                // quebra a linha: não quero "inventar" um valor no buraco
                xAnterior = null;
                continue;
            }
            float x = esquerda + passo * i + passo / 2;
            // regra de três pra transformar o valor em posição na tela
            float y = (float) (baixo - (v - min) / (max - min) * (baixo - cima));

            if (barras) {
                canvas.drawRect(x - passo * 0.4f, y, x + passo * 0.4f, baixo, tintaDados);
            } else {
                canvas.drawCircle(x, y, 2 * dp, tintaDados);
                if (xAnterior != null) canvas.drawLine(xAnterior, yAnterior, x, y, tintaDados);
                xAnterior = x;
                yAnterior = y;
            }
        }

        // horário do primeiro e do último ponto
        canvas.drawText(horarios.get(0), esquerda, getHeight() - 6 * dp, tintaTexto);
        String ultimo = horarios.get(horarios.size() - 1);
        canvas.drawText(ultimo, direita - tintaTexto.measureText(ultimo),
                getHeight() - 6 * dp, tintaTexto);

        // valor do ponto que o usuário tocou
        if (selecionado >= 0 && selecionado < valores.size()) {
            float x = esquerda + passo * selecionado + passo / 2;
            canvas.drawLine(x, cima, x, baixo, tintaEixo);
            Double v = valores.get(selecionado);
            String texto = horarios.get(selecionado) + ": "
                    + (v == null ? "sem dado" : formatar(v) + " " + unidade);
            canvas.drawText(texto, esquerda + 8 * dp, 12 * dp, tintaTexto);
        }
    }

    private String formatar(double valor) {
        return String.format(new Locale("pt", "BR"), "%.2f", valor);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (valores.isEmpty()) return false;
        if (event.getAction() == MotionEvent.ACTION_DOWN
                || event.getAction() == MotionEvent.ACTION_MOVE) {
            float passo = (getWidth() - 8 * dp - margemEsquerda()) / valores.size();
            int i = (int) ((event.getX() - margemEsquerda()) / passo);
            selecionado = Math.max(0, Math.min(i, valores.size() - 1));
            invalidate();
        }
        return true;
    }
}
