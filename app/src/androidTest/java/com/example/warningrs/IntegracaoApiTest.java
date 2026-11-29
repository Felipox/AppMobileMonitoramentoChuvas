package com.example.warningrs;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.warningrs.api.Repositorio;
import com.example.warningrs.model.Chuva72h;
import com.example.warningrs.model.TagsDataResponse.Estacao;
import com.example.warningrs.util.Datas;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

/**
 * Teste de INTEGRAÇÃO: consulta a API real da Defesa Civil.
 * Confere o critério de aceite "mostrar dados e atualização temporal de pelo
 * menos uma estação disponibilizada pela API".
 *
 * Precisa de internet no emulador/celular. Se a API estiver fora do ar,
 * este teste falha (os de navegação continuam passando).
 */
@RunWith(AndroidJUnit4.class)
public class IntegracaoApiTest {

    private final Context context = ApplicationProvider.getApplicationContext();

    @Test
    public void apiDevolveEstacoesComDataDeLeitura() throws Exception {
        List<Estacao> estacoes = Repositorio.get(context).carregarEstacoesAgora();
        assertFalse("A API não devolveu nenhuma estação", estacoes.isEmpty());

        // pelo menos uma estação com código, nome e data de leitura válida
        boolean achou = false;
        for (Estacao e : estacoes) {
            if (e.codigo != null && Datas.lerDaApi(e.timestamp) != null) {
                assertNotNull(e.getNome());
                achou = true;
                break;
            }
        }
        assertTrue("Nenhuma estação com data de leitura válida", achou);
        assertTrue("Horário da consulta não foi registrado", Repositorio.get(context).getBaixadoEm() > 0);
    }

    @Test
    public void historicoDe72hDeUmaEstacaoComChuva() throws Exception {
        Repositorio repositorio = Repositorio.get(context);
        List<Estacao> estacoes = repositorio.carregarEstacoesAgora();

        // usa a primeira estação que mede chuva
        Estacao comChuva = null;
        for (Estacao e : estacoes) {
            if (e.getChuva24h() != null) {
                comChuva = e;
                break;
            }
        }
        assertNotNull("Nenhuma estação com medição de chuva", comChuva);

        // a consulta "historic" é aceita pela API e devolve um resultado (pode ser 0 mm)
        Chuva72h resultado = repositorio.carregarChuva72hAgora(comChuva.codigo);
        assertNotNull(resultado);
        assertTrue(resultado.leituras >= 0 && resultado.leituras <= 73);
    }
}
