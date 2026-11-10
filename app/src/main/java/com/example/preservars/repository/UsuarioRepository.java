package com.example.preservars.repository;

/**
 * Interface de repositório para operações de persistência de usuários e gamificação.
 */
public interface UsuarioRepository {

    /**
     * Incrementa os pontos do usuário pelo bônus diário e atualiza o timestamp do último login.
     *
     * @param userId      ID do usuário autenticado
     * @param pontosBonus quantidade de pontos a incrementar
     * @param timestamp   timestamp atual em milissegundos
     */
    void concederBonusDiario(String userId, int pontosBonus, long timestamp);

    /**
     * Cria o registro inicial do usuário no primeiro acesso já com os pontos iniciais.
     *
     * @param userId         ID do usuário autenticado
     * @param pontosIniciais quantidade inicial de pontos
     * @param timestamp      timestamp atual em milissegundos
     */
    void criarUsuarioInicial(String userId, int pontosIniciais, long timestamp);

    /**
     * Concede os pontos da missão social e atualiza o timestamp da última missão especial.
     *
     * @param userId       ID do usuário autenticado
     * @param pontosMissao quantidade de pontos da missão
     * @param timestamp    timestamp atual em milissegundos
     */
    void concederPontosMissaoSocial(String userId, int pontosMissao, long timestamp);
}
