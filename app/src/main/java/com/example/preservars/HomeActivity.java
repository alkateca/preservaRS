package com.example.preservars;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class HomeActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        verificarLoginDiario();

        // Inicializa o cliente de localização do Google
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Inicializa o fragmento do mapa
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Configura o Botão de Perfil
        FloatingActionButton fabPerfil = findViewById(R.id.fabPerfil);
        fabPerfil.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, ProfileActivity.class);
            startActivity(intent);
        });

        // ========================================================
        // NOVO: Configura o Botão Central de Nova Postagem
        // ========================================================
        ExtendedFloatingActionButton fabNovaPostagem = findViewById(R.id.fabNovaPostagem);
        fabNovaPostagem.setOnClickListener(v -> {

            // Verifica se o utilizador já deu permissão de localização
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Precisamos da sua localização para criar a postagem aqui.", Toast.LENGTH_SHORT).show();
                // Solicita a permissão novamente, se necessário
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                        LOCATION_PERMISSION_REQUEST_CODE);
                return;
            }

            // Pega a localização atual do GPS
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (location != null) {
                    // Cria a intenção de abrir a tela de nova publicação
                    Intent intent = new Intent(HomeActivity.this, NovaPublicacaoActivity.class);

                    // Passa a latitude e longitude ATUAL do utilizador
                    intent.putExtra("latitude", location.getLatitude());
                    intent.putExtra("longitude", location.getLongitude());

                    startActivity(intent);
                } else {
                    Toast.makeText(this, "Não foi possível obter sua localização. Tente segurar no mapa.", Toast.LENGTH_LONG).show();
                }
            });
        });
        // ========================================================

        CardView cardBoasVindas = findViewById(R.id.cardBoasVindas);
        Button btnFecharBoasVindas = findViewById(R.id.btnFecharBoasVindas);

        // Verifica se é a primeira vez usando o SharedPreferences
        SharedPreferences prefs = getSharedPreferences("PreservaRS_Prefs", MODE_PRIVATE);
        boolean primeiraVez = prefs.getBoolean("primeira_vez_home", true);

        if (primeiraVez) {
            // Mostra o retângulo
            cardBoasVindas.setVisibility(android.view.View.VISIBLE);
        }

        // Configura o botão para fechar e nunca mais mostrar
        btnFecharBoasVindas.setOnClickListener(v -> {
            cardBoasVindas.setVisibility(android.view.View.GONE);

            // Salva que o usuário já viu a mensagem
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("primeira_vez_home", false);
            editor.apply();
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        // ... suas configurações de padding ...

        mMap.setOnMapLongClickListener(latLng -> {
            // Cria a intenção de abrir a tela de nova publicação
            Intent intent = new Intent(HomeActivity.this, NovaPublicacaoActivity.class);

            // Envia as coordenadas exatas do clique para a próxima tela
            intent.putExtra("latitude", latLng.latitude);
            intent.putExtra("longitude", latLng.longitude);

            // Inicia a transição
            startActivity(intent);
        });

        enableUserLocation();

        carregarPublicacoesNoMapa();

        // Adicione isso no final do seu onMapReady, antes do enableUserLocation();
        mMap.setOnInfoWindowClickListener(marker -> {
            String documentId = (String) marker.getTag();
            if (documentId != null) {
                android.content.Intent intent = new android.content.Intent(HomeActivity.this, DetalhePublicacaoActivity.class);
                intent.putExtra("DOCUMENT_ID", documentId);
                startActivity(intent);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mMap != null) {
            carregarPublicacoesNoMapa();
        }
    }
    private void enableUserLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            // Solicita a permissão se ainda não tiver
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        // Habilita o "ponto azul" do próprio usuário no mapa
        mMap.setMyLocationEnabled(true);

        // Permite mover o mapa livremente (cumprindo o requisito de ver regiões distantes)
        mMap.getUiSettings().setScrollGesturesEnabled(true);

        // Busca a localização atual usando o GPS interno para centralizar a câmera inicial
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                // Move a câmera para a posição do usuário com zoom de nível 15
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f));
            }
        });
    }

    // Trata a resposta da permissão do usuário
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                enableUserLocation();
            } else {
                Toast.makeText(this, "Permissão de GPS negada. O mapa não poderá mostrar sua localização atual.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void carregarPublicacoesNoMapa() {
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("publicacoes")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    // Limpa o mapa antes de desenhar para não duplicar pinos
                    mMap.clear();

                    for (com.google.firebase.firestore.QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        if (document.contains("latitude") && document.contains("longitude")) {
                            double lat = document.getDouble("latitude");
                            double lng = document.getDouble("longitude");
                            String nomePlanta = document.getString("nomePlanta");

                            // Cria a coordenada e adiciona o pino no mapa
                            com.google.android.gms.maps.model.LatLng local =
                                    new com.google.android.gms.maps.model.LatLng(lat, lng);

                            // Cria a coordenada e adiciona o pino no mapa
                            com.google.android.gms.maps.model.Marker marker = mMap.addMarker(
                                    new com.google.android.gms.maps.model.MarkerOptions()
                                            .position(local)
                                            .title(nomePlanta)
                                            .snippet("Toque aqui para ver os detalhes") // Subtítulo que aparece no balãozinho
                            );

                            // Esconde o ID único do documento do Firebase dentro do pino
                            if (marker != null) {
                                marker.setTag(document.getId());
                            }
                        }
                    }
                })
                .addOnFailureListener(e ->
                        android.widget.Toast.makeText(this, "Erro ao carregar mapa: " + e.getMessage(), android.widget.Toast.LENGTH_SHORT).show()
                );
    }

    // =======================================================================
    // === NOVO: LÓGICA DO BÔNUS DE LOGIN DIÁRIO =============================
    // =======================================================================
    private void verificarLoginDiario() {
        com.google.firebase.auth.FirebaseAuth auth = com.google.firebase.auth.FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return; // Se não estiver logado, não faz nada

        String userId = auth.getCurrentUser().getUid();
        com.google.firebase.firestore.FirebaseFirestore db = com.google.firebase.firestore.FirebaseFirestore.getInstance();

        db.collection("usuarios").document(userId).get().addOnSuccessListener(documentSnapshot -> {
            long currentTime = System.currentTimeMillis();

            if (documentSnapshot.exists()) {
                long ultimoLogin = documentSnapshot.contains("ultimoLogin") ? documentSnapshot.getLong("ultimoLogin") : 0;

                // Verifica se já se passaram 24h (86400000 ms) desde o último bônus de login
                if (com.example.preservars.domain.GamificacaoService.isCooldownConcluido(currentTime, ultimoLogin)) {

                    // Dá 5 pontos pelo login diário e atualiza a data
                    db.collection("usuarios").document(userId).update(
                            "pontos", com.google.firebase.firestore.FieldValue.increment(com.example.preservars.domain.GamificacaoService.PONTOS_BONUS_DIARIO),
                            "ultimoLogin", currentTime
                    ).addOnSuccessListener(aVoid -> {
                        android.widget.Toast.makeText(HomeActivity.this,
                                "Bônus diário! +5 Pontos por entrar hoje 🌿",
                                android.widget.Toast.LENGTH_LONG).show();
                    });
                }
            } else {
                // Se for a primeiríssima vez que o usuário entra no app, cria o registro dele já com 5 pontos
                java.util.Map<String, Object> dadosIniciais = new java.util.HashMap<>();
                dadosIniciais.put("pontos", com.example.preservars.domain.GamificacaoService.PONTOS_BONUS_DIARIO);
                dadosIniciais.put("ultimoLogin", currentTime);

                db.collection("usuarios").document(userId)
                        .set(dadosIniciais, com.google.firebase.firestore.SetOptions.merge())
                        .addOnSuccessListener(aVoid -> {
                            android.widget.Toast.makeText(HomeActivity.this,
                                    "Bem-vindo ao preservaRS! +5 Pontos iniciais 🌿",
                                    android.widget.Toast.LENGTH_LONG).show();
                        });
            }
        });
    }
}