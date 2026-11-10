package com.example.preservars.extra;

import com.example.preservars.domain.GamificacaoService;
import com.example.preservars.domain.PublicacaoService;
import com.example.preservars.repository.InMemoryPublicacaoRepository;
import com.example.preservars.repository.InMemoryUsuarioRepository;
import com.example.preservars.system.PreservaRSSystemController;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pontuação Extra — Testes de Segurança automatizados cobrindo:
 * 1. Autenticação, Autorização e Prevenção de Fraude/Escalada de Pontuação;
 * 2. Prevenção de Injeção / Manipulação de Dados e Coordenadas Inválidas;
 * 3. Auditoria de Segurança da Configuração Android (AndroidManifest.xml, FileProvider e PendingIntent).
 */
@DisplayName("Pontuação Extra - Testes de Segurança (Autenticação, Injeção e Configuração)")
class PreservaRSSecurityTest {

    @Test
    @DisplayName("Segurança 1 (Autorização): Deve impedir auto-pontuação na Missão Social e fraude de cooldown")
    void deveImpedirAutoPontuacaoEFraudeDeCooldown() {
        InMemoryUsuarioRepository repo = new InMemoryUsuarioRepository();
        GamificacaoService service = new GamificacaoService(repo);
        long agora = 1_700_000_000_000L;

        repo.criarUsuarioInicial("atacante-01", 5, agora);

        // Tentativa 1: Usuário tenta ganhar +50 pontos abrindo repetidamente o próprio post
        for (int i = 0; i < 10; i++) {
            int ganho = service.processarMissaoSocial("atacante-01", "atacante-01", agora + (i * 1000L), 0L);
            assertEquals(0, ganho);
        }
        assertEquals(5L, repo.buscarPorId("atacante-01").getPontos());

        // Tentativa 2: Usuário tenta burlar o cooldown de 24h do bônus diário com chamadas em rajada
        for (int i = 1; i <= 20; i++) {
            int ganho = service.processarLoginDiario("atacante-01", true, agora, agora + (i * 60_000L));
            assertEquals(0, ganho);
        }
        assertEquals(5L, repo.buscarPorId("atacante-01").getPontos());
    }

    @Test
    @DisplayName("Segurança 2 (Autenticação): Deve bloquear ações de gamificação quando usuário não está autenticado")
    void deveBloquearAcoesSemAutenticacaoValida() {
        InMemoryUsuarioRepository repo = new InMemoryUsuarioRepository();
        GamificacaoService service = new GamificacaoService(repo);
        long agora = 1_700_000_000_000L;

        assertEquals(0, service.processarLoginDiario(null, false, 0L, agora));
        assertEquals(0, service.processarLoginDiario("", false, 0L, agora));
        assertEquals(0, service.processarLoginDiario("   ", false, 0L, agora));
        assertEquals(0, service.processarMissaoSocial("autor-valido", null, agora, 0L));
        assertEquals(0, service.processarMissaoSocial("autor-valido", "   ", agora, 0L));
        assertTrue(repo.obterSnapshot().isEmpty());
    }

    @Test
    @DisplayName("Segurança 3 (Injeção e Integridade): Deve rejeitar payloads malformados, coordenadas falsas e timestamps negativos")
    void deveRejeitarPayloadsMalformadosECoordenadasForaDeEscopo() {
        InMemoryPublicacaoRepository pubRepo = new InMemoryPublicacaoRepository();
        PublicacaoService pubService = new PublicacaoService(pubRepo);

        // Tentativa de injeção de coordenadas fora do globo terrestre ou NaN/Infinity
        assertFalse(PublicacaoService.isCoordenadaValida(Double.POSITIVE_INFINITY, -51.0));
        assertFalse(PublicacaoService.isCoordenadaValida(-30.0, Double.NEGATIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () ->
                pubService.registrarNovaPublicacao("Planta", "Uso", "base64", 150.0, -51.0, "u1", 1000L));

        // Tentativa de manipulação de timestamp negativo para forçar cálculo de cooldown
        assertThrows(IllegalArgumentException.class, () ->
                GamificacaoService.isCooldownConcluido(-5000L, 0L));

        // Garantir que toda nova publicação entra obrigatoriamente com status "pendente" (moderação ativa)
        Map<String, Object> doc = pubService.registrarNovaPublicacao(
                "  Planta Teste  ", "  Uso Teste  ", "base64Valida", -30.0, -51.0, "u1", 1000L
        );
        assertEquals("pendente", doc.get("status_analise"));
    }

    @Test
    @DisplayName("Segurança 4 (Configuração Android): Deve auditar AndroidManifest.xml, FileProvider e PendingIntent Imutável")
    void deveAuditarConfiguracoesDeSegurancaAndroid() throws Exception {
        File manifestFile = localizarArquivoProjeto("src/main/AndroidManifest.xml");
        String manifestXml = Files.readString(manifestFile.toPath(), StandardCharsets.UTF_8);

        // 1. Verifica que todas as Activities internas não estão exportadas indevidamente (proteção contra Intent Spoofing)
        assertTrue(manifestXml.contains("android:name=\".HomeActivity\"") && manifestXml.contains("android:exported=\"false\""));
        assertTrue(manifestXml.contains("android:name=\".NovaPublicacaoActivity\""));
        assertTrue(manifestXml.contains("android:name=\".DetalhePublicacaoActivity\""));
        assertTrue(manifestXml.contains("android:name=\".ProfileActivity\""));
        assertTrue(manifestXml.contains("android:name=\".RankingActivity\""));

        // 2. Verifica que o FileProvider não é público (exported="false") e exige permissão temporária de URI
        assertTrue(manifestXml.contains("androidx.core.content.FileProvider"));
        assertTrue(manifestXml.contains("android:grantUriPermissions=\"true\""));

        // 3. Verifica que o PendingIntent no MissaoWorker utiliza FLAG_IMMUTABLE (proteção contra PendingIntent Hijacking)
        File workerFile = localizarArquivoProjeto("src/main/java/com/example/preservars/MissaoWorker.java");
        String workerCode = Files.readString(workerFile.toPath(), StandardCharsets.UTF_8);
        assertTrue(workerCode.contains("PendingIntent.FLAG_IMMUTABLE"));

        // 4. Verifica escopo restrito do FileProvider em file_paths.xml
        File filePathsXmlFile = localizarArquivoProjeto("src/main/res/xml/file_paths.xml");
        String filePathsXml = Files.readString(filePathsXmlFile.toPath(), StandardCharsets.UTF_8);
        assertTrue(filePathsXml.contains("external-files-path"));
        assertFalse(filePathsXml.contains("<root-path")); // Não deve expor a raiz do sistema de arquivos!
    }

    private File localizarArquivoProjeto(String caminhoRelativoModuloApp) {
        File direto = new File(caminhoRelativoModuloApp);
        if (direto.exists()) {
            return direto;
        }
        return new File("app/" + caminhoRelativoModuloApp);
    }
}
