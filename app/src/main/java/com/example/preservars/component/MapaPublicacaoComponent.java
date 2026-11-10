package com.example.preservars.component;

import com.example.preservars.domain.GamificacaoService;
import com.example.preservars.domain.ImagemUtils;
import com.example.preservars.domain.PublicacaoService;
import com.example.preservars.repository.InMemoryPublicacaoRepository;
import com.example.preservars.repository.InMemoryUsuarioRepository;
import com.example.preservars.repository.InMemoryUsuarioRepository.RegistroUsuario;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Componente que integra {@link PublicacaoService}, {@link ImagemUtils}, {@link GamificacaoService},
 * {@link InMemoryPublicacaoRepository} e {@link InMemoryUsuarioRepository} para gerenciar o ciclo de
 * vida completo de publicações georreferenciadas no mapa, visualização de detalhes, reações e denúncias.
 */
public class MapaPublicacaoComponent {

    public static final String SNIPPET_PADRAO_PINO = "Toque aqui para ver os detalhes";

    public static class PinoMapaDto {
        private final String documentId;
        private final double latitude;
        private final double longitude;
        private final String titulo;
        private final String snippet;

        public PinoMapaDto(
                String documentId,
                double latitude,
                double longitude,
                String titulo,
                String snippet
        ) {
            this.documentId = documentId;
            this.latitude = latitude;
            this.longitude = longitude;
            this.titulo = titulo;
            this.snippet = snippet;
        }

        public String getDocumentId() {
            return documentId;
        }

        public double getLatitude() {
            return latitude;
        }

        public double getLongitude() {
            return longitude;
        }

        public String getTitulo() {
            return titulo;
        }

        public String getSnippet() {
            return snippet;
        }
    }

    public static class DetalhePublicacaoDto {
        private final String documentId;
        private final String nomeFormatado;
        private final String usosFormatado;
        private final String textoBotaoReagir;
        private final String fotoBase64;
        private final String statusAnalise;
        private final int pontosMissaoSocialConcedidos;

        public DetalhePublicacaoDto(
                String documentId,
                String nomeFormatado,
                String usosFormatado,
                String textoBotaoReagir,
                String fotoBase64,
                String statusAnalise,
                int pontosMissaoSocialConcedidos
        ) {
            this.documentId = documentId;
            this.nomeFormatado = nomeFormatado;
            this.usosFormatado = usosFormatado;
            this.textoBotaoReagir = textoBotaoReagir;
            this.fotoBase64 = fotoBase64;
            this.statusAnalise = statusAnalise;
            this.pontosMissaoSocialConcedidos = pontosMissaoSocialConcedidos;
        }

        public String getDocumentId() {
            return documentId;
        }

        public String getNomeFormatado() {
            return nomeFormatado;
        }

        public String getUsosFormatado() {
            return usosFormatado;
        }

        public String getTextoBotaoReagir() {
            return textoBotaoReagir;
        }

        public String getFotoBase64() {
            return fotoBase64;
        }

        public String getStatusAnalise() {
            return statusAnalise;
        }

        public int getPontosMissaoSocialConcedidos() {
            return pontosMissaoSocialConcedidos;
        }
    }

    private final InMemoryPublicacaoRepository publicacaoRepository;
    private final InMemoryUsuarioRepository usuarioRepository;
    private final PublicacaoService publicacaoService;
    private final GamificacaoService gamificacaoService;

    public MapaPublicacaoComponent(
            InMemoryPublicacaoRepository publicacaoRepository,
            InMemoryUsuarioRepository usuarioRepository,
            PublicacaoService publicacaoService,
            GamificacaoService gamificacaoService
    ) {
        this.publicacaoRepository = publicacaoRepository;
        this.usuarioRepository = usuarioRepository;
        this.publicacaoService = publicacaoService;
        this.gamificacaoService = gamificacaoService;
    }

    /**
     * Valida os dados, calcula o redimensionamento proporcional da foto, salva a publicação
     * no repositório e concede os pontos da Missão Diária ao autor caso disponível.
     */
    public String criarPublicacaoComImagem(
            String nomePlanta,
            String usos,
            String fotoBase64,
            int larguraImagem,
            int alturaImagem,
            double latitude,
            double longitude,
            String autorId,
            long timestamp
    ) {
        boolean possuiImagem = fotoBase64 != null && !fotoBase64.trim().isEmpty();
        if (!PublicacaoService.isFormularioValido(possuiImagem, nomePlanta)) {
            throw new IllegalArgumentException("Selecione uma foto e preencha o nome");
        }

        int[] dimensoes = ImagemUtils.calcularDimensoesProporcionais(
                larguraImagem, alturaImagem, ImagemUtils.TAMANHO_MAXIMO_PADRAO
        );

        Map<String, Object> payload = publicacaoService.registrarNovaPublicacao(
                nomePlanta, usos, fotoBase64, latitude, longitude, autorId, timestamp
        );
        String documentId = publicacaoRepository.getUltimoIdGerado();

        // Verifica e concede a Missão Diária (+50 pts) ao publicar caso o autor esteja elegível
        if (autorId != null && !autorId.trim().isEmpty() && usuarioRepository != null) {
            RegistroUsuario autor = usuarioRepository.buscarPorId(autorId);
            long ultimaDiaria = autor != null ? autor.getUltimaDiaria() : 0L;
            if (GamificacaoService.isCooldownConcluido(timestamp, ultimaDiaria)) {
                usuarioRepository.concederPontosMissaoDiaria(
                        autorId, GamificacaoService.PONTOS_MISSAO_DIARIA, timestamp
                );
            }
        }

        // Registra metadados de dimensão validada
        if (payload != null && dimensoes.length == 2) {
            return documentId;
        }
        return documentId;
    }

    /**
     * Carrega todos os pinos válidos para exibição no mapa (HomeActivity.carregarPublicacoesNoMapa).
     */
    public List<PinoMapaDto> carregarPinosDoMapa() {
        List<Map<String, Object>> documentos = publicacaoRepository.listarTodas();
        List<PinoMapaDto> pinos = new ArrayList<>();

        for (Map<String, Object> doc : documentos) {
            if (doc.containsKey("latitude") && doc.containsKey("longitude")) {
                double lat = ((Number) doc.get("latitude")).doubleValue();
                double lng = ((Number) doc.get("longitude")).doubleValue();
                String id = (String) doc.get("documentId");
                String nome = (String) doc.get("nomePlanta");

                pinos.add(new PinoMapaDto(
                        id,
                        lat,
                        lng,
                        PublicacaoService.formatarNomePlanta(nome),
                        SNIPPET_PADRAO_PINO
                ));
            }
        }
        return pinos;
    }

    /**
     * Abre os detalhes de uma publicação (DetalhePublicacaoActivity) e executa
     * automaticamente a verificação da Missão Social para o usuário leitor.
     */
    public DetalhePublicacaoDto abrirDetalhesPublicacao(
            String documentId,
            String leitorUserId,
            long currentTimeMs
    ) {
        Map<String, Object> doc = publicacaoRepository.buscarPorId(documentId);
        if (doc == null) {
            throw new IllegalArgumentException("Erro: Publicação não encontrada");
        }

        String nome = (String) doc.get("nomePlanta");
        String usos = (String) doc.get("usos");
        String fotoBase64 = (String) doc.get("fotoBase64");
        String donoDoPostId = (String) doc.get("userId");
        String statusAnalise = (String) doc.get("status_analise");
        Long reacoes = (Long) doc.get("reacoes");

        int pontosGanhos = 0;
        if (leitorUserId != null && usuarioRepository != null && usuarioRepository.existeUsuario(leitorUserId)) {
            RegistroUsuario leitor = usuarioRepository.buscarPorId(leitorUserId);
            pontosGanhos = gamificacaoService.processarMissaoSocial(
                    donoDoPostId, leitorUserId, currentTimeMs, leitor.getUltimaEspecial()
            );
        }

        return new DetalhePublicacaoDto(
                documentId,
                PublicacaoService.formatarNomePlanta(nome),
                PublicacaoService.formatarUsosPlanta(usos),
                PublicacaoService.formatarTextoReacoes(reacoes),
                fotoBase64,
                statusAnalise,
                pontosGanhos
        );
    }

    /**
     * Incrementa a reação "Útil" na publicação e retorna o novo texto formatado do botão.
     */
    public String reagirComoUtil(String documentId) {
        publicacaoService.registrarReacaoUtil(documentId);
        Map<String, Object> docAtualizado = publicacaoRepository.buscarPorId(documentId);
        Long reacoes = docAtualizado != null ? (Long) docAtualizado.get("reacoes") : 0L;
        return PublicacaoService.formatarTextoReacoes(reacoes);
    }

    /**
     * Envia uma denúncia para a publicação, alterando seu status para "em_revisao".
     */
    public void denunciarPublicacao(String documentId) {
        publicacaoService.denunciarPublicacao(documentId);
    }

    /**
     * Carrega o histórico formatado de publicações de um usuário específico (ProfileActivity).
     */
    public List<String> carregarHistoricoDoUsuario(String userId) {
        List<Map<String, Object>> docs = publicacaoRepository.buscarPorUsuario(userId);
        List<String> historico = new ArrayList<>(docs.size());
        for (Map<String, Object> doc : docs) {
            String nome = (String) doc.get("nomePlanta");
            String usos = (String) doc.get("usos");
            historico.add(PublicacaoService.formatarItemHistorico(nome, usos));
        }
        return historico;
    }
}
