package com.example.preservars;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.AggregateQuerySnapshot;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class ProfileActivity extends AppCompatActivity {

    private ListView listUserHistory;
    private android.widget.TextView txtUserPosts;
    private FirebaseFirestore db;
    private List<String> historicoPlantas;
    private ArrayAdapter<String> adapter;

    private TextView txtUserName, txtUserEmail;
    private ImageView imgUserProfile;
    private FirebaseAuth auth;

    // AQUI INCLUÍ O txtUserRank
    private android.widget.TextView txtMissaoDiaria, txtMissaoEspecial, txtUserScore, txtUserRank;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // Inicializa os componentes da tela
        txtUserName = findViewById(R.id.txtUserName);
        txtUserEmail = findViewById(R.id.txtUserEmail);
        imgUserProfile = findViewById(R.id.imgUserProfile);
        txtMissaoDiaria = findViewById(R.id.txtMissaoDiaria);
        txtMissaoEspecial = findViewById(R.id.txtMissaoEspecial);
        txtUserScore = findViewById(R.id.txtUserScore);
        txtUserRank = findViewById(R.id.txtUserRank); // Faltava isso

        txtUserPosts = findViewById(R.id.txtUserPosts);
        listUserHistory = findViewById(R.id.listUserHistory);
        db = FirebaseFirestore.getInstance();

        historicoPlantas = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, historicoPlantas);
        listUserHistory.setAdapter(adapter);

        // Botão de Ranking Clicável
        LinearLayout layoutRankingClicavel = findViewById(R.id.layoutRankingClicavel);
        layoutRankingClicavel.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, RankingActivity.class);
            startActivity(intent);
        });

        // Configura o alarme para repetir a cada 24 horas
        PeriodicWorkRequest missaoRequest = new PeriodicWorkRequest.Builder(
                MissaoWorker.class,
                24, TimeUnit.HOURS)
                .build();

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "LembreteMissao24h", // Mudei o nome para não confundir com o antigo
                ExistingPeriodicWorkPolicy.KEEP,
                missaoRequest
        );

        auth = FirebaseAuth.getInstance();
        carregarDadosDoUsuario();
    }

    private void carregarDadosDoUsuario() {
        FirebaseUser user = auth.getCurrentUser();

        if (user != null) {

            carregarHistoricoPublicacoes(user.getUid());

            String nome = user.getDisplayName();
            String email = user.getEmail();
            Uri fotoUrl = user.getPhotoUrl();

            if (nome != null) txtUserName.setText(nome);
            if (email != null) txtUserEmail.setText(email);

            if (fotoUrl != null) {
                Glide.with(this)
                        .load(fotoUrl)
                        .transform(new CircleCrop())
                        .placeholder(R.mipmap.ic_launcher_round)
                        .into(imgUserProfile);
            }

            // Salva nome e foto para o Ranking Global
            Map<String, Object> dadosParaSalvar = new HashMap<>();
            if (nome != null) dadosParaSalvar.put("nome", nome);
            if (fotoUrl != null) dadosParaSalvar.put("fotoUrl", fotoUrl.toString());

            db.collection("usuarios")
                    .document(user.getUid())
                    .set(dadosParaSalvar, SetOptions.merge());

            // -------------------------------------------------------------
            // VERIFICAÇÃO DE MISSÕES E PONTUAÇÃO
            // -------------------------------------------------------------
            db.collection("usuarios")
                    .document(user.getUid())
                    .get()
                    .addOnSuccessListener(document -> {
                        long currentTime = System.currentTimeMillis();
                        long ultimaDiaria = document.exists() && document.contains("ultimaDiaria") ? document.getLong("ultimaDiaria") : 0;
                        long ultimaEspecial = document.exists() && document.contains("ultimaEspecial") ? document.getLong("ultimaEspecial") : 0;
                        long pontos = document.exists() && document.contains("pontos") ? document.getLong("pontos") : 0;

                        // Alimenta o campo específico de Pontos
                        txtUserScore.setText(String.valueOf(pontos));

                        // CHAMA A FUNÇÃO DE RANKING!
                        calcularRankingGlobal(pontos);

                        // ===== Missão Diária (24h = 86400000 ms) =====
                        if (currentTime - ultimaDiaria > 86400000) {
                            txtMissaoDiaria.setText("Missão Diária: DISPONÍVEL (+50 Pts)");
                            txtMissaoDiaria.setTextColor(android.graphics.Color.parseColor("#34A853")); // Verde (Liberado)
                        } else {
                            long horasRestantes = 24 - ((currentTime - ultimaDiaria) / 3600000);
                            if(horasRestantes <= 0) horasRestantes = 1; // Evita mostrar 0 horas

                            txtMissaoDiaria.setText("Missão Diária: Concluída! Retorna em " + horasRestantes + "h");
                            txtMissaoDiaria.setTextColor(android.graphics.Color.GRAY); // Cinza (Indisponível)
                        }

                        // ===== Missão de Interação (Antiga Especial) - (24h = 86400000 ms) =====
                        // Vamos continuar usando a variável 'ultimaEspecial' do banco para não quebrar o que já existe
                        if (currentTime - ultimaEspecial > 86400000) {
                            txtMissaoEspecial.setText("Missão Social: Ver outro post (+50 Pts)");
                            txtMissaoEspecial.setTextColor(android.graphics.Color.parseColor("#F29900")); // Laranja (Liberado)
                        } else {
                            long horasRestantes = 24 - ((currentTime - ultimaEspecial) / 3600000);
                            if(horasRestantes <= 0) horasRestantes = 1;

                            txtMissaoEspecial.setText("Missão Social: Concluída! Retorna em " + horasRestantes + "h");
                            txtMissaoEspecial.setTextColor(android.graphics.Color.GRAY); // Cinza (Indisponível)
                        }
                    });
        }
    }

    // A FUNÇÃO QUE FALTAVA PARA EXIBIR A POSIÇÃO NO PAINEL (Ex: #3)
    private void calcularRankingGlobal(long meusPontos) {
        db.collection("usuarios")
                .whereGreaterThan("pontos", meusPontos)
                .count()
                .get(AggregateSource.SERVER)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        AggregateQuerySnapshot snapshot = task.getResult();
                        long pessoasNaFrente = snapshot.getCount();
                        long meuRanking = pessoasNaFrente + 1;
                        txtUserRank.setText("#" + meuRanking);
                    } else {
                        txtUserRank.setText("# -");
                    }
                });
    }

    private void carregarHistoricoPublicacoes(String uid) {
        db.collection("publicacoes")
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    historicoPlantas.clear();
                    int totalPosts = 0;

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String nome = document.getString("nomePlanta");
                        String usos = document.getString("usos");
                        historicoPlantas.add(nome + " - " + usos);
                        totalPosts++;
                    }

                    txtUserPosts.setText(String.valueOf(totalPosts));
                    adapter.notifyDataSetChanged();
                });
    }
}