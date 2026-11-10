package com.example.preservars.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Testes Unitários - ImagemUtils")
class ImagemUtilsTest {

    @Test
    @DisplayName("Deve redimensionar imagem horizontal proporcionalmente para o limite máximo de 1024px")
    void deveRedimensionarImagemHorizontalProporcionalmente() {
        int[] dimensoes = ImagemUtils.calcularDimensoesProporcionais(2048, 1024, 1024);
        assertArrayEquals(new int[]{1024, 512}, dimensoes);
    }

    @Test
    @DisplayName("Deve redimensionar imagem vertical proporcionalmente para o limite máximo de 1024px")
    void deveRedimensionarImagemVerticalProporcionalmente() {
        int[] dimensoes = ImagemUtils.calcularDimensoesProporcionais(1500, 3000, 1024);
        assertArrayEquals(new int[]{512, 1024}, dimensoes);
    }

    @Test
    @DisplayName("Deve redimensionar imagem quadrada mantendo lados iguais no tamanho máximo")
    void deveRedimensionarImagemQuadrada() {
        int[] dimensoes = ImagemUtils.calcularDimensoesProporcionais(4000, 4000, 1024);
        assertArrayEquals(new int[]{1024, 1024}, dimensoes);
    }

    @ParameterizedTest
    @CsvSource({
            "0, 1000, 1024",
            "-10, 1000, 1024",
            "1000, 0, 1024",
            "1000, -5, 1024",
            "1000, 1000, 0",
            "1000, 1000, -1024"
    })
    @DisplayName("Deve lançar IllegalArgumentException quando qualquer dimensão for menor ou igual a zero")
    void deveRejeitarDimensoesInvalidas(int largura, int altura, int max) {
        assertThrows(
                IllegalArgumentException.class,
                () -> ImagemUtils.calcularDimensoesProporcionais(largura, altura, max)
        );
    }

    @Test
    @DisplayName("Deve converter orientação EXIF para o ângulo de rotação correto em graus")
    void deveConverterOrientacaoExifParaGraus() {
        assertEquals(90, ImagemUtils.obterAnguloRotacaoExif(ImagemUtils.EXIF_ORIENTATION_ROTATE_90));
        assertEquals(180, ImagemUtils.obterAnguloRotacaoExif(ImagemUtils.EXIF_ORIENTATION_ROTATE_180));
        assertEquals(270, ImagemUtils.obterAnguloRotacaoExif(ImagemUtils.EXIF_ORIENTATION_ROTATE_270));
        assertEquals(0, ImagemUtils.obterAnguloRotacaoExif(ImagemUtils.EXIF_ORIENTATION_NORMAL));
        assertEquals(0, ImagemUtils.obterAnguloRotacaoExif(ImagemUtils.EXIF_ORIENTATION_UNDEFINED));
    }
}
