package com.example.preservars.domain;

import com.example.preservars.repository.PublicacaoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("Testes Unitários - PublicacaoService (JUnit 5 + Mockito)")
class PublicacaoServiceTest {

    @Mock
    private PublicacaoRepository publicacaoRepository;

    private PublicacaoService publicacaoService;

    @BeforeEach
    void setUp() {
        publicacaoService = new PublicacaoService(publicacaoRepository);
    }

    @Test
    @DisplayName("Deve validar formulário de nova publicação exigindo imagem e nome preenchido")
    void deveValidarFormularioDeNovaPublicacao() {
        assertTrue(PublicacaoService.isFormularioValido(true, "Araucária"));
        assertFalse(PublicacaoService.isFormularioValido(false, "Araucária"));
        assertFalse(PublicacaoService.isFormularioValido(true, null));
        assertFalse(PublicacaoService.isFormularioValido(true, "   "));
    }

    @ParameterizedTest
    @CsvSource({
            "-30.0346, -51.2177, true",
            "-90.0, -180.0, true",
            "90.0, 180.0, true",
            "0.0, 0.0, true",
            "-90.001, -51.0, false",
            "90.001, -51.0, false",
            "-30.0, -180.001, false",
            "-30.0, 180.001, false"
    })
    @DisplayName("Deve validar limites de coordenadas geográficas (latitude e longitude)")
    void deveValidarCoordenadasGeograficas(double lat, double lng, boolean esperado) {
        assertEquals(esperado, PublicacaoService.isCoordenadaValida(lat, lng));
    }

    @Test
    @DisplayName("Deve rejeitar coordenadas NaN")
    void deveRejeitarCoordenadasNaN() {
        assertFalse(PublicacaoService.isCoordenadaValida(Double.NaN, -51.0));
        assertFalse(PublicacaoService.isCoordenadaValida(-30.0, Double.NaN));
    }

    @Test
    @DisplayName("Deve construir payload e salvar publicação no repositório com status pendente")
    void deveRegistrarNovaPublicacaoComMockito() {
        long timestamp = 1_700_000_000_000L;
        Map<String, Object> resultado = publicacaoService.registrarNovaPublicacao(
                " Marcela ",
                " Chá digestivo e calmante ",
                "base64EncodedImageString==",
                -30.0346,
                -51.2177,
                "user-rs-01",
                timestamp
        );

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(publicacaoRepository, times(1)).salvarPublicacao(captor.capture());

        Map<String, Object> salvo = captor.getValue();
        assertEquals("Marcela", salvo.get("nomePlanta"));
        assertEquals("Chá digestivo e calmante", salvo.get("usos"));
        assertEquals("base64EncodedImageString==", salvo.get("fotoBase64"));
        assertEquals(-30.0346, salvo.get("latitude"));
        assertEquals(-51.2177, salvo.get("longitude"));
        assertEquals("pendente", salvo.get("status_analise"));
        assertEquals("user-rs-01", salvo.get("userId"));
        assertEquals(timestamp, salvo.get("timestamp"));
        assertEquals(salvo, resultado);
    }

    @Test
    @DisplayName("Deve permitir construir publicação mesmo com usos nulos e sem userId quando anônimo")
    void deveConstruirPayloadComCamposOpcionaisAusentes() {
        PublicacaoService serviceSemRepo = new PublicacaoService();
        Map<String, Object> payload = serviceSemRepo.registrarNovaPublicacao(
                "Butiá",
                null,
                "fotoBase64Valida",
                -29.5,
                -50.5,
                null,
                123456L
        );

        assertEquals("Butiá", payload.get("nomePlanta"));
        assertEquals("", payload.get("usos"));
        assertNull(payload.get("userId"));
    }

    @Test
    @DisplayName("Deve lançar exceção ao construir publicação com nome, foto ou coordenadas inválidas")
    void deveRejeitarPayloadInvalido() {
        assertThrows(IllegalArgumentException.class, () ->
                PublicacaoService.construirPayloadPublicacao("", "Uso", "foto", -30.0, -51.0, "u1", 1L));
        assertThrows(IllegalArgumentException.class, () ->
                PublicacaoService.construirPayloadPublicacao("Planta", "Uso", " ", -30.0, -51.0, "u1", 1L));
        assertThrows(IllegalArgumentException.class, () ->
                PublicacaoService.construirPayloadPublicacao("Planta", "Uso", "foto", -95.0, -51.0, "u1", 1L));
    }

    @Test
    @DisplayName("Deve registrar reação 'Útil' no repositório via Mockito")
    void deveRegistrarReacaoUtil() {
        publicacaoService.registrarReacaoUtil("doc-planta-99");
        verify(publicacaoRepository, times(1)).incrementarReacao("doc-planta-99");

        assertThrows(IllegalArgumentException.class, () -> publicacaoService.registrarReacaoUtil(null));
        assertThrows(IllegalArgumentException.class, () -> publicacaoService.registrarReacaoUtil("  "));
    }

    @Test
    @DisplayName("Deve registrar denúncia alterando status_analise para 'em_revisao' via Mockito")
    void deveDenunciarPublicacao() {
        publicacaoService.denunciarPublicacao("doc-planta-99");
        verify(publicacaoRepository, times(1)).atualizarStatusAnalise("doc-planta-99", "em_revisao");

        assertThrows(IllegalArgumentException.class, () -> publicacaoService.denunciarPublicacao(null));
        assertThrows(IllegalArgumentException.class, () -> publicacaoService.denunciarPublicacao(""));
    }

    @Test
    @DisplayName("Deve formatar corretamente textos de exibição de detalhes e histórico")
    void deveFormatarTextosDeDetalhesEHistorico() {
        assertEquals("Carqueja", PublicacaoService.formatarNomePlanta("Carqueja"));
        assertEquals("Planta sem nome", PublicacaoService.formatarNomePlanta(null));
        assertEquals("Planta sem nome", PublicacaoService.formatarNomePlanta("   "));

        assertEquals("Medicinal", PublicacaoService.formatarUsosPlanta("Medicinal"));
        assertEquals("Sem informações.", PublicacaoService.formatarUsosPlanta(null));
        assertEquals("Sem informações.", PublicacaoService.formatarUsosPlanta(""));

        assertEquals("Útil (0)", PublicacaoService.formatarTextoReacoes(null));
        assertEquals("Útil (0)", PublicacaoService.formatarTextoReacoes(-3L));
        assertEquals("Útil (12)", PublicacaoService.formatarTextoReacoes(12L));

        assertEquals("Erva-mate - Chimarrão", PublicacaoService.formatarItemHistorico("Erva-mate", "Chimarrão"));
        assertEquals("Planta sem nome - Sem informações.", PublicacaoService.formatarItemHistorico(null, null));
    }
}
