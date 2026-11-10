package com.example.preservars.system;

import com.example.preservars.component.MapaPublicacaoComponent;
import com.example.preservars.component.MapaPublicacaoComponent.DetalhePublicacaoDto;
import com.example.preservars.component.MapaPublicacaoComponent.PinoMapaDto;
import com.example.preservars.component.PreferenciasETarefasComponent;
import com.example.preservars.component.PreferenciasETarefasComponent.NotificacaoMissaoDto;
import com.example.preservars.component.RankingComponent;
import com.example.preservars.component.RankingComponent.ItemRankingDto;
import com.example.preservars.component.RankingComponent.PainelPerfilDto;
import com.example.preservars.domain.GamificacaoService;
import com.example.preservars.domain.PublicacaoService;
import com.example.preservars.repository.InMemoryPublicacaoRepository;
import com.example.preservars.repository.InMemoryUsuarioRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Controlador de Sistema (End-to-End) que orquestra as jornadas completas do usuário final
 * através das telas do PreservaRS (Login -> Home/Mapa -> Nova Publicação -> Detalhes ->
 * Perfil -> Ranking Global -> Notificações), permitindo validar o comportamento do software
 * como um todo.
 */
public class PreservaRSSystemController {

    public enum TelaSistema {
        TELA_LOGIN,
        TELA_HOME,
        TELA_NOVA_PUBLICACAO,
        TELA_DETALHE_PUBLICACAO,
        TELA_PERFIL,
        TELA_RANKING
    }

    private final InMemoryUsuarioRepository usuarioRepository;
    private final InMemoryPublicacaoRepository publicacaoRepository;
    private final GamificacaoService gamificacaoService;
    private final PublicacaoService publicacaoService;
    private final RankingComponent rankingComponent;
    private final MapaPublicacaoComponent mapaComponent;
    private final PreferenciasETarefasComponent preferenciasComponent;

    private TelaSistema telaAtual = TelaSistema.TELA_LOGIN;
    private String usuarioAutenticadoId;
    private String ultimoToastExibido;
    private double latitudeSelecionada;
    private double longitudeSelecionada;
    private DetalhePublicacaoDto detalheAbertoAtual;
    private boolean dialogoDenunciaVisivel = false;
    private final List<String> trilhaAuditoriaNavegacao = new ArrayList<>();

    public PreservaRSSystemController() {
        this.usuarioRepository = new InMemoryUsuarioRepository();
        this.publicacaoRepository = new InMemoryPublicacaoRepository();
        this.gamificacaoService = new GamificacaoService(usuarioRepository);
        this.publicacaoService = new PublicacaoService(publicacaoRepository);
        this.rankingComponent = new RankingComponent(usuarioRepository, gamificacaoService);
        this.mapaComponent = new MapaPublicacaoComponent(
                publicacaoRepository, usuarioRepository, publicacaoService, gamificacaoService
        );
        this.preferenciasComponent = new PreferenciasETarefasComponent();
        registrarNavegacao(TelaSistema.TELA_LOGIN);
    }

    private void registrarNavegacao(TelaSistema novaTela) {
        this.telaAtual = novaTela;
        this.trilhaAuditoriaNavegacao.add(novaTela.name());
    }

    /**
     * Passo de Sistema 1: Usuário realiza login com sua conta Google na LoginActivity
     * e é redirecionado automaticamente para a HomeActivity.
     */
    public void autenticarComGoogle(
            String userId,
            String nome,
            String email,
            String fotoUrl,
            long timestampMs
    ) {
        if (userId == null || userId.trim().isEmpty()) {
            this.ultimoToastExibido = "Falha no login com Google";
            return;
        }
        boolean jaExistia = usuarioRepository.existeUsuario(userId);
        this.usuarioAutenticadoId = userId;
        int pontosBonus = rankingComponent.registrarAcessoDiario(
                userId, nome, email, fotoUrl, timestampMs
        );
        if (!jaExistia && pontosBonus > 0) {
            this.ultimoToastExibido = "Bem-vindo ao preservaRS! +5 Pontos iniciais 🌿";
        } else if (pontosBonus > 0) {
            this.ultimoToastExibido = "Bônus diário! +5 Pontos por entrar hoje 🌿";
        }
        registrarNavegacao(TelaSistema.TELA_HOME);
    }

    public boolean isCardBoasVindasVisivelNaHome() {
        return telaAtual == TelaSistema.TELA_HOME && preferenciasComponent.deveExibirCardBoasVindas();
    }

    public void clicarBotaoFecharBoasVindas() {
        preferenciasComponent.confirmarFechamentoBoasVindas();
    }

    /**
     * Passo de Sistema 2: Usuário faz toque longo no mapa ou clica em "Nova Planta" (GPS)
     * na HomeActivity para abrir a NovaPublicacaoActivity nas coordenadas escolhidas.
     */
    public void iniciarNovaPublicacaoNoMapa(double latitude, double longitude, boolean permissaoGpsConcedida) {
        if (!permissaoGpsConcedida) {
            this.ultimoToastExibido = "Precisamos da sua localização para criar a postagem aqui.";
            return;
        }
        this.latitudeSelecionada = latitude;
        this.longitudeSelecionada = longitude;
        registrarNavegacao(TelaSistema.TELA_NOVA_PUBLICACAO);
    }

    /**
     * Passo de Sistema 3: Na NovaPublicacaoActivity, o usuário preenche os dados da planta,
     * anexa a foto e clica em "Salvar Publicação", retornando à HomeActivity.
     */
    public String submeterNovaPublicacao(
            String nomePlanta,
            String usos,
            String fotoBase64,
            int larguraFoto,
            int alturaFoto,
            long timestampMs
    ) {
        if (telaAtual != TelaSistema.TELA_NOVA_PUBLICACAO) {
            throw new IllegalStateException("O usuário precisa estar na tela de Nova Publicação");
        }
        boolean temFoto = fotoBase64 != null && !fotoBase64.trim().isEmpty();
        if (!PublicacaoService.isFormularioValido(temFoto, nomePlanta)) {
            this.ultimoToastExibido = "Selecione uma foto e preencha o nome";
            return null;
        }

        String docId = mapaComponent.criarPublicacaoComImagem(
                nomePlanta,
                usos,
                fotoBase64,
                larguraFoto,
                alturaFoto,
                latitudeSelecionada,
                longitudeSelecionada,
                usuarioAutenticadoId,
                timestampMs
        );
        this.ultimoToastExibido = "sua publicação está em análise";
        registrarNavegacao(TelaSistema.TELA_HOME);
        return docId;
    }

    /**
     * Passo de Sistema 4: Na HomeActivity, o usuário visualiza os pinos do mapa e toca
     * no balão de informações de um pino para abrir a DetalhePublicacaoActivity.
     */
    public List<PinoMapaDto> visualizarPinosNaHome() {
        return mapaComponent.carregarPinosDoMapa();
    }

    public DetalhePublicacaoDto selecionarPinoNoMapa(String documentId, long timestampMs) {
        this.detalheAbertoAtual = mapaComponent.abrirDetalhesPublicacao(
                documentId, usuarioAutenticadoId, timestampMs
        );
        if (this.detalheAbertoAtual.getPontosMissaoSocialConcedidos() > 0) {
            this.ultimoToastExibido = "Missão Social concluída! +50 Pontos";
        }
        registrarNavegacao(TelaSistema.TELA_DETALHE_PUBLICACAO);
        return this.detalheAbertoAtual;
    }

    /**
     * Passo de Sistema 5: Na DetalhePublicacaoActivity, o usuário clica no botão "Útil (X)"
     * ou realiza uma denúncia da publicação.
     */
    public String clicarBotaoReagirUtil(long timestampMs) {
        if (telaAtual != TelaSistema.TELA_DETALHE_PUBLICACAO || detalheAbertoAtual == null) {
            throw new IllegalStateException("Nenhuma publicação aberta na tela de detalhes");
        }
        String novoTexto = mapaComponent.reagirComoUtil(detalheAbertoAtual.getDocumentId());
        this.ultimoToastExibido = "Você achou isso útil!";
        this.detalheAbertoAtual = mapaComponent.abrirDetalhesPublicacao(
                detalheAbertoAtual.getDocumentId(), usuarioAutenticadoId, timestampMs
        );
        return novoTexto;
    }

    public void clicarBotaoDenunciar() {
        if (telaAtual != TelaSistema.TELA_DETALHE_PUBLICACAO || detalheAbertoAtual == null) {
            throw new IllegalStateException("Nenhuma publicação aberta na tela de detalhes");
        }
        this.dialogoDenunciaVisivel = true;
    }

    public void confirmarDialogoDenuncia() {
        if (!dialogoDenunciaVisivel || detalheAbertoAtual == null) {
            throw new IllegalStateException("Diálogo de denúncia não está aberto");
        }
        mapaComponent.denunciarPublicacao(detalheAbertoAtual.getDocumentId());
        this.dialogoDenunciaVisivel = false;
        this.ultimoToastExibido = "Denúncia enviada! Nossa IA está revisando a postagem.";
        registrarNavegacao(TelaSistema.TELA_HOME);
    }

    /**
     * Passo de Sistema 6: O usuário clica no botão de Perfil (fabPerfil) na HomeActivity
     * para abrir a ProfileActivity, agendando o lembrete de 24h e visualizando missões e histórico.
     */
    public PainelPerfilDto abrirTelaPerfil(long timestampMs) {
        preferenciasComponent.agendarLembreteMissao24h();
        registrarNavegacao(TelaSistema.TELA_PERFIL);
        return rankingComponent.carregarPainelPerfil(usuarioAutenticadoId, timestampMs);
    }

    public List<String> obterHistoricoNaTelaPerfil() {
        return mapaComponent.carregarHistoricoDoUsuario(usuarioAutenticadoId);
    }

    /**
     * Passo de Sistema 7: Na ProfileActivity, o usuário clica no card de Ranking para
     * abrir a RankingActivity e consultar os Top 50 usuários.
     */
    public List<ItemRankingDto> abrirTelaRankingGlobal() {
        registrarNavegacao(TelaSistema.TELA_RANKING);
        return rankingComponent.carregarListaRankingTop50();
    }

    public NotificacaoMissaoDto dispararNotificacaoDeMissaoEmBackground() {
        return preferenciasComponent.executarMissaoWorker();
    }

    public TelaSistema getTelaAtual() {
        return telaAtual;
    }

    public String getUsuarioAutenticadoId() {
        return usuarioAutenticadoId;
    }

    public String getUltimoToastExibido() {
        return ultimoToastExibido;
    }

    public boolean isDialogoDenunciaVisivel() {
        return dialogoDenunciaVisivel;
    }

    public List<String> getTrilhaAuditoriaNavegacao() {
        return new ArrayList<>(trilhaAuditoriaNavegacao);
    }

    public InMemoryUsuarioRepository getUsuarioRepository() {
        return usuarioRepository;
    }

    public InMemoryPublicacaoRepository getPublicacaoRepository() {
        return publicacaoRepository;
    }
}
