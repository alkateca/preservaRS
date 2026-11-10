package com.example.preservars.component;

import com.example.preservars.component.PreferenciasETarefasComponent.NotificacaoMissaoDto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Testes de Componente - PreferenciasETarefasComponent (SharedPreferences e MissaoWorker)")
class PreferenciasETarefasComponentTest {

    private PreferenciasETarefasComponent component;

    @BeforeEach
    void setUp() {
        component = new PreferenciasETarefasComponent();
    }

    @Test
    @DisplayName("Deve exibir Card de Boas-Vindas na primeira abertura e ocultar após confirmação do usuário")
    void devePersistirEstadoDoCardBoasVindas() {
        assertTrue(component.deveExibirCardBoasVindas());

        component.confirmarFechamentoBoasVindas();

        assertFalse(component.deveExibirCardBoasVindas());
    }

    @Test
    @DisplayName("Deve agendar trabalho periódico de 24h respeitando a política KEEP sem duplicar")
    void deveAgendarTrabalhoPeriodicoComPoliticaKeep() {
        assertFalse(component.isTrabalhoPeriodicoAgendado());

        boolean primeiroAgendamento = component.agendarLembreteMissao24h();
        assertTrue(primeiroAgendamento);
        assertTrue(component.isTrabalhoPeriodicoAgendado());

        boolean segundoAgendamento = component.agendarLembreteMissao24h();
        assertFalse(segundoAgendamento);
        assertEquals(2, component.getTotalExecucoesAgendamento());
    }

    @Test
    @DisplayName("Deve construir corretamente a notificação do MissaoWorker com o canal configurado")
    void deveExecutarMissaoWorkerEGerarNotificacao() {
        NotificacaoMissaoDto notificacao = component.executarMissaoWorker();

        assertEquals(1, notificacao.getNotificationId());
        assertEquals("canal_missoes_preservars", notificacao.getChannelId());
        assertEquals("Lembretes de Missões", notificacao.getChannelName());
        assertEquals("Sua Missão Especial o aguarda! 🌿", notificacao.getTitulo());
        assertEquals(
                "Faça uma nova publicação agora e ganhe pontos em dobro para subir no Ranking.",
                notificacao.getMensagem()
        );
        assertTrue(notificacao.isAutoCancel());
    }
}
