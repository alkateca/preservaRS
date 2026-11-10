package com.example.preservars.system;

import com.example.preservars.component.MapaPublicacaoComponent.DetalhePublicacaoDto;
import com.example.preservars.component.MapaPublicacaoComponent.PinoMapaDto;
import com.example.preservars.component.PreferenciasETarefasComponent.NotificacaoMissaoDto;
import com.example.preservars.component.RankingComponent.ItemRankingDto;
import com.example.preservars.component.RankingComponent.PainelPerfilDto;
import com.example.preservars.system.PreservaRSSystemController.TelaSistema;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes de Sistema (End-to-End) - Jornadas do Usuário Final no PreservaRS")
class PreservaRSSystemEndToEndTest {

    private PreservaRSSystemController sistema;

    @BeforeEach
    void setUp() {
        sistema = new PreservaRSSystemController();
    }

    @Test
    @DisplayName("Jornada E2E 1: Onboarding completo, Card de Boas-Vindas, Cadastro de Planta no Mapa e Perfil")
    void jornadaCompletaOnboardingECadastroDePlanta() {
        long t0 = 1_700_000_000_000L;
        assertEquals(TelaSistema.TELA_LOGIN, sistema.getTelaAtual());

        // 1. Usuário faz login com o Google e vai para a Home recebendo +5 pontos iniciais
        sistema.autenticarComGoogle(
                "user-gaucho-1", "Lucas Oliveira", "lucas@ufsm.br", "https://foto/lucas.png", t0
        );
        assertEquals(TelaSistema.TELA_HOME, sistema.getTelaAtual());
        assertEquals("Bem-vindo ao preservaRS! +5 Pontos iniciais 🌿", sistema.getUltimoToastExibido());

        // 2. Card de boas-vindas aparece na primeira vez; usuário clica em "Começar a explorar"
        assertTrue(sistema.isCardBoasVindasVisivelNaHome());
        sistema.clicarBotaoFecharBoasVindas();
        assertFalse(sistema.isCardBoasVindasVisivelNaHome());

        // 3. Usuário clica em "Nova Planta" com permissão de GPS concedida em Porto Alegre
        sistema.iniciarNovaPublicacaoNoMapa(-30.0346, -51.2177, true);
        assertEquals(TelaSistema.TELA_NOVA_PUBLICACAO, sistema.getTelaAtual());

        // 4. Tenta salvar sem preencher o nome -> sistema bloqueia e exibe Toast de validação
        assertNull(sistema.submeterNovaPublicacao("", "Chá medicinal", "base64==", 1024, 768, t0 + 1000L));
        assertEquals("Selecione uma foto e preencha o nome", sistema.getUltimoToastExibido());
        assertEquals(TelaSistema.TELA_NOVA_PUBLICACAO, sistema.getTelaAtual());

        // 5. Preenche nome, usos e foto válida -> salva publicação (+50 pts de Missão Diária) e volta à Home
        String docId = sistema.submeterNovaPublicacao(
                "Macela (Achyrocline satureioides)",
                "Planta medicinal símbolo do RS, usada como digestivo e calmante.",
                "iVBORw0KGgoAAAANSUhEUgAAAAUA",
                2048,
                1536,
                t0 + 2000L
        );
        assertNotNull(docId);
        assertEquals(TelaSistema.TELA_HOME, sistema.getTelaAtual());
        assertEquals("sua publicação está em análise", sistema.getUltimoToastExibido());

        // 6. Verifica que o pino apareceu no mapa da Home
        List<PinoMapaDto> pinos = sistema.visualizarPinosNaHome();
        assertEquals(1, pinos.size());
        assertEquals("Macela (Achyrocline satureioides)", pinos.get(0).getTitulo());

        // 7. Usuário abre seu Perfil e confere pontuação (5 login + 50 missão diária = 55 pts), ranking #1 e histórico
        PainelPerfilDto perfil = sistema.abrirTelaPerfil(t0 + 60_000L);
        assertEquals(TelaSistema.TELA_PERFIL, sistema.getTelaAtual());
        assertEquals(55L, perfil.getPontos());
        assertEquals("#1", perfil.getPosicaoRankingFormatada());
        assertEquals("Missão Diária: Concluída! Retorna em 24h", perfil.getStatusMissaoDiaria());

        List<String> historico = sistema.obterHistoricoNaTelaPerfil();
        assertEquals(1, historico.size());
        assertTrue(historico.get(0).contains("Macela (Achyrocline satureioides)"));
    }

    @Test
    @DisplayName("Jornada E2E 2: Interação Social entre Múltiplos Usuários, Reação 'Útil', Denúncia e Ranking Global")
    void jornadaMultiUsuarioInteracaoSocialModeraçãoERanking() {
        long t0 = 1_700_500_000_000L;

        // Usuário 1 (Autora) entra e publica uma Araucária
        sistema.autenticarComGoogle("autora-1", "Clara Nunes", "clara@rs.br", "https://foto/clara.png", t0);
        sistema.iniciarNovaPublicacaoNoMapa(-29.3746, -50.8764, true);
        String idAraucaria = sistema.submeterNovaPublicacao(
                "Araucária",
                "Pinheiro-brasileiro nativo da Serra Gaúcha.",
                "base64Araucaria==",
                1600,
                1200,
                t0 + 1000L
        );

        // Usuário 2 (Explorador) faz login no sistema (+5 pts iniciais)
        sistema.autenticarComGoogle("explorador-2", "Mateus Costa", "mateus@rs.br", "https://foto/mateus.png", t0 + 5000L);
        assertEquals(TelaSistema.TELA_HOME, sistema.getTelaAtual());

        // Explorador toca no pino da Araucária no mapa -> abre DetalhePublicacaoActivity e conclui Missão Social (+50 pts)
        DetalhePublicacaoDto detalhe = sistema.selecionarPinoNoMapa(idAraucaria, t0 + 10_000L);
        assertEquals(TelaSistema.TELA_DETALHE_PUBLICACAO, sistema.getTelaAtual());
        assertEquals(50, detalhe.getPontosMissaoSocialConcedidos());
        assertEquals("Missão Social concluída! +50 Pontos", sistema.getUltimoToastExibido());

        // Explorador clica no botão "Útil (0)" -> atualiza para "Útil (1)"
        String textoBotao = sistema.clicarBotaoReagirUtil(t0 + 15_000L);
        assertEquals("Útil (1)", textoBotao);
        assertEquals("Você achou isso útil!", sistema.getUltimoToastExibido());

        // Explorador clica em "Denunciar" e confirma no diálogo -> status muda para "em_revisao" e volta à Home
        sistema.clicarBotaoDenunciar();
        assertTrue(sistema.isDialogoDenunciaVisivel());
        sistema.confirmarDialogoDenuncia();
        assertFalse(sistema.isDialogoDenunciaVisivel());
        assertEquals(TelaSistema.TELA_HOME, sistema.getTelaAtual());
        assertEquals("Denúncia enviada! Nossa IA está revisando a postagem.", sistema.getUltimoToastExibido());

        // Explorador navega até o Perfil e depois para a tela de Ranking Global
        sistema.abrirTelaPerfil(t0 + 20_000L);
        List<ItemRankingDto> ranking = sistema.abrirTelaRankingGlobal();
        assertEquals(TelaSistema.TELA_RANKING, sistema.getTelaAtual());
        assertEquals(2, ranking.size());
        assertEquals(55L, ranking.get(0).getPontosBrutos());
        assertEquals(55L, ranking.get(1).getPontosBrutos());

        // Dispara o Worker periódico em segundo plano e valida a notificação de lembrete
        NotificacaoMissaoDto notificacao = sistema.dispararNotificacaoDeMissaoEmBackground();
        assertEquals("Sua Missão Especial o aguarda! 🌿", notificacao.getTitulo());

        // Verifica que a trilha de auditoria registrou todas as transições de tela do usuário
        assertTrue(sistema.getTrilhaAuditoriaNavegacao().contains("TELA_RANKING"));
    }

    @Test
    @DisplayName("Jornada E2E 3: Tratamento de Permissão de GPS Negada, Falha de Login e Ações Fora de Estado")
    void jornadaFluxosAlternativosEPermissoesNegadas() {
        long t0 = 1_700_900_000_000L;

        // Tentativa de login com ID inválido permanece na tela de login
        sistema.autenticarComGoogle("", "Sem ID", "erro@rs.br", null, t0);
        assertEquals(TelaSistema.TELA_LOGIN, sistema.getTelaAtual());
        assertEquals("Falha no login com Google", sistema.getUltimoToastExibido());

        // Login válido, mas no dia seguinte (+25h) recebe bônus de login diário
        sistema.autenticarComGoogle("user-ok", "Bento", "bento@rs.br", null, t0);
        sistema.autenticarComGoogle("user-ok", "Bento", "bento@rs.br", null, t0 + 90_000_000L);
        assertEquals("Bônus diário! +5 Pontos por entrar hoje 🌿", sistema.getUltimoToastExibido());
        assertEquals("user-ok", sistema.getUsuarioAutenticadoId());

        // Clica em "Nova Planta" sem conceder permissão de localização -> permanece na Home com aviso
        sistema.iniciarNovaPublicacaoNoMapa(-30.0, -51.0, false);
        assertEquals(TelaSistema.TELA_HOME, sistema.getTelaAtual());
        assertEquals("Precisamos da sua localização para criar a postagem aqui.", sistema.getUltimoToastExibido());

        // Ações fora da tela correspondente devem lançar IllegalStateException
        assertThrows(IllegalStateException.class, () ->
                sistema.submeterNovaPublicacao("Planta", "Uso", "foto", 500, 500, t0));
        assertThrows(IllegalStateException.class, () ->
                sistema.clicarBotaoReagirUtil(t0));
        assertThrows(IllegalStateException.class, () ->
                sistema.clicarBotaoDenunciar());
        assertThrows(IllegalStateException.class, () ->
                sistema.confirmarDialogoDenuncia());
    }
}
