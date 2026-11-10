package com.example.preservars;

import android.graphics.BitmapFactory;
import java.io.InputStream;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import android.graphics.Matrix;
import android.media.ExifInterface;
import java.io.ByteArrayOutputStream;

import androidx.core.content.FileProvider;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

public class NovaPublicacaoActivity extends AppCompatActivity {

    private ImageView imgPlanta;
    private EditText edtNomePlanta, edtUsos;

    private Uri imageUri;       // Usado se a foto vier da galeria
    private Bitmap imageBitmap; // Usado se a foto vier da câmera

    private double latitude, longitude;
    private FirebaseFirestore db;
    private StorageReference storageRef;

    // Lançador 1: Galeria (Retorna um Uri)
    private final ActivityResultLauncher<String> selecionarImagem = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    imageUri = uri;
                    imageBitmap = null; // Limpa o bitmap caso o usuário mude de ideia
                    imgPlanta.setImageURI(uri);
                }
            }
    );

    // Lançador 2: Câmera Direta (Retorna um Bitmap provisório)
    private final ActivityResultLauncher<Void> tirarFoto = registerForActivityResult(
            new ActivityResultContracts.TakePicturePreview(),
            bitmap -> {
                if (bitmap != null) {
                    imageBitmap = bitmap;
                    imageUri = null; // Limpa o uri caso o usuário mude de ideia
                    imgPlanta.setImageBitmap(bitmap);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nova_publicacao);

        db = FirebaseFirestore.getInstance();
        storageRef = FirebaseStorage.getInstance().getReference("fotos_plantas");

        latitude = getIntent().getDoubleExtra("latitude", 0.0);
        longitude = getIntent().getDoubleExtra("longitude", 0.0);

        imgPlanta = findViewById(R.id.imgPlanta);
        edtNomePlanta = findViewById(R.id.edtNomePlanta);
        edtUsos = findViewById(R.id.edtUsos);
        Button btnSalvar = findViewById(R.id.btnSalvarPublicacao);

        imgPlanta.setOnClickListener(v -> mostrarMenuDeImagem());

        btnSalvar.setOnClickListener(v -> {
            if ((imageUri != null || imageBitmap != null) && !edtNomePlanta.getText().toString().isEmpty()) {
                Toast.makeText(this, "Salvando, aguarde...", Toast.LENGTH_SHORT).show();
                salvarNoFirebase();
            } else {
                Toast.makeText(this, "Selecione uma foto e preencha o nome", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void mostrarMenuDeImagem() {
        String[] opcoes = {"Tirar Foto", "Escolher da Galeria"};
        new AlertDialog.Builder(this)
                .setTitle("Adicionar foto da planta")
                .setItems(opcoes, (dialog, qualSelecionou) -> {
                    if (qualSelecionou == 0) {
                        // AQUI ESTAVA O ERRO! Agora chamamos a função de alta resolução
                        abrirCameraAltaResolucao();
                    } else {
                        selecionarImagem.launch("image/*");
                    }
                })
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && requestCode == 100) {
            // A foto de alta qualidade já está salva no imageUri!
            imageBitmap = null; // Limpa o bitmap antigo para não dar conflito
            imgPlanta.setImageURI(imageUri);
        }
    }

    private void salvarNoFirebase() {
        String base64Foto = "";

        try {
            Bitmap bitmapFinal = null;

            if (imageUri != null) {
                InputStream inputStream = getContentResolver().openInputStream(imageUri);
                Bitmap bitmapBruto = BitmapFactory.decodeStream(inputStream);
                Bitmap bitmapRotacionado = corrigirRotacaoDaFoto(bitmapBruto, imageUri);
                bitmapFinal = redimensionarProporcionalmente(bitmapRotacionado, 1024);
            } else if (imageBitmap != null) {
                bitmapFinal = imageBitmap;
            }

            if (bitmapFinal != null) {
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                bitmapFinal.compress(Bitmap.CompressFormat.JPEG, 90, baos);
                byte[] bytes = baos.toByteArray();

                // 🚨 CORREÇÃO AQUI: Mudamos de Base64.DEFAULT para Base64.NO_WRAP
                // Isso impede que a string ganhe quebras de linha que destroem o Base64
                base64Foto = Base64.encodeToString(bytes, Base64.NO_WRAP);

                salvarDadosFirestore(base64Foto);
            } else {
                Toast.makeText(this, "Selecione ou tire uma foto primeiro", Toast.LENGTH_SHORT).show();
            }

        } catch (Exception e) {
            Toast.makeText(this, "Erro ao processar imagem: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

// === MÉTODOS AUXILIARES NOVOS ===

    // Ajusta a rotação lendo o EXIF original da foto
    private Bitmap corrigirRotacaoDaFoto(Bitmap bitmap, Uri uri) {
        try {
            InputStream input = getContentResolver().openInputStream(uri);
            ExifInterface exif = new ExifInterface(input);
            int orientacao = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);

            Matrix matrix = new Matrix();
            switch (orientacao) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270);
                    break;
            }

            input.close();
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        } catch (Exception e) {
            e.printStackTrace();
            return bitmap; // Se der erro, retorna a imagem como estava
        }
    }

    // Evita que a foto fique "esmagada" ou achatada
    private Bitmap redimensionarProporcionalmente(Bitmap imagem, int tamanhoMaximo) {
        int largura = imagem.getWidth();
        int altura = imagem.getHeight();

        float proporcao = (float) largura / (float) altura;
        if (proporcao > 1) { // Imagem na horizontal
            largura = tamanhoMaximo;
            altura = (int) (largura / proporcao);
        } else { // Imagem na vertical ou quadrada
            altura = tamanhoMaximo;
            largura = (int) (altura * proporcao);
        }

        return Bitmap.createScaledBitmap(imagem, largura, altura, true);
    }

    // Converte a imagem em texto Base64
    private String converterBitmapParaBase64(Bitmap bitmap) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, baos); // compactação com boa qualidade
        byte[] bytes = baos.toByteArray();
        return Base64.encodeToString(bytes, Base64.DEFAULT);
    }

    private void salvarDadosFirestore(String fotoBase64) {
        Map<String, Object> publicacao = new HashMap<>();
        publicacao.put("nomePlanta", edtNomePlanta.getText().toString());
        publicacao.put("usos", edtUsos.getText().toString());
        publicacao.put("fotoBase64", fotoBase64); // Salva a foto direto no banco
        publicacao.put("latitude", latitude);
        publicacao.put("longitude", longitude);

        publicacao.put("status_analise", "pendente");

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            publicacao.put("userId", FirebaseAuth.getInstance().getCurrentUser().getUid());
        }
        publicacao.put("timestamp", System.currentTimeMillis());

        db.collection("publicacoes")
                .add(publicacao)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "sua publicação está em análise", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Erro ao salvar dados: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    // Variável global para guardar o caminho (caso precise)
    String caminhoFotoAtual;

    private void abrirCameraAltaResolucao() {
        android.content.Intent intent = new android.content.Intent(MediaStore.ACTION_IMAGE_CAPTURE);

        File arquivoFoto = null;
        try {
            arquivoFoto = criarArquivoDeImagem();
        } catch (IOException ex) {
            Toast.makeText(this, "Erro ao criar arquivo para foto", Toast.LENGTH_SHORT).show();
            return; // Para a execução se não conseguir criar o arquivo
        }

        // Se o arquivo foi criado com sucesso, diz para a câmera salvar nele
        if (arquivoFoto != null) {
            imageUri = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider",
                    arquivoFoto);

            intent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);

            try {
                startActivityForResult(intent, 100);
            } catch (android.content.ActivityNotFoundException e) {
                // Se o celular não tiver nenhuma câmera instalada, avisa o usuário
                Toast.makeText(this, "Erro: Câmera não encontrada no dispositivo", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // Cria um arquivo vazio e seguro com o timestamp atual
    private File criarArquivoDeImagem() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String nomeArquivo = "JPEG_" + timeStamp + "_";
        File pastaDeArmazenamento = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File imagem = File.createTempFile(nomeArquivo, ".jpg", pastaDeArmazenamento);

        caminhoFotoAtual = imagem.getAbsolutePath();
        return imagem;
    }
}