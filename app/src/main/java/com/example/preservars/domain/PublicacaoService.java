package com.example.preservars.domain;

import com.example.preservars.repository.PublicacaoRepository;

import java.util.HashMap;
import java.util.Map;

/**
 * Serviço de domínio responsável pelas regras de validação, criação, formatação
 * e moderação de publicações de plantas no PreservaRS.
 */
public class PublicacaoService {

    public static final String STATUS_PENDENTE = "pendente";
    public static final String STATUS_EM_REVISAO = "em_revisao";
    public static final String NOME_PADRAO = "Planta sem nome";
    public static final String USOS_PADRAO = "Sem informações.";

    private final PublicacaoRepository publicacaoRepository;

    public PublicacaoService() {
        this(null);
    }

    public PublicacaoService(PublicacaoRepository publicacaoRepository) {
        this.publicacaoRepository = publicacaoRepository;
    }

    /**
     * Verifica se os dados essenciais de uma nova publicação são válidos.
     */
    public static boolean isFormularioValido(boolean possuiImagem, String nomePlanta) {
        return possuiImagem && nomePlanta != null && !nomePlanta.trim().isEmpty();
    }

    /**
     * Verifica se um par de coordenadas geográficas (latitude e longitude) está dentro
     * dos limites geográficos válidos da Terra.
     */
    public static boolean isCoordenadaValida(double latitude, double longitude) {
        if (Double.isNaN(latitude) || Double.isNaN(longitude)) {
            return false;
        }
        return latitude >= -90.0 && latitude <= 90.0 && longitude >= -180.0 && longitude <= 180.0;
    }

    /**
     * Constrói o mapa de atributos de uma nova publicação para persistência no Firestore.
     */
    public static Map<String, Object> construirPayloadPublicacao(
            String nomePlanta,
            String usos,
            String fotoBase64,
            double latitude,
            double longitude,
            String userId,
            long timestamp
    ) {
        if (nomePlanta == null || nomePlanta.trim().isEmpty()) {
            throw new IllegalArgumentException("O nome da planta é obrigatório");
        }
        if (fotoBase64 == null || fotoBase64.trim().isEmpty()) {
            throw new IllegalArgumentException("A foto em Base64 é obrigatória");
        }
        if (!isCoordenadaValida(latitude, longitude)) {
            throw new IllegalArgumentException("Coordenadas geográficas inválidas");
        }

        Map<String, Object> publicacao = new HashMap<>();
        publicacao.put("nomePlanta", nomePlanta.trim());
        publicacao.put("usos", usos != null ? usos.trim() : "");
        publicacao.put("fotoBase64", fotoBase64);
        publicacao.put("latitude", latitude);
        publicacao.put("longitude", longitude);
        publicacao.put("status_analise", STATUS_PENDENTE);
        if (userId != null && !userId.trim().isEmpty()) {
            publicacao.put("userId", userId);
        }
        publicacao.put("timestamp", timestamp);
        return publicacao;
    }

    /**
     * Registra uma nova publicação utilizando o repositório configurado.
     */
    public Map<String, Object> registrarNovaPublicacao(
            String nomePlanta,
            String usos,
            String fotoBase64,
            double latitude,
            double longitude,
            String userId,
            long timestamp
    ) {
        Map<String, Object> payload = construirPayloadPublicacao(
                nomePlanta, usos, fotoBase64, latitude, longitude, userId, timestamp
        );
        if (publicacaoRepository != null) {
            publicacaoRepository.salvarPublicacao(payload);
        }
        return payload;
    }

    /**
     * Registra uma reação "Útil" em uma publicação existente.
     */
    public void registrarReacaoUtil(String documentId) {
        if (documentId == null || documentId.trim().isEmpty()) {
            throw new IllegalArgumentException("ID do documento não pode ser nulo ou vazio");
        }
        if (publicacaoRepository != null) {
            publicacaoRepository.incrementarReacao(documentId);
        }
    }

    /**
     * Registra uma denúncia em uma publicação, alterando seu status para revisão.
     */
    public void denunciarPublicacao(String documentId) {
        if (documentId == null || documentId.trim().isEmpty()) {
            throw new IllegalArgumentException("ID do documento não pode ser nulo ou vazio");
        }
        if (publicacaoRepository != null) {
            publicacaoRepository.atualizarStatusAnalise(documentId, STATUS_EM_REVISAO);
        }
    }

    /**
     * Formata o nome da planta para exibição na tela de detalhes.
     */
    public static String formatarNomePlanta(String nome) {
        return (nome != null && !nome.trim().isEmpty()) ? nome : NOME_PADRAO;
    }

    /**
     * Formata os usos da planta para exibição na tela de detalhes.
     */
    public static String formatarUsosPlanta(String usos) {
        return (usos != null && !usos.trim().isEmpty()) ? usos : USOS_PADRAO;
    }

    /**
     * Formata o texto do botão de reação "Útil (X)".
     */
    public static String formatarTextoReacoes(Long reacoes) {
        long total = (reacoes != null && reacoes > 0) ? reacoes : 0L;
        return "Útil (" + total + ")";
    }

    /**
     * Formata uma linha do histórico de publicações do usuário no perfil.
     */
    public static String formatarItemHistorico(String nomePlanta, String usos) {
        String nomeFormatado = formatarNomePlanta(nomePlanta);
        String usosFormatado = (usos != null && !usos.trim().isEmpty()) ? usos : USOS_PADRAO;
        return nomeFormatado + " - " + usosFormatado;
    }
}
