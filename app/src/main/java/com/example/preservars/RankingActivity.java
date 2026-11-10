package com.example.preservars; // Mude para o pacote do seu app

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class RankingActivity extends AppCompatActivity {

    private RecyclerView recyclerRanking;
    private RankingAdapter adapter;
    private List<UsuarioRank> listaUsuarios;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ranking);

        recyclerRanking = findViewById(R.id.recyclerRanking);
        recyclerRanking.setLayoutManager(new LinearLayoutManager(this));

        listaUsuarios = new ArrayList<>();
        adapter = new RankingAdapter(listaUsuarios);
        recyclerRanking.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        carregarRanking();
    }

    private void carregarRanking() {
        // Busca os usuários ordenados por pontos do maior para o menor (DESCENDING)
        // Limita a 50 para não gastar muita leitura de banco de dados à toa
        db.collection("usuarios")
                .orderBy("pontos", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    listaUsuarios.clear();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        UsuarioRank user = new UsuarioRank();
                        // ASSUMINDO que você salva "nome" e "fotoUrl" no Firestore!
                        user.nome = document.contains("nome") ? document.getString("nome") : "Usuário Anônimo";
                        user.fotoUrl = document.contains("fotoUrl") ? document.getString("fotoUrl") : "";
                        user.pontos = document.contains("pontos") ? document.getLong("pontos") : 0;

                        listaUsuarios.add(user);
                    }
                    adapter.notifyDataSetChanged();
                });
    }

    // --- CLASSE DO MODELO DE DADOS ---
    public class UsuarioRank {
        String nome;
        String fotoUrl;
        long pontos;
    }

    // --- CLASSE DO ADAPTADOR DA LISTA ---
    public class RankingAdapter extends RecyclerView.Adapter<RankingAdapter.RankingViewHolder> {

        private List<UsuarioRank> usuarios;

        public RankingAdapter(List<UsuarioRank> usuarios) {
            this.usuarios = usuarios;
        }

        @NonNull
        @Override
        public RankingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ranking, parent, false);
            return new RankingViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RankingViewHolder holder, int position) {
            UsuarioRank usuario = usuarios.get(position);

            holder.txtPosicao.setText((position + 1) + "º");
            holder.txtNomeRanking.setText(usuario.nome);
            holder.txtPontosRanking.setText(usuario.pontos + " pts");

            // Carrega a foto com o Glide (se a URL não for vazia)
            if (usuario.fotoUrl != null && !usuario.fotoUrl.isEmpty()) {
                Glide.with(holder.itemView.getContext())
                        .load(usuario.fotoUrl)
                        .transform(new CircleCrop())
                        .placeholder(R.mipmap.ic_launcher_round)
                        .into(holder.imgFotoRanking);
            } else {
                holder.imgFotoRanking.setImageResource(R.mipmap.ic_launcher_round);
            }
        }

        @Override
        public int getItemCount() {
            return usuarios.size();
        }

        class RankingViewHolder extends RecyclerView.ViewHolder {
            TextView txtPosicao, txtNomeRanking, txtPontosRanking;
            ImageView imgFotoRanking;

            public RankingViewHolder(@NonNull View itemView) {
                super(itemView);
                txtPosicao = itemView.findViewById(R.id.txtPosicao);
                txtNomeRanking = itemView.findViewById(R.id.txtNomeRanking);
                txtPontosRanking = itemView.findViewById(R.id.txtPontosRanking);
                imgFotoRanking = itemView.findViewById(R.id.imgFotoRanking);
            }
        }
    }
}