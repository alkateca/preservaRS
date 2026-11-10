package com.example.preservars.domain;

import com.example.preservars.repository.UsuarioRepository;

/**
 * Serviço de domínio responsável pelas regras de negócio de gamificação,
 * missões diárias/sociais, bônus de login e cálculos de ranking do PreservaRS.
 */
public class GamificacaoService {

    public static final long COOLDOWN_24H_MS = 86_400_000L;
    public static final long UMA_HORA_MS = 3_600_000L;
    public static final int PONTOS_BONUS_DIARIO = 5;
    public static final int PONTOS_MISSAO_SOCIAL = 50;
    public static final int PONTOS_MISSAO_DIARIA = 50;

    private final UsuarioRepository usuarioRepository;

    public GamificacaoService() {
        this(null);
    }

    public GamificacaoService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Verifica se já se passaram mais de 24 horas (86.400.000 ms) desde a última execução.
     */
    public static boolean isCooldownConcluido(long currentTimeMs, long ultimaExecucaoMs) {
        if (currentTimeMs < 0 || ultimaExecucaoMs < 0) {
            throw new IllegalArgumentException("Timestamps não podem ser negativos");
        }
        return (currentTimeMs - ultimaExecucaoMs) > COOLDOWN_24H_MS;
    }

    /**
     * Calcula quantas horas restam para completar o ciclo de 24 horas.
     * Caso o valor calculado seja menor ou igual a 0, retorna no mínimo 1 hora.
     */
    public static long calcularHorasRestantes(long currentTimeMs, long ultimaExecucaoMs) {
        if (isCooldownConcluido(currentTimeMs, ultimaExecucaoMs)) {
            return 0L;
        }
        long tempoDecorrido = Math.max(0L, currentTimeMs - ultimaExecucaoMs);
        long horasRestantes = 24L - (tempoDecorrido / UMA_HORA_MS);
        return horasRestantes <= 0L ? 1L : horasRestantes;
    }

    /**
     * Retorna o texto formatado do status da Missão Diária exibido na ProfileActivity.
     */
    public static String formatarStatusMissaoDiaria(long currentTimeMs, long ultimaDiariaMs) {
        if (isCooldownConcluido(currentTimeMs, ultimaDiariaMs)) {
            return "Missão Diária: DISPONÍVEL (+50 Pts)";
        }
        long horasRestantes = calcularHorasRestantes(currentTimeMs, ultimaDiariaMs);
        return "Missão Diária: Concluída! Retorna em " + horasRestantes + "h";
    }

    /**
     * Retorna o texto formatado do status da Missão Social exibido na ProfileActivity.
     */
    public static String formatarStatusMissaoSocial(long currentTimeMs, long ultimaEspecialMs) {
        if (isCooldownConcluido(currentTimeMs, ultimaEspecialMs)) {
            return "Missão Social: Ver outro post (+50 Pts)";
        }
        long horasRestantes = calcularHorasRestantes(currentTimeMs, ultimaEspecialMs);
        return "Missão Social: Concluída! Retorna em " + horasRestantes + "h";
    }

    /**
     * Verifica se o usuário cumpre todas as regras para concluir a Missão Social:
     * 1. O post possui dono válido e o usuário atual está autenticado;
     * 2. O dono do post NÃO é o próprio usuário;
     * 3. Já se passaram mais de 24 horas desde a última missão especial.
     */
    public static boolean podeConcluirMissaoSocial(
            String donoDoPostId,
            String meuId,
            long currentTimeMs,
            long ultimaEspecialMs
    ) {
        if (donoDoPostId == null || donoDoPostId.trim().isEmpty()) {
            return false;
        }
        if (meuId == null || meuId.trim().isEmpty()) {
            return false;
        }
        if (donoDoPostId.equals(meuId)) {
            return false;
        }
        return isCooldownConcluido(currentTimeMs, ultimaEspecialMs);
    }

    /**
     * Processa o login diário de um usuário junto ao repositório.
     *
     * @return quantidade de pontos concedidos (5 se elegível ou primeiro acesso, 0 caso contrário)
     */
    public int processarLoginDiario(
            String userId,
            boolean usuarioJaExiste,
            long ultimoLoginMs,
            long currentTimeMs
    ) {
        if (userId == null || userId.trim().isEmpty()) {
            return 0;
        }
        if (!usuarioJaExiste) {
            if (usuarioRepository != null) {
                usuarioRepository.criarUsuarioInicial(userId, PONTOS_BONUS_DIARIO, currentTimeMs);
            }
            return PONTOS_BONUS_DIARIO;
        }
        if (isCooldownConcluido(currentTimeMs, ultimoLoginMs)) {
            if (usuarioRepository != null) {
                usuarioRepository.concederBonusDiario(userId, PONTOS_BONUS_DIARIO, currentTimeMs);
            }
            return PONTOS_BONUS_DIARIO;
        }
        return 0;
    }

    /**
     * Processa a avaliação e concessão de pontos da Missão Social ao visualizar uma publicação.
     *
     * @return quantidade de pontos concedidos (50 se elegível, 0 caso contrário)
     */
    public int processarMissaoSocial(
            String donoDoPostId,
            String meuId,
            long currentTimeMs,
            long ultimaEspecialMs
    ) {
        if (podeConcluirMissaoSocial(donoDoPostId, meuId, currentTimeMs, ultimaEspecialMs)) {
            if (usuarioRepository != null) {
                usuarioRepository.concederPontosMissaoSocial(meuId, PONTOS_MISSAO_SOCIAL, currentTimeMs);
            }
            return PONTOS_MISSAO_SOCIAL;
        }
        return 0;
    }

    /**
     * Calcula a posição do usuário no ranking global a partir da quantidade de usuários
     * com pontuação estritamente superior.
     */
    public static long calcularPosicaoRanking(long pessoasNaFrente) {
        if (pessoasNaFrente < 0) {
            throw new IllegalArgumentException("Quantidade de pessoas na frente não pode ser negativa");
        }
        return pessoasNaFrente + 1L;
    }

    /**
     * Formata a posição do ranking global para exibição no painel do perfil (ex.: "#1").
     */
    public static String formatarPosicaoRanking(long pessoasNaFrente) {
        return "#" + calcularPosicaoRanking(pessoasNaFrente);
    }

    /**
     * Formata o rótulo de posição na lista do RankingActivity (ex.: "1º").
     */
    public static String formatarPosicaoLista(int indiceZeroBased) {
        if (indiceZeroBased < 0) {
            throw new IllegalArgumentException("Índice não pode ser negativo");
        }
        return (indiceZeroBased + 1) + "º";
    }

    /**
     * Formata os pontos na lista de ranking (ex.: "150 pts").
     */
    public static String formatarPontosRanking(long pontos) {
        return pontos + " pts";
    }

    /**
     * Normaliza o nome de exibição do usuário no ranking quando ausente.
     */
    public static String normalizarNomeRanking(String nome) {
        if (nome == null || nome.trim().isEmpty()) {
            return "Usuário Anônimo";
        }
        return nome.trim();
    }
}
