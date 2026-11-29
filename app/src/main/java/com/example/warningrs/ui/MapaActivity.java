package com.example.warningrs.ui;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.warningrs.R;
import com.example.warningrs.api.Repositorio;
import com.example.warningrs.model.Chuva72h;
import com.example.warningrs.model.NivelAlerta;
import com.example.warningrs.model.TagsDataResponse.Estacao;
import com.example.warningrs.util.Datas;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.Date;
import java.util.List;

// HM-02: mapa das estações. Usei o osmdroid (OpenStreetMap) porque
// não precisa de chave de API como o Google Maps
public class MapaActivity extends BaseActivity {

    private MapView mapa;
    private TextView textoStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // TEM que vir antes de criar a tela. O OpenStreetMap bloqueia
        // apps que não se identificam
        Configuration.getInstance().setUserAgentValue("WarningRS-projeto-estudantil/1.0");
        montarTela(R.layout.activity_mapa);

        textoStatus = findViewById(R.id.textoStatus);
        mapa = findViewById(R.id.mapa);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true); // zoom com dois dedos
        mapa.getController().setZoom(7.0);
        mapa.getController().setCenter(new GeoPoint(-29.8, -53.3)); // meio do RS

        carregar();
    }

    private void carregar() {
        textoStatus.setText(R.string.carregando);
        Repositorio repositorio = Repositorio.get(this);
        repositorio.carregarEstacoes(false, new Repositorio.Retorno<List<Estacao>>() {
            @Override
            public void sucesso(List<Estacao> estacoes) {
                if (isDestroyed()) return;
                textoStatus.setText("Consultado em "
                        + Datas.paraTela(new Date(repositorio.getBaixadoEm())));
                desenhar(estacoes);
            }

            @Override
            public void erro(String mensagem) {
                if (isDestroyed()) return;
                String aviso = "⚠ " + mensagem;
                if (!repositorio.getEstacoesEmCache().isEmpty()) {
                    aviso += "\nDados consultados em "
                            + Datas.paraTela(new Date(repositorio.getBaixadoEm()));
                }
                textoStatus.setText(aviso);
                desenhar(repositorio.getEstacoesEmCache());
            }
        });
    }

    private void desenhar(List<Estacao> estacoes) {
        mapa.getOverlays().clear();
        for (Estacao e : estacoes) {
            if (!e.temPosicao()) continue; // sem coordenada não dá pra colocar no mapa

            Chuva72h chuva72h = Repositorio.get(this).getChuva72hEmCache(e.codigo);
            NivelAlerta nivel = TextoEstacao.estadoGeral(e, chuva72h);

            Marker marcador = new Marker(mapa);
            marcador.setPosition(new GeoPoint(e.position.latitude, e.position.longitude));
            marcador.setIcon(bolinha(nivel.cor));
            marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            marcador.setOnMarkerClickListener((m, mapView) -> {
                mostrarResumo(e, chuva72h, nivel);
                return true;
            });
            mapa.getOverlays().add(marcador);
        }
        mapa.invalidate(); // força o mapa a redesenhar
    }

    // desenho o marcador por código pra poder trocar a cor
    private GradientDrawable bolinha(int cor) {
        int tamanho = (int) (18 * getResources().getDisplayMetrics().density);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(cor);
        d.setStroke(3, 0xFFFFFFFF);
        d.setSize(tamanho, tamanho);
        return d;
    }

    private void mostrarResumo(Estacao e, Chuva72h chuva72h, NivelAlerta nivel) {
        new AlertDialog.Builder(this)
                .setTitle(e.getNome() + " - " + nivel.texto)
                .setMessage(TextoEstacao.resumo(e, chuva72h) + "\n"
                        + TextoEstacao.situacaoDosDados(e))
                .setPositiveButton("Ver detalhes", (dialog, which) -> {
                    Intent intent = new Intent(this, DetalheActivity.class);
                    intent.putExtra(DetalheActivity.EXTRA_CODIGO, e.codigo);
                    startActivity(intent);
                })
                .setNegativeButton("Fechar", null)
                .show();
    }

    // o osmdroid pede pra avisar quando a tela pausa/volta
    @Override
    protected void onResume() {
        super.onResume();
        mapa.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapa.onPause();
    }
}
