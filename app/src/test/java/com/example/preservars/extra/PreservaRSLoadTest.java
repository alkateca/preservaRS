package com.example.preservars.extra;

import com.example.preservars.component.MapaPublicacaoComponent;
import com.example.preservars.component.MapaPublicacaoComponent.PinoMapaDto;
import com.example.preservars.component.RankingComponent;
import com.example.preservars.component.RankingComponent.ItemRankingDto;
import com.example.preservars.domain.GamificacaoService;
import com.example.preservars.domain.PublicacaoService;
import com.example.preservars.repository.InMemoryPublicacaoRepository;
import com.example.preservars.repository.InMemoryUsuarioRepository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pontuação Extra — Testes de Carga e Desempenho avaliando o comportamento do sistema
 * sob diferentes níveis de carga (100, 1.000 e 2.500 operações e acessos concorrentes).
 */
@DisplayName("Pontuação Extra - Testes de Carga e Desempenho (Escala e Concorrência)")
class PreservaRSLoadTest {

    @Test
    @DisplayName("Carga Nível 1 e 2: Cadastro e consulta de Ranking Global sob carga de 2.500 usuários ativos")
    void deveSuportarCargaDe2500UsuariosNoRankingDentroDoSla() {
        InMemoryUsuarioRepository usuarioRepository = new InMemoryUsuarioRepository();
        GamificacaoService gamificacaoService = new GamificacaoService(usuarioRepository);
        RankingComponent rankingComponent = new RankingComponent(usuarioRepository, gamificacaoService);

        long inicioMs = System.currentTimeMillis();
        long timestampBase = 1_700_000_000_000L;

        // Insere e pontua 2.500 usuários simulando pico de acessos simultâneos
        for (int i = 1; i <= 2500; i++) {
            String userId = "user-load-" + i;
            rankingComponent.registrarAcessoDiario(
                    userId, "Usuário Carga " + i, userId + "@preservars.org", null, timestampBase
            );
            usuarioRepository.concederBonusDiario(userId, (i % 500) * 5, timestampBase + 90_000_000L);
        }

        // Executa 100 consultas consecutivas ao Ranking Global Top 50 e cálculo de posição individual
        List<ItemRankingDto> top50 = null;
        for (int q = 0; q < 100; q++) {
            top50 = rankingComponent.carregarListaRankingTop50();
            rankingComponent.carregarPainelPerfil("user-load-1250", timestampBase + 95_000_000L);
        }

        long duracaoTotalMs = System.currentTimeMillis() - inicioMs;

        assertEquals(50, top50.size());
        assertTrue(top50.get(0).getPontosBrutos() >= top50.get(49).getPontosBrutos());
        // SLA de desempenho: 2.500 cadastros + 100 agregações de ranking devem finalizar em menos de 3 segundos
        assertTrue(duracaoTotalMs < 3000L, "Tempo de resposta sob carga excedeu o SLA: " + duracaoTotalMs + "ms");
    }

    @Test
    @DisplayName("Carga Nível 3: Publicação em massa de 1.000 plantas georreferenciadas e renderização de pinos no mapa")
    void deveSuportarCargaDe1000PublicacoesNoMapaEConcorrenciaDeReacoes() throws Exception {
        InMemoryPublicacaoRepository publicacaoRepository = new InMemoryPublicacaoRepository();
        InMemoryUsuarioRepository usuarioRepository = new InMemoryUsuarioRepository();
        PublicacaoService publicacaoService = new PublicacaoService(publicacaoRepository);
        GamificacaoService gamificacaoService = new GamificacaoService(usuarioRepository);
        MapaPublicacaoComponent mapaComponent = new MapaPublicacaoComponent(
                publicacaoRepository, usuarioRepository, publicacaoService, gamificacaoService
        );

        long inicioMs = System.currentTimeMillis();
        long timestamp = 1_700_000_000_000L;
        usuarioRepository.criarUsuarioInicial("autor-carga", 5, timestamp);

        String primeiroDocId = null;
        for (int i = 1; i <= 1000; i++) {
            double lat = -30.0 + ((i % 100) * 0.01);
            double lng = -51.0 + ((i % 100) * 0.01);
            String id = mapaComponent.criarPublicacaoComImagem(
                    "Planta Nativa #" + i,
                    "Descrição ecológica detalhada da espécie #" + i,
                    "base64PayloadSimuladoDeImagemDeAltaResolucao_" + i,
                    2048,
                    1536,
                    lat,
                    lng,
                    "autor-carga",
                    timestamp + i
            );
            if (i == 1) {
                primeiroDocId = id;
            }
        }

        List<PinoMapaDto> pinos = mapaComponent.carregarPinosDoMapa();
        assertEquals(1000, pinos.size());

        // Simula 200 usuários clicando simultaneamente em "Útil" (concorrência real com 16 threads)
        final String docAlvo = primeiroDocId;
        ExecutorService pool = Executors.newFixedThreadPool(16);
        List<Callable<String>> tarefas = new ArrayList<>();
        for (int t = 0; t < 200; t++) {
            tarefas.add(() -> mapaComponent.reagirComoUtil(docAlvo));
        }
        List<Future<String>> futuros = pool.invokeAll(tarefas);
        for (Future<String> f : futuros) {
            f.get(5, TimeUnit.SECONDS);
        }
        pool.shutdown();

        long duracaoTotalMs = System.currentTimeMillis() - inicioMs;

        // Verifica consistência atômica após 200 reações concorrentes
        assertEquals(
                "Útil (200)",
                mapaComponent.abrirDetalhesPublicacao(docAlvo, "autor-carga", timestamp + 5000L).getTextoBotaoReagir()
        );
        assertTrue(duracaoTotalMs < 3000L, "Processamento de 1.000 publicações + 200 reações concorrentes excedeu SLA: " + duracaoTotalMs + "ms");
    }
}
