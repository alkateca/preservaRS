package com.example.preservars;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class MissaoWorker extends Worker {

    private static final String CHANNEL_ID = "canal_missoes_preservars";

    public MissaoWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        mostrarNotificacao();
        return Result.success();
    }

    private void mostrarNotificacao() {
        Context context = getApplicationContext();
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        // A partir do Android 8 (Oreo), é obrigatório criar um Canal de Notificação
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Lembretes de Missões",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription("Canal para avisar sobre novas missões e pontos");
            manager.createNotificationChannel(channel);
        }

        // Intent para abrir o app quando o usuário clicar na notificação
        Intent intent = new Intent(context, ProfileActivity.class); // Pode mudar para sua MainActivity se preferir
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        // PendingIntent.FLAG_IMMUTABLE é obrigatório nas versões mais novas do Android
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // Constrói a notificação visualmente
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_round) // Troque pelo ícone do seu app se tiver um transparente (ex: R.drawable.ic_notification)
                .setContentTitle("Sua Missão Especial o aguarda! 🌿")
                .setContentText("Faça uma nova publicação agora e ganhe pontos em dobro para subir no Ranking.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true); // Some quando o usuário clica

        // Dispara a notificação
        manager.notify(1, builder.build());
    }
}