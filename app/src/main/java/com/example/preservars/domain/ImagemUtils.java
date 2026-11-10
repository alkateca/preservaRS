package com.example.preservars.domain;

/**
 * Utilitário de domínio para cálculos geométricos de redimensionamento proporcional
 * e orientação EXIF de imagens das plantas.
 */
public final class ImagemUtils {

    public static final int TAMANHO_MAXIMO_PADRAO = 1024;

    // Constantes padrão da especificação EXIF (compatíveis com android.media.ExifInterface)
    public static final int EXIF_ORIENTATION_UNDEFINED = 0;
    public static final int EXIF_ORIENTATION_NORMAL = 1;
    public static final int EXIF_ORIENTATION_ROTATE_180 = 3;
    public static final int EXIF_ORIENTATION_ROTATE_90 = 6;
    public static final int EXIF_ORIENTATION_ROTATE_270 = 8;

    private ImagemUtils() {
        // Classe utilitária
    }

    /**
     * Calcula as novas dimensões [largura, altura] mantendo a proporção original
     * limitada ao tamanhoMaximo no maior eixo.
     *
     * @param larguraOriginal largura original da imagem em pixels (> 0)
     * @param alturaOriginal  altura original da imagem em pixels (> 0)
     * @param tamanhoMaximo   limite máximo da maior dimensão (> 0)
     * @return array de 2 posições contendo {novaLargura, novaAltura}
     */
    public static int[] calcularDimensoesProporcionais(
            int larguraOriginal,
            int alturaOriginal,
            int tamanhoMaximo
    ) {
        if (larguraOriginal <= 0 || alturaOriginal <= 0 || tamanhoMaximo <= 0) {
            throw new IllegalArgumentException("As dimensões e o tamanho máximo devem ser positivos");
        }

        int largura = larguraOriginal;
        int altura = alturaOriginal;
        float proporcao = (float) largura / (float) altura;

        if (proporcao > 1.0f) {
            largura = tamanhoMaximo;
            altura = Math.max(1, (int) (largura / proporcao));
        } else {
            altura = tamanhoMaximo;
            largura = Math.max(1, (int) (altura * proporcao));
        }

        return new int[]{largura, altura};
    }

    /**
     * Converte a constante de orientação EXIF em graus de rotação (0, 90, 180 ou 270).
     */
    public static int obterAnguloRotacaoExif(int orientacaoExif) {
        switch (orientacaoExif) {
            case EXIF_ORIENTATION_ROTATE_90:
                return 90;
            case EXIF_ORIENTATION_ROTATE_180:
                return 180;
            case EXIF_ORIENTATION_ROTATE_270:
                return 270;
            default:
                return 0;
        }
    }
}
