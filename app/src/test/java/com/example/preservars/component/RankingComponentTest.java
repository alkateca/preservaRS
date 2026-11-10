package com.example.preservars.component;

import com.example.preservars.component.RankingComponent.ItemRankingDto;
import com.example.preservars.component.RankingComponent.PainelPerfilDto;
import com.example.preservars.domain.GamificacaoService;
import com.example.preservars.repository.InMemoryUsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes de Componente - RankingComponent e Persistência de Usuários")
class RankingComponentTest {

    private InMemoryUsuarioRepository usuarioRepository;
    private GamificacaoService gamificacaoService;
    private RankingComponent rankingComponent;

    @BeforeEach
    void setUp() {
        usuarioRepository = new InMemoryUsuarioRepository();
        gamificacaoService = new GamificacaoService(usuarioRepository);
        rankingComponent = new RankingComponent(usuarioRepository, gamificacaoService);
    }

    @Test
    @DisplayName("Deve persistir novo usuário no primeiro login com 5 pontos e incrementar após 24h")
    void deveGerenciarCicloDeBonusDiarioNoRepositorio() {
        long t0 = 1_000_000_000L;

        // Primeiro acesso: ganha 5 pontos iniciais
        int ganhoInicial = rankingComponent.registrarAcessoDiario(
                "u1", "Ana Gaúcha", "ana@preservars.org", "https://img/ana.jpg", t0
        );
        assertEquals(5, ganhoInicial);
        assertEquals(5L, usuarioRepository.buscarPorId("u1").getPontos());

        // Acesso 2 horas depois: não ganha pontos
        int ganhoMesmoDia = rankingComponent.registrarAcessoDiario(
                "u1", "Ana Gaúcha", "ana@preservars.org", "https://img/ana.jpg", t0 + 7_200_000L
        );
        assertEquals(0, ganhoMesmoDia);
        assertEquals(5L, usuarioRepository.buscarPorId("u1").getPontos());

        // Acesso 25 horas depois: ganha +5 pontos (total 10)
        int ganhoDiaSeguinte = rankingComponent.registrarAcessoDiario(
                "u1", "Ana Gaúcha", "ana@preservars.org", "https://img/ana.jpg", t0 + 90_000_000L
        );
        assertEquals(5, ganhoDiaSeguinte);
        assertEquals(10L, usuarioRepository.buscarPorId("u1").getPontos());
    }

    @Test
    @DisplayName("Deve consolidar o painel de perfil com posição de ranking global e status das missões")
    void deveCarregarPainelDePerfilConsolidado() {
        long agora = 2_000_000_000L;

        rankingComponent.registrarAcessoDiario("u1", "João", "joao@rs.br", "foto1", agora);
        rankingComponent.registrarAcessoDiario("u2", "Maria", "maria@rs.br", "foto2", agora);
        rankingComponent.registrarAcessoDiario("u3", "Pedro", "pedro@rs.br", "foto3", agora);

        // Maria conclui missão diária (+50) e missão social (+50) -> 105 pts
        usuarioRepository.concederPontosMissaoDiaria("u2", 50, agora);
        usuarioRepository.concederPontosMissaoSocial("u2", 50, agora);

        // Pedro conclui missão diária (+50) -> 55 pts
        usuarioRepository.concederPontosMissaoDiaria("u3", 50, agora);

        PainelPerfilDto painelMaria = rankingComponent.carregarPainelPerfil("u2", agora + 3_600_000L);
        assertEquals("u2", painelMaria.getUserId());
        assertEquals("Maria", painelMaria.getNome());
        assertEquals("maria@rs.br", painelMaria.getEmail());
        assertEquals(105L, painelMaria.getPontos());
        assertEquals("#1", painelMaria.getPosicaoRankingFormatada());
        assertEquals("Missão Diária: Concluída! Retorna em 23h", painelMaria.getStatusMissaoDiaria());
        assertEquals("Missão Social: Concluída! Retorna em 23h", painelMaria.getStatusMissaoSocial());

        PainelPerfilDto painelPedro = rankingComponent.carregarPainelPerfil("u3", agora + 3_600_000L);
        assertEquals(55L, painelPedro.getPontos());
        assertEquals("#2", painelPedro.getPosicaoRankingFormatada());
        assertEquals("Missão Social: Ver outro post (+50 Pts)", painelPedro.getStatusMissaoSocial());

        PainelPerfilDto painelJoao = rankingComponent.carregarPainelPerfil("u1", agora + 3_600_000L);
        assertEquals(5L, painelJoao.getPontos());
        assertEquals("#3", painelJoao.getPosicaoRankingFormatada());
        assertEquals("Missão Diária: DISPONÍVEL (+50 Pts)", painelJoao.getStatusMissaoDiaria());
    }

    @Test
    @DisplayName("Deve ordenar o Ranking Global em ordem decrescente e limitar aos Top 50 usuários")
    void deveOrdenarRankingGlobalELimitarTop50() {
        long agora = 1_500_000_000L;

        for (int i = 1; i <= 60; i++) {
            String id = String.format("user-%02d", i);
            String nome = (i == 60) ? null : "Colaborador " + i;
            rankingComponent.registrarAcessoDiario(id, nome, null, null, agora);
            usuarioRepository.concederBonusDiario(id, i * 10, agora);
        }

        List<ItemRankingDto> top50 = rankingComponent.carregarListaRankingTop50();
        assertEquals(50, top50.size());

        // 1º colocado é o user-60 (com nome nulo -> normalizado para Usuário Anônimo e 605 pts)
        ItemRankingDto primeiro = top50.get(0);
        assertEquals("1º", primeiro.getPosicaoFormatada());
        assertEquals("Usuário Anônimo", primeiro.getNomeExibicao());
        assertEquals("605 pts", primeiro.getPontosFormatados());
        assertEquals(605L, primeiro.getPontosBrutos());
        assertEquals("", primeiro.getFotoUrl());

        // 2º colocado é o user-59 (595 pts)
        ItemRankingDto segundo = top50.get(1);
        assertEquals("2º", segundo.getPosicaoFormatada());
        assertEquals("Colaborador 59", segundo.getNomeExibicao());
        assertEquals(595L, segundo.getPontosBrutos());

        // 50º colocado é o user-11 (115 pts)
        ItemRankingDto quinquagesimo = top50.get(49);
        assertEquals("50º", quinquagesimo.getPosicaoFormatada());
        assertEquals(115L, quinquagesimo.getPontosBrutos());

        assertTrue(usuarioRepository.obterSnapshot().size() == 60);
    }

    @Test
    @DisplayName("Deve lançar exceção ao consultar perfil inexistente ou limite de ranking inválido")
    void deveValidarErrosDeConsultaNoComponente() {
        assertThrows(IllegalArgumentException.class,
                () -> rankingComponent.carregarPainelPerfil("inexistente", 1000L));
        assertThrows(IllegalArgumentException.class,
                () -> rankingComponent.carregarListaRanking(0));
    }
}
