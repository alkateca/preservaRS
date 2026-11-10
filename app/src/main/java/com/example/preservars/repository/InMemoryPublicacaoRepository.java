package com.example.preservars.repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Implementação de repositório de publicações com persistência estruturada em memória
 * (simulando a coleção "publicacoes" do Cloud Firestore) para testes de componente e integração.
 */
public class InMemoryPublicacaoRepository implements PublicacaoRepository {

    private final Map<String, Map<String, Object>> colecaoPublicacoes = new LinkedHashMap<>();
    private final AtomicInteger sequenciaId = new AtomicInteger(1);
    private String ultimoIdGerado;

    @Override
    public synchronized void salvarPublicacao(Map<String, Object> dadosPublicacao) {
        String id = "pub-" + sequenciaId.getAndIncrement();
        Map<String, Object> documento = new HashMap<>(dadosPublicacao);
        documento.put("documentId", id);
        if (!documento.containsKey("reacoes")) {
            documento.put("reacoes", 0L);
        }
        colecaoPublicacoes.put(id, documento);
        ultimoIdGerado = id;
    }

    @Override
    public synchronized void incrementarReacao(String documentId) {
        Map<String, Object> doc = colecaoPublicacoes.get(documentId);
        if (doc == null) {
            throw new IllegalArgumentException("Publicação não encontrada: " + documentId);
        }
        Long atual = (Long) doc.getOrDefault("reacoes", 0L);
        doc.put("reacoes", (atual != null ? atual : 0L) + 1L);
    }

    @Override
    public synchronized void atualizarStatusAnalise(String documentId, String novoStatus) {
        Map<String, Object> doc = colecaoPublicacoes.get(documentId);
        if (doc == null) {
            throw new IllegalArgumentException("Publicação não encontrada: " + documentId);
        }
        doc.put("status_analise", novoStatus);
    }

    public synchronized String getUltimoIdGerado() {
        return ultimoIdGerado;
    }

    public synchronized Map<String, Object> buscarPorId(String documentId) {
        Map<String, Object> doc = colecaoPublicacoes.get(documentId);
        return doc != null ? new HashMap<>(doc) : null;
    }

    public synchronized List<Map<String, Object>> listarTodas() {
        return colecaoPublicacoes.values().stream()
                .map(HashMap::new)
                .collect(Collectors.toList());
    }

    public synchronized List<Map<String, Object>> buscarPorUsuario(String userId) {
        return colecaoPublicacoes.values().stream()
                .filter(doc -> userId != null && userId.equals(doc.get("userId")))
                .map(HashMap::new)
                .collect(Collectors.toList());
    }

    public synchronized int totalPublicacoes() {
        return colecaoPublicacoes.size();
    }
}
