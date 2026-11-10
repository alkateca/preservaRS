package com.example.preservars.component;

import com.example.preservars.domain.GamificacaoService;
import com.example.preservars.repository.InMemoryUsuarioRepository;
import com.example.preservars.repository.InMemoryUsuarioRepository.RegistroUsuario;

import java.util.ArrayList;
import java.util.List;

/**
 * Componente que integra o serviço de gamificação ({@link GamificacaoService}) com o
 * repositório de persistência de usuários ({@link InMemoryUsuarioRepository}) para
 * compor o painel de perfil e a listagem do Ranking Global.
 */
public class RankingComponent {

    public static final int LIMITE_PADRAO_RANKING = 50;

    public static class ItemRankingDto {
        private final String posicaoFormatada;
        private final String nomeExibicao;
        private final String pontosFormatados;
        private final String fotoUrl;
        private final long pontosBrutos;

        public ItemRankingDto(
                String posicaoFormatada,
                String nomeExibicao,
                String pontosFormatados,
                String fotoUrl,
                long pontosBrutos
        ) {
            this.posicaoFormatada = posicaoFormatada;
            this.nomeExibicao = nomeExibicao;
            this.pontosFormatados = pontosFormatados;
            this.fotoUrl = fotoUrl;
            this.pontosBrutos = pontosBrutos;
        }

        public String getPosicaoFormatada() {
            return posicaoFormatada;
        }

        public String getNomeExibicao() {
            return nomeExibicao;
        }

        public String getPontosFormatados() {
            return pontosFormatados;
        }

        public String getFotoUrl() {
            return fotoUrl;
        }

        public long getPontosBrutos() {
            return pontosBrutos;
        }
    }

    public static class PainelPerfilDto {
        private final String userId;
        private final String nome;
        private final String email;
        private final long pontos;
        private final String posicaoRankingFormatada;
        private final String statusMissaoDiaria;
        private final String statusMissaoSocial;

        public PainelPerfilDto(
                String userId,
                String nome,
                String email,
                long pontos,
                String posicaoRankingFormatada,
                String statusMissaoDiaria,
                String statusMissaoSocial
        ) {
            this.userId = userId;
            this.nome = nome;
            this.email = email;
            this.pontos = pontos;
            this.posicaoRankingFormatada = posicaoRankingFormatada;
            this.statusMissaoDiaria = statusMissaoDiaria;
            this.statusMissaoSocial = statusMissaoSocial;
        }

        public String getUserId() {
            return userId;
        }

        public String getNome() {
            return nome;
        }

        public String getEmail() {
            return email;
        }

        public long getPontos() {
            return pontos;
        }

        public String getPosicaoRankingFormatada() {
            return posicaoRankingFormatada;
        }

        public String getStatusMissaoDiaria() {
            return statusMissaoDiaria;
        }

        public String getStatusMissaoSocial() {
            return statusMissaoSocial;
        }
    }

    private final InMemoryUsuarioRepository usuarioRepository;
    private final GamificacaoService gamificacaoService;

    public RankingComponent(
            InMemoryUsuarioRepository usuarioRepository,
            GamificacaoService gamificacaoService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.gamificacaoService = gamificacaoService;
    }

    /**
     * Registra a entrada do usuário no app (HomeActivity), concedendo o bônus inicial
     * ou diário caso o cooldown de 24h tenha sido cumprido.
     */
    public int registrarAcessoDiario(
            String userId,
            String nome,
            String email,
            String fotoUrl,
            long currentTimeMs
    ) {
        boolean existe = usuarioRepository.existeUsuario(userId);
        long ultimoLogin = existe ? usuarioRepository.buscarPorId(userId).getUltimoLogin() : 0L;
        int pontosGanhos = gamificacaoService.processarLoginDiario(userId, existe, ultimoLogin, currentTimeMs);
        usuarioRepository.salvarDadosPerfil(userId, nome, email, fotoUrl);
        return pontosGanhos;
    }

    /**
     * Monta o painel consolidado do perfil do usuário (ProfileActivity), integrando
     * dados cadastrais, pontuação, posição no ranking global e status das missões.
     */
    public PainelPerfilDto carregarPainelPerfil(String userId, long currentTimeMs) {
        RegistroUsuario registro = usuarioRepository.buscarPorId(userId);
        if (registro == null) {
            throw new IllegalArgumentException("Usuário não encontrado: " + userId);
        }

        long pessoasNaFrente = usuarioRepository.contarUsuariosComMaisPontos(registro.getPontos());
        String posicaoFormatada = GamificacaoService.formatarPosicaoRanking(pessoasNaFrente);
        String statusDiaria = GamificacaoService.formatarStatusMissaoDiaria(
                currentTimeMs, registro.getUltimaDiaria()
        );
        String statusSocial = GamificacaoService.formatarStatusMissaoSocial(
                currentTimeMs, registro.getUltimaEspecial()
        );

        return new PainelPerfilDto(
                registro.getUserId(),
                GamificacaoService.normalizarNomeRanking(registro.getNome()),
                registro.getEmail() != null ? registro.getEmail() : "",
                registro.getPontos(),
                posicaoFormatada,
                statusDiaria,
                statusSocial
        );
    }

    /**
     * Gera a lista ordenada de itens do Ranking Global (RankingActivity) limitada aos
     * top 50 usuários por pontuação decrescente.
     */
    public List<ItemRankingDto> carregarListaRankingTop50() {
        return carregarListaRanking(LIMITE_PADRAO_RANKING);
    }

    public List<ItemRankingDto> carregarListaRanking(int limite) {
        List<RegistroUsuario> topUsuarios = usuarioRepository.buscarTopUsuariosPorPontos(limite);
        List<ItemRankingDto> itens = new ArrayList<>(topUsuarios.size());

        for (int i = 0; i < topUsuarios.size(); i++) {
            RegistroUsuario u = topUsuarios.get(i);
            itens.add(new ItemRankingDto(
                    GamificacaoService.formatarPosicaoLista(i),
                    GamificacaoService.normalizarNomeRanking(u.getNome()),
                    GamificacaoService.formatarPontosRanking(u.getPontos()),
                    u.getFotoUrl() != null ? u.getFotoUrl() : "",
                    u.getPontos()
            ));
        }
        return itens;
    }
}
