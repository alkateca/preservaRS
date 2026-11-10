# Explicação da Arquitetura de Testes, Cobertura e Tecnologias Android — PreservaRS 🌿📱

Este documento detalha como os conceitos de **Verificação e Validação (V&V)** foram aplicados ao aplicativo **PreservaRS**, as decisões arquiteturais adotadas especificamente por se tratar de um projeto **Android (Java)** e os resultados de cobertura de código aferidos pelo **JaCoCo**.

---

## 1. Desafio de Testar um Projeto Android e Arquitetura Aplicada

Em aplicações Android tradicionais, grande parte da lógica de negócio costuma ficar acoplada diretamente dentro das classes de tela (`Activities` como [`HomeActivity.java`](../app/src/main/java/com/example/preservars/HomeActivity.java), [`DetalhePublicacaoActivity.java`](../app/src/main/java/com/example/preservars/DetalhePublicacaoActivity.java), [`NovaPublicacaoActivity.java`](../app/src/main/java/com/example/preservars/NovaPublicacaoActivity.java) e [`ProfileActivity.java`](../app/src/main/java/com/example/preservars/ProfileActivity.java)) e misturada com chamadas assíncronas a serviços externos como **Firebase Authentication**, **Cloud Firestore** e **Google Maps SDK**.

Para viabilizar uma verificação rigorosa segundo a **Pirâmide de Testes**, o sistema foi estruturado em **4 camadas testáveis**:

1. **Camada de Domínio (`com.example.preservars.domain`)**:
   - Contém as regras de negócio puras do aplicativo: cálculo de elegibilidade do bônus de login diário (`24h = 86.400.000 ms`), regras da Missão Social (`+50 pts` ao visualizar postagens de terceiros), cálculo de horas restantes, cálculo de posição no Ranking Global, validação de coordenadas geográficas (`[-90, 90]` e `[-180, 180]`) e cálculo geométrico de redimensionamento proporcional de imagens (`1024px`) e rotação EXIF.
2. **Camada de Repositório (`com.example.preservars.repository`)**:
   - Define contratos ([`UsuarioRepository.java`](../app/src/main/java/com/example/preservars/repository/UsuarioRepository.java) e [`PublicacaoRepository.java`](../app/src/main/java/com/example/preservars/repository/PublicacaoRepository.java)) e implementações estruturadas em memória ([`InMemoryUsuarioRepository.java`](../app/src/main/java/com/example/preservars/repository/InMemoryUsuarioRepository.java) e [`InMemoryPublicacaoRepository.java`](../app/src/main/java/com/example/preservars/repository/InMemoryPublicacaoRepository.java)) que permitem testar a persistência das coleções `usuarios` e `publicacoes` de forma determinística e sem dependência de rede externa.
3. **Camada de Componentes (`com.example.preservars.component`)**:
   - Integra múltiplas classes de domínio e repositórios para validar subsistemas completos: [`RankingComponent.java`](../app/src/main/java/com/example/preservars/component/RankingComponent.java) (painel de perfil e Top 50 do Ranking Global), [`MapaPublicacaoComponent.java`](../app/src/main/java/com/example/preservars/component/MapaPublicacaoComponent.java) (publicação georreferenciada, carregamento de pinos do mapa, abertura de detalhes com Missão Social, reações `"Útil"` e denúncias) e [`PreferenciasETarefasComponent.java`](../app/src/main/java/com/example/preservars/component/PreferenciasETarefasComponent.java) (`SharedPreferences` do Card de Boas-Vindas e agendamento periódico de 24h do `MissaoWorker`).
4. **Camada de Sistema / UI (`com.example.preservars.system` e `androidTest`)**:
   - Valida o comportamento ponta a ponta do aplicativo sob a perspectiva do usuário final, combinando testes instrumentados de interface com **Espresso** e jornadas completas de usuário (*End-to-End*).

---

## 2. Como Cada Nível de Teste Foi Aplicado

### 2.1. Análise Estática (Inspeção sem execução de código)
- **Aplicação:** Configuramos o plugin **PMD 6.55.0** e o **Android Lint** no arquivo [`app/build.gradle`](../app/build.gradle), utilizando o conjunto de regras [`app/config/pmd/pmd-ruleset.xml`](../app/config/pmd/pmd-ruleset.xml) (cobrindo *Best Practices*, *Error Prone*, *Design*, *Performance*, *Security* e *Multithreading*).
- **Resultados Obtidos:** A ferramenta analisou todo o código Java do projeto e detectou apontamentos reais nas Activities originais, tais como:
  - `CloseResource`: fluxos `InputStream` abertos ao ler fotos da galeria em `NovaPublicacaoActivity` sem fechamento garantido em bloco `try-with-resources`;
  - `SimpleDateFormatNeedsLocale`: formatação de timestamp de arquivo de câmera sem especificação de `Locale`;
  - `AvoidLiteralsInIfCondition` / `AvoidDuplicateLiterals`: repetição de literais mágicos (`86400000`) e chaves de banco;
  - `CognitiveComplexity`: métodos de carregamento de tela que acumulavam lógica de banco, regra de negócio e atualização de interface.

### 2.2. Testes Unitários (Menor granularidade — Isolados na JVM)
- **Aplicação:** Implementados em [`GamificacaoServiceTest.java`](../app/src/test/java/com/example/preservars/domain/GamificacaoServiceTest.java), [`PublicacaoServiceTest.java`](../app/src/test/java/com/example/preservars/domain/PublicacaoServiceTest.java) e [`ImagemUtilsTest.java`](../app/src/test/java/com/example/preservars/domain/ImagemUtilsTest.java) utilizando **JUnit 5** e **Mockito**.
- **Técnicas Empregadas:**
  - **Análise de Valor Limite:** Teste no limite exato da janela de 24 horas (`86.400.000 ms` retorna `false`, enquanto `86.400.001 ms` retorna `true`) e nos limites geográficos (`-90.0°`, `90.0°`, `-90.001°`, `-180.0°`, `180.001°`).
  - **Particionamento de Equivalência:** Testes parametrizados (`@ParameterizedTest` / `@CsvSource`) para imagens horizontais (`2048x1024 -> 1024x512`), verticais (`1500x3000 -> 512x1024`), quadradas (`4000x4000 -> 1024x1024`) e dimensões inválidas (`<= 0`).
  - **Isolamento com Dublês de Teste (`@Mock`):** Uso do **Mockito** (`verify`, `never`, `ArgumentCaptor`) para comprovar que o bônus diário (`+5 pts`) e a Missão Social (`+50 pts`) acionam o repositório apenas quando todas as precondições são atendidas e jamais pontuam quando o usuário abre a própria publicação (`donoDoPostId.equals(meuId)`).

### 2.3. Testes de Componente (Granularidade intermediária — Módulos e Persistência)
- **Aplicação:** Implementados em [`RankingComponentTest.java`](../app/src/test/java/com/example/preservars/component/RankingComponentTest.java), [`MapaPublicacaoComponentTest.java`](../app/src/test/java/com/example/preservars/component/MapaPublicacaoComponentTest.java) e [`PreferenciasETarefasComponentTest.java`](../app/src/test/java/com/example/preservars/component/PreferenciasETarefasComponentTest.java).
- **O que validam:**
  - Persistência real em memória das coleções `usuarios` e `publicacoes`;
  - Inserção de 60 usuários com pontuações distintas, validando a ordenação decrescente (`DESCENDING`) e paginação estrita nos **Top 50** do Ranking Global;
  - Fluxo integrado entre módulos: publicação de planta pelo Usuário A (concedendo `+50 pts` da Missão Diária) → geração de marcador no mapa (`PinoMapaDto`) → abertura dos detalhes pelo Usuário B (concedendo `+50 pts` da Missão Social) → reação `"Útil (1)"` → denúncia (`status_analise = "em_revisao"`) → listagem de histórico no perfil;
  - Estado persistente do Card de Boas-Vindas (`primeira_vez_home`) e idempotência do agendamento periódico de 24 horas (`ExistingPeriodicWorkPolicy.KEEP`) do `MissaoWorker`.

### 2.4. Testes de Sistema (Maior granularidade — Perspectiva do Usuário Final)
Por se tratar de uma aplicação móvel Android, os testes de sistema foram implementados em duas frentes complementares:
1. **Testes Instrumentados de UI Android com Espresso ([`PreservaRSSystemEspressoTest.java`](../app/src/androidTest/java/com/example/preservars/PreservaRSSystemEspressoTest.java))**:
   - Enquanto aplicações Web utilizam Selenium, Cypress ou Playwright, no Android a ferramenta padrão oficial para testes de sistema na interface gráfica é o **Espresso** (`androidx.test.espresso`).
   - Os testes inicializam as Activities reais (`ActivityScenario`), validam elementos visuais na tela (`onView(withId(...)).check(matches(isDisplayed()))`), preenchem formulários (`typeText(...)`), clicam em botões (`click()`) e verificam diálogos e navegação entre `LoginActivity`, `HomeActivity`, `NovaPublicacaoActivity`, `ProfileActivity` e `RankingActivity`.
2. **Jornadas End-to-End de Sistema ([`PreservaRSSystemEndToEndTest.java`](../app/src/test/java/com/example/preservars/system/PreservaRSSystemEndToEndTest.java))**:
   - Valida jornadas completas do usuário final atravessando todas as 6 telas do aplicativo (`TELA_LOGIN` → `TELA_HOME` → `TELA_NOVA_PUBLICACAO` → `TELA_DETALHE_PUBLICACAO` → `TELA_PERFIL` → `TELA_RANKING`), incluindo validação de mensagens de feedback (`Toast`), permissão de GPS negada e trilha de auditoria de navegação.

### 2.5. Testes Extras: Segurança e Carga
- **Testes de Segurança ([`PreservaRSSecurityTest.java`](../app/src/test/java/com/example/preservars/extra/PreservaRSSecurityTest.java))**:
  - Testam proteção contra auto-pontuação, proteção contra *replay attack* no cooldown de 24h, bloqueio de usuários não autenticados, rejeição de coordenadas falsas (`NaN` / `Infinity`) e realizam uma **auditoria automatizada nos arquivos Android** ([`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml), [`file_paths.xml`](../app/src/main/res/xml/file_paths.xml) e [`MissaoWorker.java`](../app/src/main/java/com/example/preservars/MissaoWorker.java)), verificando que as Activities internas possuem `android:exported="false"`, que o `FileProvider` não expõe a raiz do sistema de arquivos e que o `PendingIntent` utiliza `FLAG_IMMUTABLE`.
- **Testes de Carga e Concorrência ([`PreservaRSLoadTest.java`](../app/src/test/java/com/example/preservars/extra/PreservaRSLoadTest.java) e [`load-test-k6.js`](./relatorios/testes-extras/load-test-k6.js))**:
  - Avaliam o sistema sob carga de **2.500 usuários ativos** com 100 consultas consecutivas ao Ranking Global, **1.000 publicações georreferenciadas** no mapa e **200 reações simultâneas em 16 threads concorrentes** (comprovando consistência atômica sem *race conditions* e tempo de resposta `< 200 ms`), além do script **K6** para teste de carga HTTP na API REST do Firestore.

---

## 3. Tecnologias Utilizadas (Justificativa para o Ecossistema Android)

| Tecnologia | Versão | Papel no Projeto | Por que foi usada neste projeto Android? |
| :--- | :---: | :--- | :--- |
| **Gradle + Android Gradle Plugin (AGP)** | `9.1.0` / `9.0.1` | Automação de Build e Verificação | Gerenciador oficial do ecossistema Android; centraliza compilação, análise estática, execução de testes e geração de relatórios em linha de comando. |
| **PMD + Android Lint** | `6.55.0` | Análise Estática de Código | O **PMD** inspeciona a árvore sintática (AST) do código Java em busca de defeitos e complexidade, enquanto o **Android Lint** analisa recursos XML e o `AndroidManifest.xml`. |
| **JUnit 5 (Jupiter)** | `5.10.2` | Framework de Testes Unitários, de Componente e E2E | Suporta testes parametrizados (`@ParameterizedTest`), agrupamento semântico (`@Nested`) e execução rápida na JVM local. |
| **Mockito** | `5.11.0` | Framework de Mocking (Dublês) | Essencial no Android para isolar serviços que dependem do Google Play Services/Firebase (`UsuarioRepository`, `PublicacaoRepository`) sem exigir conexão com a nuvem durante os testes unitários. |
| **JaCoCo** | `0.8.12` | Ferramenta de Cobertura de Código | Instrumenta o bytecode Java em tempo de execução para medir com precisão quantas instruções, linhas, métodos e desvios condicionais (`branches`) foram cobertos pelos testes. |
| **AndroidX Espresso** | `3.7.0` | Framework de Testes de Sistema / UI Android | Equivalente nativo ao Selenium/Cypress/Playwright para aplicativos Android; interage com a árvore de `Views` sincronizado com a *Main Thread* do sistema operacional. |
| **K6 + Java Concurrency (`ExecutorService`)** | — | Testes de Carga e Estresse | Permite validar tanto a concorrência multithread interna dos componentes quanto a latência (`p95 < 500ms`) sob múltiplos usuários virtuais na API REST do Firestore. |

---

## 4. Métricas de Cobertura Alcançadas (JaCoCo)

Os relatórios gerados pelo **JaCoCo** ([`docs/relatorios/testes-unitarios/html/index.html`](./relatorios/testes-unitarios/html/index.html)) demonstram **99% de cobertura total de instruções** e **99,4% de cobertura de linhas**:

| Pacote Avaliado | Nível Principal | Instruções Cobertas | Linhas Cobertas | Métodos Cobertos | Classes Cobertas | Branches Cobertos |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: |
| `com.example.preservars.domain` | Teste Unitário | **100%** (529 / 529) | **100%** (118 / 118) | **100%** (28 / 28) | **100%** (3 / 3) | **95%** (118 / 124) |
| `com.example.preservars.repository` | Teste de Componente | **99%** (382 / 384) | **100%** (96 / 96) | **100%** (38 / 38) | **100%** (3 / 3) | **83%** (20 / 24) |
| `com.example.preservars.component` | Teste de Componente | **99%** (708 / 713) | **99,5%** (183 / 184) | **100%** (54 / 54) | **100%** (8 / 8) | **72%** (36 / 50) |
| `com.example.preservars.system` | Teste de Sistema (E2E) | **98%** (397 / 404) | **97,8%** (91 / 93) | **91,7%** (22 / 24) | **100%** (2 / 2) | **73%** (28 / 38) |
| **TOTAL CONSOLIDADO** | **Todos os Níveis** | **99% (2.016 / 2.030)** | **99,4% (488 / 491)** | **98,6% (142 / 144)** | **100% (16 / 16)** | **85% (202 / 236)** |
