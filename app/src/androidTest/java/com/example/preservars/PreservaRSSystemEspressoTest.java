package com.example.preservars;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.action.ViewActions;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.LargeTest;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.Visibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertFalse;

/**
 * Testes de Sistema Instrumentados (UI End-to-End com Espresso) validando o comportamento
 * do aplicativo PreservaRS sob a perspectiva do usuário final.
 */
@RunWith(AndroidJUnit4.class)
@LargeTest
public class PreservaRSSystemEspressoTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
    }

    @Test
    public void fluxoTelaLogin_deveExibirBoasVindasEBotaoGoogleSignIn() {
        try (ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class)) {
            onView(withText("Bem-vindo")).check(matches(isDisplayed()));
            onView(withText("Faça login para acessar sua conta")).check(matches(isDisplayed()));
            onView(withId(R.id.btnGoogleSignIn))
                    .check(matches(isDisplayed()))
                    .check(matches(withText("Continuar com o Google")));
        }
    }

    @Test
    public void fluxoHomeBoasVindas_deveExibirCardNaPrimeiraVezEOcultarAoClicarComecar() {
        SharedPreferences prefs = context.getSharedPreferences("PreservaRS_Prefs", Context.MODE_PRIVATE);
        prefs.edit().putBoolean("primeira_vez_home", true).commit();

        try (ActivityScenario<HomeActivity> scenario = ActivityScenario.launch(HomeActivity.class)) {
            onView(withId(R.id.cardBoasVindas)).check(matches(isDisplayed()));
            onView(withText("Bem-vindo ao preservaRS! 🌿")).check(matches(isDisplayed()));
            onView(withId(R.id.btnFecharBoasVindas))
                    .check(matches(withText("Começar a explorar")))
                    .perform(click());

            onView(withId(R.id.cardBoasVindas))
                    .check(matches(withEffectiveVisibility(Visibility.GONE)));
            assertFalse(prefs.getBoolean("primeira_vez_home", true));
        }
    }

    @Test
    public void fluxoNovaPublicacao_deveAbrirDialogoDeFotoEPreencherFormularioDaPlanta() {
        Intent intent = new Intent(context, NovaPublicacaoActivity.class);
        intent.putExtra("latitude", -30.0346);
        intent.putExtra("longitude", -51.2177);

        try (ActivityScenario<NovaPublicacaoActivity> scenario = ActivityScenario.launch(intent)) {
            onView(withId(R.id.imgPlanta)).check(matches(isDisplayed()));
            onView(withId(R.id.edtNomePlanta))
                    .perform(typeText("Araucaria angustifolia"), closeSoftKeyboard());
            onView(withId(R.id.edtUsos))
                    .perform(typeText("Arvore nativa simbolica do RS"), closeSoftKeyboard());

            // Toca na imagem para abrir o menu de seleção de foto (Câmera / Galeria)
            onView(withId(R.id.imgPlanta)).perform(click());
            onView(withText("Adicionar foto da planta")).check(matches(isDisplayed()));
            onView(withText("Tirar Foto")).check(matches(isDisplayed()));
            onView(withText("Escolher da Galeria")).check(matches(isDisplayed()));
            onView(withText("Tirar Foto")).perform(ViewActions.pressBack());

            // Valida botão de salvar publicação
            onView(withId(R.id.btnSalvarPublicacao))
                    .check(matches(isDisplayed()))
                    .check(matches(withText("Salvar Publicação")));
        }
    }

    @Test
    public void fluxoPerfilParaRanking_deveExibirPainelDeGamificacaoENavegarParaRankingGlobal() {
        try (ActivityScenario<ProfileActivity> scenario = ActivityScenario.launch(ProfileActivity.class)) {
            onView(withId(R.id.txtUserName)).check(matches(isDisplayed()));
            onView(withId(R.id.txtUserPosts)).check(matches(isDisplayed()));
            onView(withId(R.id.txtUserScore)).check(matches(isDisplayed()));
            onView(withId(R.id.txtUserRank)).check(matches(isDisplayed()));
            onView(withId(R.id.txtMissaoDiaria)).check(matches(isDisplayed()));
            onView(withId(R.id.txtMissaoEspecial)).check(matches(isDisplayed()));

            // Clica no card de Ranking para abrir a RankingActivity
            onView(withId(R.id.layoutRankingClicavel)).perform(click());

            onView(withText("Top Usuários Preservars")).check(matches(isDisplayed()));
            onView(withId(R.id.recyclerRanking)).check(matches(isDisplayed()));
        }
    }
}
