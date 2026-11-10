# Relatório de Testes Unitários e Cobertura (JaCoCo) — PreservaRS 🧪

## 1. Frameworks e Ferramentas Utilizadas

- **Framework de Testes:** **JUnit 5 (Jupiter `5.10.2`)** + Testes Parametrizados (`junit-jupiter-params`)
- **Framework de Mocking:** **Mockito `5.11.0`** (`mockito-core` + `mockito-junit-jupiter`)
- **Ferramenta de Cobertura de Código:** **JaCoCo `0.8.12`**

### Como Reproduzir a Execução
Na raiz do repositório, execute:
```bash
./gradlew unitTest jacocoTestReport
```
> No Windows (PowerShell/CMD): `.\gradlew.bat unitTest jacocoTestReport`

---

## 2. Classes de Domínio Testadas e Casos de Teste

| Classe deTeste | Classe Alvo | Dublês (Mocks) | Principais Cenários Cobertos |
| :--- | :--- | :--- | :--- |
| [`GamificacaoServiceTest`](../../../app/src/test/java/com/example/preservars/domain/GamificacaoServiceTest.java) | [`GamificacaoService`](../../../app/src/main/java/com/example/preservars/domain/GamificacaoService.java) | `@Mock UsuarioRepository` | • Análise de valor limite da janela de 24h (`86.400.000 ms` vs `86.400.001 ms`)<br>• Cálculo de horas restantes com piso mínimo de `1h` durante cooldown<br>• Concessão de `+5 pontos` no primeiro login (`criarUsuarioInicial`) e após 24h (`concederBonusDiario`)<br>• Bloqueio de bônus duplicado dentro de 24h (`verify(..., never())`)<br>• Regra da Missão Social (`+50 pontos`) impedindo auto-pontuação (`donoDoPostId.equals(meuId)`)<br>• Cálculo e formatação de posição no Ranking Global (`#1`, `1º`, `pts`) |
| [`PublicacaoServiceTest`](../../../app/src/test/java/com/example/preservars/domain/PublicacaoServiceTest.java) | [`PublicacaoService`](../../../app/src/main/java/com/example/preservars/domain/PublicacaoService.java) | `@Mock PublicacaoRepository` | • Validação de formulário obrigatório (presença de foto e nome da planta)<br>• Particionamento de equivalência e limites de coordenadas geográficas (`[-90, 90]`, `[-180, 180]`, `NaN`)<br>• Construção e envio de payload com `status_analise = "pendente"` usando `ArgumentCaptor`<br>• Registro de reação `"Útil"` (`incrementarReacao`) e denúncia (`status_analise = "em_revisao"`)<br>• Formatação de valores padrão (`Planta sem nome`, `Sem informações.`, histórico) |
| [`ImagemUtilsTest`](../../../app/src/test/java/com/example/preservars/domain/ImagemUtilsTest.java) | [`ImagemUtils`](../../../app/src/main/java/com/example/preservars/domain/ImagemUtils.java) | — | • Redimensionamento proporcional de imagens horizontais (`2048x1024 -> 1024x512`), verticais (`1500x3000 -> 512x1024`) e quadradas (`4000x4000 -> 1024x1024`)<br>• Rejeição de dimensões nulas ou negativas<br>• Conversão das constantes EXIF para ângulos de rotação (`0°`, `90°`, `180°`, `270°`) |

---

## 3. Métricas de Cobertura Alcançadas (JaCoCo)

Conforme aferido pelo relatório oficial do **JaCoCo** ([`html/index.html`](./html/index.html) e [`jacocoTestReport.xml`](./jacocoTestReport.xml)):

| Pacote | Instruções (Instructions) | Branches | Linhas (Lines) | Métodos | Classes |
| :--- | :---: | :---: | :---: | :---: | :---: |
| `com.example.preservars.domain` | **100%** (529 / 529) | **95%** (118 / 124) | **100%** (118 / 118) | **100%** (28 / 28) | **100%** (3 / 3) |
| **Total Geral** | **100%** | **95%** | **100%** | **100%** | **100%** |

- **Relatório HTML de Cobertura JaCoCo:** [`docs/relatorios/testes-unitarios/html/index.html`](./html/index.html)
- **Relatório HTML de Execução JUnit:** [`docs/relatorios/testes-unitarios/junit-report/index.html`](./junit-report/index.html)
