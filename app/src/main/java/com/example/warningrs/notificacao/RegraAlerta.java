package com.example.warningrs.notificacao;

import com.example.warningrs.model.NivelAlerta;

// Regra de quando notificar. Fica separada do Worker pra poder testar
// sem Android (ver TestesUnitarios).
public class RegraAlerta {

    /**
     * Só notifica quando o nível SOBE em relação ao último salvo.
     * Assim a mesma situação não gera uma notificação a cada 15 minutos.
     * "Sem dados" nunca notifica.
     *
     * @param anterior ordinal do último nível salvo (NivelAlerta.ordinal())
     */
    public static boolean deveNotificar(int anterior, NivelAlerta atual) {
        return atual != NivelAlerta.SEM_DADOS && atual.ordinal() > anterior;
    }
}
