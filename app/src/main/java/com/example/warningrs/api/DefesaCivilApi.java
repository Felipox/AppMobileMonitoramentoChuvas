package com.example.warningrs.api;

import com.example.warningrs.model.HistoricoResponse;
import com.example.warningrs.model.TagsDataResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

// No GraphQL é tudo no mesmo endereço, o que muda é o corpo
public interface DefesaCivilApi {

    @POST("graphql")
    Call<TagsDataResponse> buscarEstacoes(@Body GraphQLRequest corpo);

    @POST("graphql")
    Call<HistoricoResponse> buscarHistorico(@Body GraphQLRequest corpo);
}
