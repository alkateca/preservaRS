package com.example.preservars.repository;

import java.util.Map;

/**
 * Interface de repositório para operações de persistência de publicações de plantas.
 */
public interface PublicacaoRepository {

    /**
     * Salva uma nova publicação no banco de dados.
     *
     * @param dadosPublicacao mapa contendo os campos da publicação
     */
    void salvarPublicacao(Map<String, Object> dadosPublicacao);

    /**
     * Incrementa o contador de reações ("Útil") de uma publicação.
     *
     * @param documentId ID do documento da publicação
     */
    void incrementarReacao(String documentId);

    /**
     * Atualiza o status de análise de uma publicação denunciada.
     *
     * @param documentId ID do documento da publicação
     * @param novoStatus novo status de moderação (ex.: "em_revisao")
     */
    void atualizarStatusAnalise(String documentId, String novoStatus);
}
