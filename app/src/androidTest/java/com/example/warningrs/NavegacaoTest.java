package com.example.warningrs;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import android.content.Intent;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.warningrs.ui.DetalheActivity;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Testes de navegação: rodam no emulador ou no celular.
 * Não dependem dos dados da API (só conferem se as telas abrem e voltam),
 * por isso passam mesmo sem internet.
 *
 * Como rodar: botão direito nesta classe > Run 'NavegacaoTest'
 * (precisa de um emulador ou celular conectado).
 */
@RunWith(AndroidJUnit4.class)
public class NavegacaoTest {

    @Rule
    public ActivityScenarioRule<MainActivity> regra = new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void telaInicialMostraOsBotoes() {
        onView(withId(R.id.botaoEstacoes)).check(matches(isDisplayed()));
        onView(withId(R.id.botaoMapa)).check(matches(isDisplayed()));
        onView(withId(R.id.botaoSobre)).check(matches(isDisplayed()));
        onView(withId(R.id.chaveNotificacoes)).check(matches(isDisplayed()));
        onView(withId(R.id.textoPush)).check(matches(isDisplayed()));
    }

    @Test
    public void abreListaEBuscaEVolta() {
        onView(withId(R.id.botaoEstacoes)).perform(click());
        onView(withId(R.id.campoBusca)).check(matches(isDisplayed()));
        onView(withId(R.id.spinnerRegiao)).check(matches(isDisplayed()));
        onView(withId(R.id.spinnerTipo)).check(matches(isDisplayed()));
        onView(withId(R.id.campoBusca)).perform(typeText("estacao que nao existe"), closeSoftKeyboard());
        onView(withId(R.id.textoStatus)).check(matches(isDisplayed()));
        pressBack(); // o teclado já foi fechado, então este volta pra tela inicial
        onView(withId(R.id.botaoEstacoes)).check(matches(isDisplayed()));
    }

    @Test
    public void abreMapaEVolta() {
        onView(withId(R.id.botaoMapa)).perform(click());
        onView(withId(R.id.mapa)).check(matches(isDisplayed()));
        pressBack();
        onView(withId(R.id.botaoMapa)).check(matches(isDisplayed()));
    }

    @Test
    public void abreSobreComAvisoDeAlertaIndicativo() {
        onView(withId(R.id.botaoSobre)).perform(click());
        onView(withText(R.string.texto_sobre)).check(matches(isDisplayed()));
        pressBack();
        onView(withId(R.id.botaoSobre)).check(matches(isDisplayed()));
    }

    // Abrir os detalhes com um código que não existe não pode fechar o app
    // (é o que acontece se a estação sair da API depois de virar favorita)
    @Test
    public void detalheDeEstacaoInexistenteNaoQuebra() {
        Intent intent = new Intent(ApplicationProvider.getApplicationContext(), DetalheActivity.class)
                .putExtra(DetalheActivity.EXTRA_CODIGO, "CODIGO-INEXISTENTE");
        try (ActivityScenario<DetalheActivity> tela = ActivityScenario.launch(intent)) {
            onView(withId(R.id.textoNome)).check(matches(isDisplayed()));
            onView(withId(R.id.checkFavorita)).check(matches(isDisplayed()));
        }
    }
}
