package com.example.preservars.domain;

import com.example.preservars.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes Unitários - GamificacaoService (JUnit 5 + Mockito)")
class GamificacaoServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private GamificacaoService gamificacaoService;

    @BeforeEach
    void setUp() {
        gamificacaoService = new GamificacaoService(usuarioRepository);
    }

    @Nested
    @DisplayName("Regras de Cooldown de 24 horas e Cálculo de Horas Restantes")
    class CooldownTests {

        @Test
        @DisplayName("Deve validar valor limite exato de 24h (86.400.000 ms)")
        void deveValidarValorLimiteCooldown24h() {
            long base = 1_000_000_000L;
            // Exatamente 24h (86.400.000 ms) ainda não ultrapassou (> 86400000)
            assertFalse(GamificacaoService.isCooldownConcluido(base + 86_400_000L, base));
            // 24h + 1ms já concluiu o cooldown
            assertTrue(GamificacaoService.isCooldownConcluido(base + 86_400_001L, base));
            // Primeiro uso (ultimaExecucao = 0)
            assertTrue(GamificacaoService.isCooldownConcluido(base, 0L));
        }

        @Test
        @DisplayName("Deve lançar exceção se timestamps forem negativos")
        void deveRejeitarTimestampsNegativos() {
            assertThrows(IllegalArgumentException.class,
                    () -> GamificacaoService.isCooldownConcluido(-1L, 100L));
            assertThrows(IllegalArgumentException.class,
                    () -> GamificacaoService.isCooldownConcluido(100L, -5L));
        }

        @Test
        @DisplayName("Deve calcular horas restantes corretamente e garantir mínimo de 1h quando ainda em cooldown")
        void deveCalcularHorasRestantesCorretamente() {
            long inicio = 100_000_000L;
            // Passaram-se 4 horas -> restam 20 horas
            assertEquals(20L, GamificacaoService.calcularHorasRestantes(inicio + (4 * 3_600_000L), inicio));
            // Passaram-se exatamente 24h (nos últimos segundos) -> evita mostrar 0h e retorna 1h
            assertEquals(1L, GamificacaoService.calcularHorasRestantes(inicio + 86_400_000L, inicio));
            // Já passou do cooldown -> 0 horas restantes
            assertEquals(0L, GamificacaoService.calcularHorasRestantes(inicio + 90_000_000L, inicio));
        }

        @Test
        @DisplayName("Deve formatar textos de status das Missões Diária e Social")
        void deveFormatarStatusMissoes() {
            long agora = 200_000_000L;
            assertEquals(
                    "Missão Diária: DISPONÍVEL (+50 Pts)",
                    GamificacaoService.formatarStatusMissaoDiaria(agora, 0L)
            );
            assertEquals(
                    "Missão Diária: Concluída! Retorna em 12h",
                    GamificacaoService.formatarStatusMissaoDiaria(agora, agora - (12 * 3_600_000L))
            );
            assertEquals(
                    "Missão Social: Ver outro post (+50 Pts)",
                    GamificacaoService.formatarStatusMissaoSocial(agora, 0L)
            );
            assertEquals(
                    "Missão Social: Concluída! Retorna em 10h",
                    GamificacaoService.formatarStatusMissaoSocial(agora, agora - (14 * 3_600_000L))
            );
        }
    }

    @Nested
    @DisplayName("Processamento de Bônus de Login Diário com Mockito")
    class LoginDiarioTests {

        @Test
        @DisplayName("Deve criar registro inicial com 5 pontos no primeiro acesso do usuário")
        void deveCriarUsuarioInicialNoPrimeiroAcesso() {
            long agora = 1_700_000_000_000L;
            int pontos = gamificacaoService.processarLoginDiario("user-123", false, 0L, agora);

            assertEquals(5, pontos);
            verify(usuarioRepository, times(1)).criarUsuarioInicial("user-123", 5, agora);
            verify(usuarioRepository, never()).concederBonusDiario(anyString(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("Deve conceder +5 pontos de bônus diário quando passaram mais de 24h")
        void deveConcederBonusDiarioApos24h() {
            long ultimoLogin = 1_000_000_000L;
            long agora = ultimoLogin + 86_400_500L;

            int pontos = gamificacaoService.processarLoginDiario("user-123", true, ultimoLogin, agora);

            assertEquals(5, pontos);
            verify(usuarioRepository, times(1)).concederBonusDiario("user-123", 5, agora);
            verify(usuarioRepository, never()).criarUsuarioInicial(anyString(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("Não deve conceder bônus diário se o usuário já recebeu nas últimas 24h")
        void naoDeveConcederBonusDiarioAntesDe24h() {
            long ultimoLogin = 1_000_000_000L;
            long agora = ultimoLogin + 3_600_000L; // apenas 1h depois

            int pontos = gamificacaoService.processarLoginDiario("user-123", true, ultimoLogin, agora);

            assertEquals(0, pontos);
            verify(usuarioRepository, never()).concederBonusDiario(anyString(), anyInt(), anyLong());
            verify(usuarioRepository, never()).criarUsuarioInicial(anyString(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("Não deve conceder bônus quando userId for nulo ou em branco")
        void naoDeveProcessarLoginSemUsuarioValido() {
            assertEquals(0, gamificacaoService.processarLoginDiario(null, false, 0L, 1000L));
            assertEquals(0, gamificacaoService.processarLoginDiario("   ", true, 0L, 1000L));
            verify(usuarioRepository, never()).criarUsuarioInicial(anyString(), anyInt(), anyLong());
            verify(usuarioRepository, never()).concederBonusDiario(anyString(), anyInt(), anyLong());
        }
    }

    @Nested
    @DisplayName("Processamento de Missão Social com Mockito")
    class MissaoSocialTests {

        @Test
        @DisplayName("Deve conceder +50 pontos ao visualizar publicação de outro usuário após 24h")
        void deveConcluirMissaoSocialEmPostDeTerceiro() {
            long agora = 500_000_000L;
            int pontos = gamificacaoService.processarMissaoSocial("autor-A", "leitor-B", agora, 0L);

            assertEquals(50, pontos);
            verify(usuarioRepository, times(1)).concederPontosMissaoSocial("leitor-B", 50, agora);
        }

        @Test
        @DisplayName("Não deve conceder pontos se o usuário visualizar a própria publicação")
        void naoDevePontuarAoVisualizarProprioPost() {
            long agora = 500_000_000L;
            int pontos = gamificacaoService.processarMissaoSocial("mesmo-id", "mesmo-id", agora, 0L);

            assertEquals(0, pontos);
            verify(usuarioRepository, never()).concederPontosMissaoSocial(anyString(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("Não deve conceder pontos de Missão Social se o cooldown de 24h não terminou")
        void naoDevePontuarMissaoSocialEmCooldown() {
            long ultimaEspecial = 500_000_000L;
            long agora = ultimaEspecial + 10_000L;

            int pontos = gamificacaoService.processarMissaoSocial("autor-A", "leitor-B", agora, ultimaEspecial);

            assertEquals(0, pontos);
            verify(usuarioRepository, never()).concederPontosMissaoSocial(anyString(), anyInt(), anyLong());
        }

        @Test
        @DisplayName("Não deve conceder pontos se IDs de autor ou leitor forem nulos ou vazios")
        void naoDevePontuarComIdsInvalidos() {
            long agora = 500_000_000L;
            assertFalse(GamificacaoService.podeConcluirMissaoSocial(null, "leitor-B", agora, 0L));
            assertFalse(GamificacaoService.podeConcluirMissaoSocial("", "leitor-B", agora, 0L));
            assertFalse(GamificacaoService.podeConcluirMissaoSocial("autor-A", null, agora, 0L));
            assertFalse(GamificacaoService.podeConcluirMissaoSocial("autor-A", "  ", agora, 0L));

            GamificacaoService serviceSemRepo = new GamificacaoService();
            assertEquals(50, serviceSemRepo.processarMissaoSocial("autor-A", "leitor-B", agora, 0L));
            assertEquals(5, serviceSemRepo.processarLoginDiario("leitor-B", false, 0L, agora));
            assertEquals(5, serviceSemRepo.processarLoginDiario("leitor-B", true, 0L, agora));
        }
    }

    @Nested
    @DisplayName("Cálculos e Formatações de Ranking Global")
    class RankingTests {

        @Test
        @DisplayName("Deve calcular e formatar corretamente a posição no ranking global")
        void deveCalcularEFormatarPosicaoRanking() {
            assertEquals(1L, GamificacaoService.calcularPosicaoRanking(0L));
            assertEquals(4L, GamificacaoService.calcularPosicaoRanking(3L));
            assertEquals("#1", GamificacaoService.formatarPosicaoRanking(0L));
            assertEquals("#15", GamificacaoService.formatarPosicaoRanking(14L));
        }

        @Test
        @DisplayName("Deve rejeitar valores negativos no cálculo de ranking e índice de lista")
        void deveRejeitarPosicoesNegativas() {
            assertThrows(IllegalArgumentException.class,
                    () -> GamificacaoService.calcularPosicaoRanking(-1L));
            assertThrows(IllegalArgumentException.class,
                    () -> GamificacaoService.formatarPosicaoLista(-1));
        }

        @Test
        @DisplayName("Deve formatar itens de exibição da lista de Ranking")
        void deveFormatarItensDeListaDoRanking() {
            assertEquals("1º", GamificacaoService.formatarPosicaoLista(0));
            assertEquals("10º", GamificacaoService.formatarPosicaoLista(9));
            assertEquals("250 pts", GamificacaoService.formatarPontosRanking(250L));
            assertEquals("Usuário Anônimo", GamificacaoService.normalizarNomeRanking(null));
            assertEquals("Usuário Anônimo", GamificacaoService.normalizarNomeRanking("   "));
            assertEquals("Maria Silva", GamificacaoService.normalizarNomeRanking(" Maria Silva "));
        }
    }
}
