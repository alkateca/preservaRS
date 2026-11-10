package com.example.preservars;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

public class DetalhePublicacaoActivity extends AppCompatActivity {

    private ImageView imgDetalhePlanta;
    private TextView txtDetalheNome, txtDetalheUsos;
    private Button btnReagir, btnDenunciar;
    private FirebaseFirestore db;
    private String documentId; // Armazena o ID para poder atualizar o banco depois

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalhe_publicacao);

        imgDetalhePlanta = findViewById(R.id.imgDetalhePlanta);
        txtDetalheNome = findViewById(R.id.txtDetalheNome);
        txtDetalheUsos = findViewById(R.id.txtDetalheUsos);
        btnReagir = findViewById(R.id.btnReagir);
        btnDenunciar = findViewById(R.id.btnDenunciar);

        db = FirebaseFirestore.getInstance();
        documentId = getIntent().getStringExtra("DOCUMENT_ID");

        if (documentId != null) {
            carregarDetalhesDaPlanta(documentId);

            // Configura os botões de interação
            btnReagir.setOnClickListener(v -> adicionarReacao());
            btnDenunciar.setOnClickListener(v -> exibirDialogoDenuncia());

        } else {
            Toast.makeText(this, "Erro: Publicação não encontrada", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void carregarDetalhesDaPlanta(String id) {
        db.collection("publicacoes").document(id)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String nome = documentSnapshot.getString("nomePlanta");
                        String usos = documentSnapshot.getString("usos");
                        String fotoBase64 = documentSnapshot.getString("fotoBase64");

                        // === NOVO: Pega o dono da postagem ===
                        String donoDoPostId = documentSnapshot.getString("userId");

                        // Resgata o número de reações (se for null, assume 0)
                        Long reacoes = documentSnapshot.getLong("reacoes");

                        txtDetalheNome.setText(com.example.preservars.domain.PublicacaoService.formatarNomePlanta(nome));
                        txtDetalheUsos.setText(com.example.preservars.domain.PublicacaoService.formatarUsosPlanta(usos));
                        btnReagir.setText(com.example.preservars.domain.PublicacaoService.formatarTextoReacoes(reacoes));

                        if (fotoBase64 != null && !fotoBase64.isEmpty()) {
                            try {
                                byte[] decodedString = Base64.decode(fotoBase64, Base64.DEFAULT);
                                Bitmap decodedByte = BitmapFactory.decodeByteArray(decodedString, 0, decodedString.length);
                                imgDetalhePlanta.setImageBitmap(decodedByte);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }

                        // === NOVO: Chama a verificação da missão logo após carregar a tela ===
                        verificarMissaoSocial(donoDoPostId);
                    }
                });
    }

    // =======================================================================
    // === NOVO: LÓGICA DA MISSÃO SOCIAL =====================================
    // =======================================================================
    private void verificarMissaoSocial(String donoDoPostId) {
        // Prevenção de erros caso o post não tenha dono salvo
        if (donoDoPostId == null) return;

        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        String meuId = auth.getCurrentUser().getUid();

        // Regra 1: Só dá pontos se o post NÃO FOR do próprio usuário!
        if (!donoDoPostId.equals(meuId)) {

            // Regra 2: Vai no meu perfil ver se a missão já está disponível
            db.collection("usuarios").document(meuId).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    long ultimaEspecial = doc.contains("ultimaEspecial") ? doc.getLong("ultimaEspecial") : 0;
                    long currentTime = System.currentTimeMillis();

                    // Regra 3: Verifica se passou 24h (86400000 ms)
                    if (currentTime - ultimaEspecial > 86400000) {

                        // Dá os 50 pontos e reseta o cronômetro para só ganhar de novo amanhã!
                        db.collection("usuarios").document(meuId).update(
                                "pontos", FieldValue.increment(50),
                                "ultimaEspecial", currentTime
                        ).addOnSuccessListener(aVoid -> {
                            // Mostra um aviso celebrando
                            Toast.makeText(DetalhePublicacaoActivity.this,
                                    "Missão Social concluída! +50 Pontos",
                                    Toast.LENGTH_LONG).show();
                        });
                    }
                }
            });
        }
    }
    // =======================================================================

    private void adicionarReacao() {
        // Incrementa o contador de reações de forma segura no servidor
        db.collection("publicacoes").document(documentId)
                .update("reacoes", FieldValue.increment(1))
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Você achou isso útil!", Toast.LENGTH_SHORT).show();
                    carregarDetalhesDaPlanta(documentId); // Recarrega a tela para atualizar o número no botão
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Erro ao registrar reação.", Toast.LENGTH_SHORT).show()
                );
    }

    private void exibirDialogoDenuncia() {
        new AlertDialog.Builder(this)
                .setTitle("Denunciar Publicação")
                .setMessage("Esta publicação contém informações falsas ou imagens fora do escopo (não é uma planta)?")
                .setPositiveButton("Sim, enviar denúncia", (dialog, which) -> salvarDenunciaNoBanco())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void salvarDenunciaNoBanco() {
        db.collection("publicacoes").document(documentId)
                .update("status_analise", "em_revisao")
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Denúncia enviada! Nossa IA está revisando a postagem.", Toast.LENGTH_LONG).show();
                    finish(); // Fecha a tela de detalhes e volta pro mapa
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Erro ao enviar denúncia.", Toast.LENGTH_SHORT).show()
                );
    }
}