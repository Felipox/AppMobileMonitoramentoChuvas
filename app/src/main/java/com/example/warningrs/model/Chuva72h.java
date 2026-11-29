package com.example.warningrs.model;

// Resultado do cálculo do mm72
public class Chuva72h {
    public final Double mm;     // null = nenhuma leitura
    public final int leituras;  // quantas horas tinham dado (o ideal é perto de 72)

    public Chuva72h(Double mm, int leituras) {
        this.mm = mm;
        this.leituras = leituras;
    }

    // deixo uma folga de 2 horas porque o último bloco pode ainda não ter chegado
    public boolean isIncompleto() {
        return leituras < 70;
    }
}
