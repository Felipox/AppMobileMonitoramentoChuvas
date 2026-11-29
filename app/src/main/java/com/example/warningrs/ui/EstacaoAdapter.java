package com.example.warningrs.ui;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.warningrs.R;
import com.example.warningrs.api.Repositorio;
import com.example.warningrs.model.Chuva72h;
import com.example.warningrs.model.NivelAlerta;
import com.example.warningrs.model.TagsDataResponse.Estacao;
import com.example.warningrs.util.Favoritos;

import java.util.ArrayList;
import java.util.List;

// Adapter do RecyclerView, usado na tela inicial e na lista
public class EstacaoAdapter extends RecyclerView.Adapter<EstacaoAdapter.Item> {

    private final List<Estacao> estacoes = new ArrayList<>();

    public static class Item extends RecyclerView.ViewHolder {
        final TextView nome, estado, resumo, situacao;

        Item(View v) {
            super(v);
            nome = v.findViewById(R.id.textoNome);
            estado = v.findViewById(R.id.textoEstado);
            resumo = v.findViewById(R.id.textoResumo);
            situacao = v.findViewById(R.id.textoSituacao);
        }
    }

    public void atualizar(List<Estacao> novas) {
        estacoes.clear();
        estacoes.addAll(novas);
        // redesenha tudo. Pra ~130 itens não faz diferença
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Item onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_estacao, parent, false);
        return new Item(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Item item, int position) {
        Estacao e = estacoes.get(position);
        Context context = item.itemView.getContext();
        Chuva72h chuva72h = Repositorio.get(context).getChuva72hEmCache(e.codigo);
        NivelAlerta geral = TextoEstacao.estadoGeral(e, chuva72h);

        String estrela = Favoritos.contem(context, e.codigo) ? "★ " : "";
        item.nome.setText(estrela + e.getNome());
        item.estado.setText(geral.texto);
        item.estado.setBackgroundColor(geral.cor);
        item.resumo.setText(TextoEstacao.resumo(e, chuva72h));
        item.situacao.setText(TextoEstacao.situacaoDosDados(e));

        item.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetalheActivity.class);
            intent.putExtra(DetalheActivity.EXTRA_CODIGO, e.codigo);
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return estacoes.size();
    }
}
