package com.example.preservars.repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Implementação de repositório de usuários com persistência em memória estruturada
 * (simulando a coleção "usuarios" do Cloud Firestore) para testes de componente e integração.
 */
public class InMemoryUsuarioRepository implements UsuarioRepository {

    public static class RegistroUsuario {
        private final String userId;
        private String nome;
        private String email;
        private String fotoUrl;
        private long pontos;
        private long ultimoLogin;
        private long ultimaDiaria;
        private long ultimaEspecial;

        public RegistroUsuario(String userId) {
            this.userId = userId;
        }

        public String getUserId() {
            return userId;
        }

        public String getNome() {
            return nome;
        }

        public void setNome(String nome) {
            this.nome = nome;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getFotoUrl() {
            return fotoUrl;
        }

        public void setFotoUrl(String fotoUrl) {
            this.fotoUrl = fotoUrl;
        }

        public long getPontos() {
            return pontos;
        }

        public void setPontos(long pontos) {
            this.pontos = pontos;
        }

        public long getUltimoLogin() {
            return ultimoLogin;
        }

        public void setUltimoLogin(long ultimoLogin) {
            this.ultimoLogin = ultimoLogin;
        }

        public long getUltimaDiaria() {
            return ultimaDiaria;
        }

        public void setUltimaDiaria(long ultimaDiaria) {
            this.ultimaDiaria = ultimaDiaria;
        }

        public long getUltimaEspecial() {
            return ultimaEspecial;
        }

        public void setUltimaEspecial(long ultimaEspecial) {
            this.ultimaEspecial = ultimaEspecial;
        }
    }

    private final Map<String, RegistroUsuario> tabelaUsuarios = new ConcurrentHashMap<>();

    @Override
    public void concederBonusDiario(String userId, int pontosBonus, long timestamp) {
        RegistroUsuario registro = tabelaUsuarios.computeIfAbsent(userId, RegistroUsuario::new);
        registro.setPontos(registro.getPontos() + pontosBonus);
        registro.setUltimoLogin(timestamp);
    }

    @Override
    public void criarUsuarioInicial(String userId, int pontosIniciais, long timestamp) {
        RegistroUsuario registro = tabelaUsuarios.computeIfAbsent(userId, RegistroUsuario::new);
        registro.setPontos(pontosIniciais);
        registro.setUltimoLogin(timestamp);
    }

    @Override
    public void concederPontosMissaoSocial(String userId, int pontosMissao, long timestamp) {
        RegistroUsuario registro = tabelaUsuarios.computeIfAbsent(userId, RegistroUsuario::new);
        registro.setPontos(registro.getPontos() + pontosMissao);
        registro.setUltimaEspecial(timestamp);
    }

    public void concederPontosMissaoDiaria(String userId, int pontosMissao, long timestamp) {
        RegistroUsuario registro = tabelaUsuarios.computeIfAbsent(userId, RegistroUsuario::new);
        registro.setPontos(registro.getPontos() + pontosMissao);
        registro.setUltimaDiaria(timestamp);
    }

    public void salvarDadosPerfil(String userId, String nome, String email, String fotoUrl) {
        RegistroUsuario registro = tabelaUsuarios.computeIfAbsent(userId, RegistroUsuario::new);
        if (nome != null) {
            registro.setNome(nome);
        }
        if (email != null) {
            registro.setEmail(email);
        }
        if (fotoUrl != null) {
            registro.setFotoUrl(fotoUrl);
        }
    }

    public boolean existeUsuario(String userId) {
        return tabelaUsuarios.containsKey(userId);
    }

    public RegistroUsuario buscarPorId(String userId) {
        return tabelaUsuarios.get(userId);
    }

    public long contarUsuariosComMaisPontos(long meusPontos) {
        return tabelaUsuarios.values().stream()
                .filter(u -> u.getPontos() > meusPontos)
                .count();
    }

    public List<RegistroUsuario> buscarTopUsuariosPorPontos(int limite) {
        if (limite <= 0) {
            throw new IllegalArgumentException("O limite deve ser maior que zero");
        }
        List<RegistroUsuario> copia = new ArrayList<>(tabelaUsuarios.values());
        copia.sort(Comparator.comparingLong(RegistroUsuario::getPontos).reversed()
                .thenComparing(RegistroUsuario::getUserId));
        return copia.stream().limit(limite).collect(Collectors.toList());
    }

    public Map<String, RegistroUsuario> obterSnapshot() {
        return new HashMap<>(tabelaUsuarios);
    }
}
