package com.example.preservars.component;

import com.example.preservars.component.MapaPublicacaoComponent.DetalhePublicacaoDto;
import com.example.preservars.component.MapaPublicacaoComponent.PinoMapaDto;
import com.example.preservars.domain.GamificacaoService;
import com.example.preservars.domain.PublicacaoService;
import com.example.preservars.repository.InMemoryPublicacaoRepository;
import com.example.preservars.repository.InMemoryUsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Testes de Componente - MapaPublicacaoComponent e Integração de Módulos")
class MapaPublicacaoComponentTest {

    private InMemoryPublicacaoRepository publicacaoRepository;
    private InMemoryUsuarioRepository usuarioRepository;
    private PublicacaoService publicacaoService;
    private GamificacaoService gamificacaoService;
    private MapaPublicacaoComponent mapaComponent;

    @BeforeEach
    void setUp() {
        publicacaoRepository = new InMemoryPublicacaoRepository();
        usuarioRepository = new InMemoryUsuarioRepository();
        publicacaoService = new PublicacaoService(publicacaoRepository);
        gamificacaoService = new GamificacaoService(usuarioRepository);
        mapaComponent = new MapaPublicacaoComponent(
                publicacaoRepository, usuarioRepository, publicacaoService, gamificacaoService
        );
    }

    @Test
    @DisplayName("Deve criar publicações, carregar pinos no mapa e conceder Missão Diária ao autor")
    void deveCriarPublicacaoECarregarPinosNoMapa() {
        long t0 = 1_000_000_000L;
        usuarioRepository.criarUsuarioInicial("autor-1", 5, t0);

        String idPub1 = mapaComponent.criarPublicacaoComImagem(
                "Araucária",
                "Árvore nativa símbolo do Sul, semente comestível (pinhão)",
                "base64FotoAraucaria==",
                2048,
                1536,
                -29.3746,
                -50.8764,
                "autor-1",
                t0 + 1000L
        );

        // Autor tinha 5 pontos do login inicial + 50 pontos da Missão Diária ao publicar = 55 pontos
        assertEquals(55L, usuarioRepository.buscarPorId("autor-1").getPontos());

        // Segunda publicação no mesmo dia não deve duplicar os 50 pontos da Missão Diária
        String idPub2 = mapaComponent.criarPublicacaoComImagem(
                "Erva-mate",
                "Infusão tradicional (chimarrão)",
                "base64FotoErvaMate==",
                1080,
                1920,
                -28.2628,
                -52.4067,
                "autor-1",
                t0 + 5000L
        );
        assertEquals(55L, usuarioRepository.buscarPorId("autor-1").getPontos());

        List<PinoMapaDto> pinos = mapaComponent.carregarPinosDoMapa();
        assertEquals(2, pinos.size());
        assertEquals(idPub1, pinos.get(0).getDocumentId());
        assertEquals("Araucária", pinos.get(0).getTitulo());
        assertEquals(-29.3746, pinos.get(0).getLatitude());
        assertEquals(-50.8764, pinos.get(0).getLongitude());
        assertEquals(MapaPublicacaoComponent.SNIPPET_PADRAO_PINO, pinos.get(0).getSnippet());
        assertEquals(idPub2, pinos.get(1).getDocumentId());
    }

    @Test
    @DisplayName("Deve integrar abertura de detalhes da publicação com a Missão Social (+50 pts)")
    void deveIntegrarAberturaDeDetalhesComMissaoSocial() {
        long t0 = 5_000_000_000L;
        usuarioRepository.criarUsuarioInicial("autor-A", 5, t0);
        usuarioRepository.criarUsuarioInicial("leitor-B", 5, t0);

        String docId = mapaComponent.criarPublicacaoComImagem(
                "Marcela",
                "Uso medicinal digestivo e anti-inflamatório",
                "base64Marcela==",
                1200,
                1200,
                -30.0346,
                -51.2177,
                "autor-A",
                t0
        );

        // 1. O próprio autor abre o post -> NÃO ganha pontos da Missão Social
        DetalhePublicacaoDto detalheProprioAutor = mapaComponent.abrirDetalhesPublicacao(
                docId, "autor-A", t0 + 10_000L
        );
        assertEquals(0, detalheProprioAutor.getPontosMissaoSocialConcedidos());
        assertEquals(55L, usuarioRepository.buscarPorId("autor-A").getPontos());

        // 2. O leitor-B abre o post do autor-A -> GANHA +50 pontos da Missão Social (5 + 50 = 55)
        DetalhePublicacaoDto detalheLeitor = mapaComponent.abrirDetalhesPublicacao(
                docId, "leitor-B", t0 + 20_000L
        );
        assertEquals(50, detalheLeitor.getPontosMissaoSocialConcedidos());
        assertEquals("Marcela", detalheLeitor.getNomeFormatado());
        assertEquals("Uso medicinal digestivo e anti-inflamatório", detalheLeitor.getUsosFormatado());
        assertEquals("Útil (0)", detalheLeitor.getTextoBotaoReagir());
        assertEquals("pendente", detalheLeitor.getStatusAnalise());
        assertEquals(55L, usuarioRepository.buscarPorId("leitor-B").getPontos());

        // 3. O leitor-B abre novamente dentro das 24h -> NÃO ganha pontos novamente
        DetalhePublicacaoDto detalheRepetido = mapaComponent.abrirDetalhesPublicacao(
                docId, "leitor-B", t0 + 50_000L
        );
        assertEquals(0, detalheRepetido.getPontosMissaoSocialConcedidos());
        assertEquals(55L, usuarioRepository.buscarPorId("leitor-B").getPontos());
    }

    @Test
    @DisplayName("Deve incrementar reações 'Útil', denunciar publicação e listar histórico por usuário")
    void deveGerenciarReacoesDenunciasEHistorico() {
        long t0 = 3_000_000_000L;
        usuarioRepository.criarUsuarioInicial("autor-1", 5, t0);

        String docId = mapaComponent.criarPublicacaoComImagem(
                "Pitangueira",
                "Fruto rico em vitamina C e folhas aromáticas",
                "base64Pitanga==",
                1024,
                768,
                -31.7654,
                -52.3376,
                "autor-1",
                t0
        );

        assertEquals("Útil (1)", mapaComponent.reagirComoUtil(docId));
        assertEquals("Útil (2)", mapaComponent.reagirComoUtil(docId));

        mapaComponent.denunciarPublicacao(docId);
        DetalhePublicacaoDto aposDenuncia = mapaComponent.abrirDetalhesPublicacao(docId, "autor-1", t0 + 1000L);
        assertEquals("em_revisao", aposDenuncia.getStatusAnalise());
        assertEquals("Útil (2)", aposDenuncia.getTextoBotaoReagir());
        assertEquals("base64Pitanga==", aposDenuncia.getFotoBase64());
        assertEquals(docId, aposDenuncia.getDocumentId());

        List<String> historico = mapaComponent.carregarHistoricoDoUsuario("autor-1");
        assertEquals(1, historico.size());
        assertEquals("Pitangueira - Fruto rico em vitamina C e folhas aromáticas", historico.get(0));
        assertEquals(1, publicacaoRepository.totalPublicacoes());
    }

    @Test
    @DisplayName("Deve validar erros ao tentar publicar sem foto/nome ou interagir com documento inexistente")
    void deveRejeitarOperacoesInvalidasNoComponente() {
        assertThrows(IllegalArgumentException.class, () ->
                mapaComponent.criarPublicacaoComImagem("", "Uso", "foto", 800, 600, -30, -51, "u1", 100L));
        assertThrows(IllegalArgumentException.class, () ->
                mapaComponent.criarPublicacaoComImagem("Planta", "Uso", "", 800, 600, -30, -51, "u1", 100L));
        assertThrows(IllegalArgumentException.class, () ->
                mapaComponent.abrirDetalhesPublicacao("id-inexistente", "u1", 100L));
        assertThrows(IllegalArgumentException.class, () ->
                publicacaoRepository.incrementarReacao("id-inexistente"));
        assertThrows(IllegalArgumentException.class, () ->
                publicacaoRepository.atualizarStatusAnalise("id-inexistente", "em_revisao"));
    }
}
