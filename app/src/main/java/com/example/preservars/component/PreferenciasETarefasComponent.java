package com.example.preservars.component;

import java.util.HashMap;
import java.util.Map;

/**
 * Componente responsável por gerenciar as preferências locais do aplicativo
 * (como o Card de Boas-Vindas na HomeActivity) e a especificação do agendamento
 * periódico de notificações de missões (MissaoWorker / WorkManager).
 */
public class PreferenciasETarefasComponent {

    public static final String PREFS_NAME = "PreservaRS_Prefs";
    public static final String KEY_PRIMEIRA_VEZ_HOME = "primeira_vez_home";

    public static final String WORK_UNIQUE_NAME = "LembreteMissao24h";
    public static final long WORK_INTERVAL_HOURS = 24L;
    public static final String WORK_POLICY = "KEEP";

    public static final String NOTIFICATION_CHANNEL_ID = "canal_missoes_preservars";
    public static final String NOTIFICATION_CHANNEL_NAME = "Lembretes de Missões";
    public static final String NOTIFICATION_TITLE = "Sua Missão Especial o aguarda! 🌿";
    public static final String NOTIFICATION_TEXT =
            "Faça uma nova publicação agora e ganhe pontos em dobro para subir no Ranking.";

    public static class NotificacaoMissaoDto {
        private final int notificationId;
        private final String channelId;
        private final String channelName;
        private final String titulo;
        private final String mensagem;
        private final boolean autoCancel;

        public NotificacaoMissaoDto(
                int notificationId,
                String channelId,
                String channelName,
                String titulo,
                String mensagem,
                boolean autoCancel
        ) {
            this.notificationId = notificationId;
            this.channelId = channelId;
            this.channelName = channelName;
            this.titulo = titulo;
            this.mensagem = mensagem;
            this.autoCancel = autoCancel;
        }

        public int getNotificationId() {
            return notificationId;
        }

        public String getChannelId() {
            return channelId;
        }

        public String getChannelName() {
            return channelName;
        }

        public String getTitulo() {
            return titulo;
        }

        public String getMensagem() {
            return mensagem;
        }

        public boolean isAutoCancel() {
            return autoCancel;
        }
    }

    private final Map<String, Boolean> preferencias = new HashMap<>();
    private boolean trabalhoPeriodicoAgendado = false;
    private int totalExecucoesAgendamento = 0;

    /**
     * Verifica se o Card de Boas-Vindas deve ser exibido na HomeActivity.
     * Por padrão, retorna true na primeira abertura do aplicativo.
     */
    public boolean deveExibirCardBoasVindas() {
        return preferencias.getOrDefault(KEY_PRIMEIRA_VEZ_HOME, true);
    }

    /**
     * Fecha o Card de Boas-Vindas e persiste que o usuário já visualizou a mensagem.
     */
    public void confirmarFechamentoBoasVindas() {
        preferencias.put(KEY_PRIMEIRA_VEZ_HOME, false);
    }

    /**
     * Simula o agendamento único periódico do WorkManager com política KEEP (ProfileActivity).
     * Se já estiver agendado, mantém o agendamento existente sem duplicar.
     */
    public boolean agendarLembreteMissao24h() {
        totalExecucoesAgendamento++;
        if (!trabalhoPeriodicoAgendado) {
            trabalhoPeriodicoAgendado = true;
            return true; // Novo agendamento criado
        }
        return false; // Mantido pela política KEEP
    }

    public boolean isTrabalhoPeriodicoAgendado() {
        return trabalhoPeriodicoAgendado;
    }

    public int getTotalExecucoesAgendamento() {
        return totalExecucoesAgendamento;
    }

    /**
     * Executa o trabalho do MissaoWorker e constrói a notificação de lembrete.
     */
    public NotificacaoMissaoDto executarMissaoWorker() {
        return new NotificacaoMissaoDto(
                1,
                NOTIFICATION_CHANNEL_ID,
                NOTIFICATION_CHANNEL_NAME,
                NOTIFICATION_TITLE,
                NOTIFICATION_TEXT,
                true
        );
    }
}
