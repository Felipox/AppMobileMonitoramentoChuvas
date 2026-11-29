package com.example.warningrs;

import com.example.warningrs.model.HistoricoResponse;
import com.example.warningrs.model.NivelAlerta;
import com.example.warningrs.model.TagsDataResponse;
import com.example.warningrs.model.TagsDataResponse.Estacao;
import com.example.warningrs.util.Datas;
import com.example.warningrs.util.FiltroEstacoes;
import com.google.gson.Gson;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.Assert.*;

// Testes das regras que não dependem do Android (rodam direto no computador)
public class TestesUnitarios {

    @Test
    public void limitesDeChuva() {
        assertEquals(NivelAlerta.NORMAL, NivelAlerta.porChuva(29.9, 49.9, 59.9));
        assertEquals(NivelAlerta.ATENCAO, NivelAlerta.porChuva(30.0, 0.0, 0.0));
        assertEquals(NivelAlerta.ATENCAO, NivelAlerta.porChuva(0.0, 50.0, 0.0));
        assertEquals(NivelAlerta.ATENCAO, NivelAlerta.porChuva(0.0, 0.0, 60.0));
        assertEquals(NivelAlerta.ALERTA, NivelAlerta.porChuva(50.0, 0.0, 0.0));
        assertEquals(NivelAlerta.ALERTA, NivelAlerta.porChuva(0.0, 70.0, 0.0));
        assertEquals(NivelAlerta.ALERTA, NivelAlerta.porChuva(0.0, 0.0, 90.0));
        assertEquals(NivelAlerta.EMERGENCIA, NivelAlerta.porChuva(80.0, 0.0, 0.0));
        assertEquals(NivelAlerta.EMERGENCIA, NivelAlerta.porChuva(0.0, 100.0, 0.0));
        assertEquals(NivelAlerta.EMERGENCIA, NivelAlerta.porChuva(0.0, 0.0, 120.0));
    }

    @Test
    public void ficaComOMaiorNivel() {
        assertEquals(NivelAlerta.EMERGENCIA, NivelAlerta.porChuva(35.0, 75.0, 130.0));
    }

    @Test
    public void semLeituraNaoViraNormal() {
        assertEquals(NivelAlerta.SEM_DADOS, NivelAlerta.porChuva(null, null, null));
        assertEquals(NivelAlerta.SEM_DADOS, NivelAlerta.porChuva(0.0, null, 0.0));
        // mas se uma condição bateu, vale o alerta mesmo faltando o resto
        assertEquals(NivelAlerta.ALERTA, NivelAlerta.porChuva(null, 75.0, null));
        assertEquals(NivelAlerta.NORMAL, NivelAlerta.porChuva(0.0, 0.0, null));
    }

    @Test
    public void statusDoRio() {
        assertEquals(NivelAlerta.SEM_DADOS, NivelAlerta.porRio(false, 0));
        assertEquals(NivelAlerta.SEM_DADOS, NivelAlerta.porRio(true, null));
        assertEquals(NivelAlerta.NORMAL, NivelAlerta.porRio(true, 0));
        assertEquals(NivelAlerta.EMERGENCIA, NivelAlerta.porRio(true, 3));
    }

    @Test
    public void somaDa72h() {
        List<HistoricoResponse.Item> itens = Arrays.asList(item(10.0), item(null), item(2.5));
        assertEquals(12.5, HistoricoResponse.somarChuva(itens), 0.001);
        assertEquals(2, HistoricoResponse.contarLeiturasDeChuva(itens));
        assertNull(HistoricoResponse.somarChuva(Collections.singletonList(item(null))));
    }

    private HistoricoResponse.Item item(Double chuva) {
        HistoricoResponse.Item i = new HistoricoResponse.Item();
        i.chuva_mm = chuva;
        return i;
    }

    @Test
    public void datasNoHorarioDeBrasilia() {
        Date data = Datas.lerDaApi("2026-10-14T08:40:00.000");
        assertEquals("2026-10-14 08:40:00", Datas.paraConsulta(data));
        // 08:40 em Brasília = 11:40 UTC
        assertEquals(1791978000000L, data.getTime());
        assertFalse(Datas.estaAtrasada(data, new Date(data.getTime() + 10 * 60_000)));
        assertTrue(Datas.estaAtrasada(data, new Date(data.getTime() + 31 * 60_000)));
        assertTrue(Datas.estaAtrasada(null, new Date()));
        assertNull(Datas.lerDaApi("abc"));
    }

    // JSON INVENTADO, só pra testar o mapeamento. Não são dados reais.
    private static final String JSON_EXEMPLO = "{'data':{'tags_data':{'qualle_meteorologia':["
            + "{'codigo':'TESTE-1','name':{'general':'São José (teste)'},'position':{'regiao':'Norte'},"
            + "'filter':{'relacao':{'tem_nivel_do_rio':true}},"
            + "'data':{'rio':{'rio_nivel':{'value':2.5},'rio_nivel_tendencia':{'value':'x'},"
            + "'rio_alarmes':{'inundacao':{'ativo':{'value':true},'status':{'value':2}}},"
            + "'homologacao':{'relacao':{'valido':{'value':false}}}},"
            + "'chuva':{'acumulado':{'h024':{'value':31},'h048':{'value':null}}}}},"
            + "{'codigo':'TESTE-2','name':null,'data':{'rio':null,'chuva':null}}"
            + "]}}}";

    private List<Estacao> estacoesDeTeste() {
        return new Gson().fromJson(JSON_EXEMPLO, TagsDataResponse.class)
                .data.tags_data.qualle_meteorologia;
    }

    @Test
    public void leituraDoJson() {
        Estacao e = estacoesDeTeste().get(0);
        assertEquals(31.0, e.getChuva24h(), 0.001);
        assertNull(e.getChuva48h());
        assertEquals(2.5, e.getNivelRio(), 0.001);
        assertEquals(NivelAlerta.ALERTA, e.getNivelRioAlerta());
        assertTrue(e.temSensorNaoHomologado());
        assertFalse(e.isEmManutencao());

        Estacao vazia = estacoesDeTeste().get(1);
        assertEquals("TESTE-2", vazia.getNome());
        assertNull(vazia.getChuva24h());
        assertEquals(NivelAlerta.SEM_DADOS, vazia.getNivelRioAlerta());
        assertFalse(vazia.temPosicao());
    }

    @Test
    public void filtros() {
        List<Estacao> todas = estacoesDeTeste();
        assertEquals(1, FiltroEstacoes.filtrar(todas, "sao jose", null, 0, null).size());
        assertEquals(1, FiltroEstacoes.filtrar(todas, "", "Norte", 0, null).size());
        assertEquals("TESTE-1", FiltroEstacoes.filtrar(todas, "", null,
                FiltroEstacoes.TIPO_FLUVIOMETRICA, null).get(0).codigo);
        assertEquals("TESTE-2", FiltroEstacoes.filtrar(todas, "", null,
                FiltroEstacoes.TIPO_METEOROLOGICA, null).get(0).codigo);
        assertEquals(0, FiltroEstacoes.filtrar(todas, "", null, 0,
                Collections.<String>emptySet()).size());
    }
}
