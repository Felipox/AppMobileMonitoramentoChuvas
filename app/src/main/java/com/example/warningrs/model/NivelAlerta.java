package com.example.warningrs.model;

/**
 * Níveis de alerta por chuva acumulada (tabela do enunciado).
 * Virou enum porque são só alguns valores fixos.
 *
 * A ordem aqui IMPORTA: do menos grave para o mais grave.
 * O método maior() usa essa ordem pra comparar.
 */
public enum NivelAlerta {
    SEM_DADOS("Sem dados", 0xFF757575),
    NORMAL("Normal", 0xFF2E7D32),
    ATENCAO("Atenção", 0xFFF9A825),
    ALERTA("Alerta", 0xFFEF6C00),
    EMERGENCIA("Emergência", 0xFFC62828);

    public final String texto;
    public final int cor; // formato 0xAARRGGBB

    NivelAlerta(String texto, int cor) {
        this.texto = texto;
        this.cor = cor;
    }

    /**
     * Basta UMA condição ser verdadeira. Por isso começo testando do nível
     * mais alto: o primeiro que bater já é o maior nível atingido.
     * Qualquer um dos valores pode ser null (estação sem leitura).
     */
    public static NivelAlerta porChuva(Double mm24, Double mm48, Double mm72) {
        if (atingiu(mm24, 80) || atingiu(mm48, 100) || atingiu(mm72, 120)) return EMERGENCIA;
        if (atingiu(mm24, 50) || atingiu(mm48, 70) || atingiu(mm72, 90)) return ALERTA;
        if (atingiu(mm24, 30) || atingiu(mm48, 50) || atingiu(mm72, 60)) return ATENCAO;

        // cuidado: sem leitura NÃO é a mesma coisa que "normal"
        // (o mm72 é opcional porque ele é calculado à parte)
        if (mm24 == null || mm48 == null) return SEM_DADOS;
        return NORMAL;
    }

    private static boolean atingiu(Double valor, double limite) {
        return valor != null && valor >= limite;
    }

    /**
     * Converte o status do rio que vem da API (0 a 3).
     * O 3 na API se chama "Inundação"; aqui uso a cor do nível mais grave.
     * Se o limiar não está ativo, o status 0 não significa normalidade!
     */
    public static NivelAlerta porRio(boolean limiarAtivo, Integer status) {
        if (!limiarAtivo || status == null) return SEM_DADOS;
        switch (status) {
            case 0: return NORMAL;
            case 1: return ATENCAO;
            case 2: return ALERTA;
            case 3: return EMERGENCIA;
            default: return SEM_DADOS;
        }
    }

    public static NivelAlerta maior(NivelAlerta a, NivelAlerta b) {
        return a.ordinal() >= b.ordinal() ? a : b;
    }
}
