package com.example.warningrs.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

// Favoritos salvos no próprio celular. Como é só uma lista de códigos,
// SharedPreferences resolve (não precisa de banco de dados)
public class Favoritos {

    private static final String ARQUIVO = "favoritos";
    private static final String CHAVE = "codigos";

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(ARQUIVO, Context.MODE_PRIVATE);
    }

    public static Set<String> listar(Context context) {
        // precisa copiar! o Android não deixa alterar o Set que ele devolve
        return new HashSet<>(prefs(context).getStringSet(CHAVE, new HashSet<>()));
    }

    public static boolean contem(Context context, String codigo) {
        return listar(context).contains(codigo);
    }

    public static void definir(Context context, String codigo, boolean favorita) {
        Set<String> codigos = listar(context);
        if (favorita) codigos.add(codigo);
        else codigos.remove(codigo);
        prefs(context).edit().putStringSet(CHAVE, codigos).apply();
    }
}
