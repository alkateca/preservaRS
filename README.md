# PreservaRS 🌿 — Verificação e Validação de Software

Aplicativo móvel colaborativo para **Android (Java 11)** voltado ao mapeamento georreferenciado, catalogação e preservação da flora do Rio Grande do Sul, integrando **Google Maps**, **Firebase (Authentication, Cloud Firestore e Storage)**, **WorkManager** e mecânicas de **gamificação ecológica** (bônus diário, missões, moderação colaborativa e ranking global).

---

## 📋 Índice de Entregáveis (Verificação e Validação)

> 📖 **Leitura Recomendada:** Confira o documento [**Explicação da Arquitetura de Testes, Cobertura e Tecnologias Android (`docs/explicacao-testes-e-tecnologias.md`)**](./docs/explicacao-testes-e-tecnologias.md) para entender detalhadamente como cada nível de teste foi aplicado, as justificativas tecnológicas para o Android e as métricas de cobertura alcançadas.

| Entregável | Documento / Código Principal | Relatórios e Evidências de Execução |
| :--- | :--- | :--- |
| **1. Plano de Teste** | [`plano-de-teste.md`](./plano-de-teste.md) | Escopo, estratégia, critérios de entrada/saída, riscos, cronograma e ferramentas |
| **2. Análise Estática** | [`app/config/pmd/pmd-ruleset.xml`](./app/config/pmd/pmd-ruleset.xml)<br>[`app/build.gradle`](./app/build.gradle) | • [Relatório Consolidado (Markdown)](./docs/relatorios/analise-estatica/relatorio-analise-estatica.md)<br>• [Relatório PMD (HTML)](./docs/relatorios/analise-estatica/pmd.html) / [XML](./docs/relatorios/analise-estatica/pmd.xml) |
| **3. Teste Unitário & Cobertura** | [`GamificacaoServiceTest.java`](./app/src/test/java/com/example/preservars/domain/GamificacaoServiceTest.java)<br>[`PublicacaoServiceTest.java`](./app/src/test/java/com/example/preservars/domain/PublicacaoServiceTest.java)<br>[`ImagemUtilsTest.java`](./app/src/test/java/com/example/preservars/domain/ImagemUtilsTest.java) | • [Relatório de Testes Unitários e Cobertura](./docs/relatorios/testes-unitarios/relatorio-testes-unitarios.md)<br>• [Relatório JaCoCo (HTML - 99% Cobertura)](./docs/relatorios/testes-unitarios/html/index.html)<br>• [Relatório JUnit (HTML)](./docs/relatorios/testes-unitarios/junit-report/index.html) |
| **4. Teste de Componente** | [`RankingComponentTest.java`](./app/src/test/java/com/example/preservars/component/RankingComponentTest.java)<br>[`MapaPublicacaoComponentTest.java`](./app/src/test/java/com/example/preservars/component/MapaPublicacaoComponentTest.java)<br>[`PreferenciasETarefasComponentTest.java`](./app/src/test/java/com/example/preservars/component/PreferenciasETarefasComponentTest.java) | • [Relatório de Testes de Componente](./docs/relatorios/testes-componente/relatorio-testes-componente.md)<br>• [Relatório JaCoCo de Componentes (HTML)](./docs/relatorios/testes-componente/html/index.html) |
| **5. Teste de Sistema (UI / E2E)** | [`PreservaRSSystemEspressoTest.java`](./app/src/androidTest/java/com/example/preservars/PreservaRSSystemEspressoTest.java)<br>[`PreservaRSSystemEndToEndTest.java`](./app/src/test/java/com/example/preservars/system/PreservaRSSystemEndToEndTest.java) | • [Relatório de Testes de Sistema](./docs/relatorios/testes-sistema/relatorio-testes-sistema.md)<br>• [Relatório de Execução E2E (HTML)](./docs/relatorios/testes-sistema/junit-report/index.html) |
| **⭐ Pontuação Extra (Segurança e Carga)** | [`PreservaRSSecurityTest.java`](./app/src/test/java/com/example/preservars/extra/PreservaRSSecurityTest.java)<br>[`PreservaRSLoadTest.java`](./app/src/test/java/com/example/preservars/extra/PreservaRSLoadTest.java)<br>[`load-test-k6.js`](./docs/relatorios/testes-extras/load-test-k6.js) | • [Relatório de Testes de Segurança e Carga](./docs/relatorios/testes-extras/relatorio-testes-extras.md)<br>• [Script de Carga K6](./docs/relatorios/testes-extras/load-test-k6.js) |

---

## 🚀 Como Executar e Reproduzir os Resultados

### 1. Executar toda a pipeline de Verificação (Análise Estática + Testes + Cobertura JaCoCo)
Na raiz do repositório:
```bash
./gradlew pmd unitTest jacocoTestReport
```
> No Windows (PowerShell ou CMD):
> ```powershell
> .\gradlew.bat pmd unitTest jacocoTestReport
> ```

### 2. Executar individualmente cada etapa
- **Análise Estática (PMD):**
  ```bash
  ./gradlew pmd
  ```
- **Testes Unitários, de Componente, Sistema (E2E), Segurança e Carga (JUnit 5 + Mockito):**
  ```bash
  ./gradlew unitTest
  ```
- **Relatório de Cobertura de Código (JaCoCo):**
  ```bash
  ./gradlew jacocoTestReport
  ```
- **Testes Instrumentados de UI Android (Espresso - requer emulador/dispositivo conectado):**
  ```bash
  ./gradlew connectedDebugAndroidTest
  ```
- **Teste de Carga HTTP (K6):**
  ```bash
  k6 run docs/relatorios/testes-extras/load-test-k6.js
  ```

---

## 🏗️ Arquitetura do Projeto

```text
preservaRS/
├── plano-de-teste.md                  # Plano de Teste completo (Etapa 2.1)
├── docs/relatorios/                   # Evidências e relatórios HTML/XML/MD gerados
│   ├── analise-estatica/              # Relatórios PMD (HTML, XML e análise técnica)
│   ├── testes-unitarios/              # Relatórios JUnit 5 e cobertura JaCoCo
│   ├── testes-componente/             # Relatórios dos testes de componente e persistência
│   ├── testes-sistema/                # Relatórios dos testes de sistema (E2E e Espresso)
│   └── testes-extras/                 # Relatórios de Segurança, Carga e script K6
└── app/
    ├── config/pmd/pmd-ruleset.xml     # Regras de análise estática PMD
    └── src/
        ├── main/java/com/example/preservars/
        │   ├── domain/                # Regras de negócio (GamificacaoService, PublicacaoService, ImagemUtils)
        │   ├── repository/            # Interfaces e repositórios de persistência (Usuários e Publicações)
        │   ├── component/             # Módulos integrados (RankingComponent, MapaPublicacaoComponent, etc.)
        │   ├── system/                # Controlador de jornadas E2E (PreservaRSSystemController)
        │   └── *Activity.java         # Activities Android (Login, Home, NovaPublicacao, Detalhe, Profile, Ranking)
        ├── test/java/com/example/preservars/
        │   ├── domain/                # Testes Unitários (JUnit 5 + Mockito)
        │   ├── component/             # Testes de Componente e Persistência
        │   ├── system/                # Testes de Sistema End-to-End
        │   └── extra/                 # Testes de Segurança e Testes de Carga
        └── androidTest/java/com/example/preservars/
            └── PreservaRSSystemEspressoTest.java  # Testes de Sistema UI com Espresso
```
