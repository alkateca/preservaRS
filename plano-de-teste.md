# Plano de Teste — PreservaRS 🌿

## 1. Identificação do Projeto

- **Sistema:** PreservaRS
- **Plataforma:** Android (Java 11 / Android SDK 24–36)
- **Descrição:** Aplicativo móvel colaborativo voltado à catalogação georreferenciada de plantas e seus usos ecológicos/medicinais no Rio Grande do Sul, integrando mapeamento interativo (Google Maps), armazenamento em nuvem (Firebase Authentication, Cloud Firestore e Firebase Storage) e mecânicas de gamificação (bônus diário, missões, notificações via WorkManager e ranking global).

---

## 2. Escopo do Teste

### 2.1. O que será testado (Dentro do Escopo)
1. **Regras de Negócio e Domínio de Gamificação:**
   - Cálculo de elegibilidade e concessão do bônus de login diário (+5 pontos a cada janela de 24 horas / `86.400.000 ms`).
   - Cálculo de elegibilidade da Missão Social (+50 pontos ao visualizar publicação de outro autor respeitando o cooldown de 24 horas).
   - Cálculo de tempo restante (em horas) para desbloqueio da Missão Diária e da Missão Social no perfil do usuário.
   - Cálculo da posição do usuário no Ranking Global (`pessoasNaFrente + 1`) e formatação de exibição (`#1`, `#2`, etc.).
2. **Processamento e Validação de Dados de Publicação:**
   - Validação de campos obrigatórios no cadastro de nova publicação (nome da planta, usos, coordenadas geográficas e presença de imagem).
   - Cálculo de redimensionamento proporcional de imagens mantendo a razão de aspecto (*aspect ratio*) para horizontais, verticais e quadradas (limite de `1024px`).
   - Montagem de payloads (`Map<String, Object>`) para persistência de publicações (`status_analise = "pendente"`, coordenadas, timestamp, autor) e denúncias (`status_analise = "em_revisao"`).
3. **Componentes e Integração de Módulos:**
   - Funcionamento do `RankingAdapter` e `UsuarioRank` (`RecyclerView`) na renderização e ordenação dos itens do ranking.
   - Agendamento e execução do componente de background `MissaoWorker` (`WorkManager`) e criação do canal de notificação.
   - Persistência local de estado de boas-vindas via `SharedPreferences` (`PreservaRS_Prefs`) e fluxo de Intents entre Activities.
   - Integração dos repositórios/serviços de domínio com camadas simuladas do Firebase (`FirebaseFirestore` e `FirebaseAuth`).
4. **Fluxos de Sistema (Perspectiva do Usuário Final - UI):**
   - Tela de Login (`LoginActivity`): exibição da interface de autenticação e acionamento do fluxo de login.
   - Tela Principal (`HomeActivity`): exibição e fechamento persistente do Card de Boas-Vindas, botões de ação flutuantes (`fabPerfil`, `fabNovaPostagem`) e container do mapa.
   - Tela de Nova Publicação (`NovaPublicacaoActivity`): validação de formulário ao tentar salvar sem foto ou sem nome da planta e abertura do diálogo de seleção de mídia.
   - Tela de Detalhes (`DetalhePublicacaoActivity`): exibição dos dados da planta, interação com o botão de reação ("Útil") e abertura do diálogo de confirmação de denúncia.
   - Telas de Perfil e Ranking (`ProfileActivity` e `RankingActivity`): exibição de métricas do usuário, missões e navegação para a lista de classificação.
5. **Qualidade de Código e Segurança (Análise Estática e Testes de Segurança):**
   - Conformidade estática do código-fonte Java e recursos Android (PMD / Android Lint).
   - Verificação de vulnerabilidades básicas (exposição de chaves/credenciais, regras de validação de entrada, permissões do `AndroidManifest.xml` e configuração segura de `FileProvider`).

### 2.2. O que NÃO será testado (Fora do Escopo)
- **Disponibilidade interna dos servidores da Google / Firebase:** A infraestrutura gerenciada do Google Cloud (motores internos do Firebase Auth, Firestore e Google Maps) não é alvo de teste funcional direto, sendo testada apenas a integração do aplicativo com suas interfaces.
- **Hardware físico da câmera e satélite GPS em campo:** A captura óptica real do sensor de câmera e a recepção física de rádio GPS são abstraídas por Intents/provedores simulados no ambiente de teste.
- **Compatibilidade com versões de Android inferiores à API 24 (Android 7.0):** O `minSdk` definido no projeto é 24.

---

## 3. Estratégia de Teste

A estratégia de Verificação e Validação adota a pirâmide de testes combinada com análise estática automatizada no pipeline de build do Gradle:

### 3.1. Análise Estática
- **Abordagem:** Inspeção automatizada do código-fonte e dos recursos Android sem execução do programa, buscando *code smells*, potenciais *bugs* (como `NullPointerException`, recursos não fechados), código morto e falhas de segurança/configuração.
- **Ferramentas:** **PMD** (integrado via plugin Gradle para análise das classes Java) e **Android Lint** (análise estática nativa para projetos Android).
- **Execução:** Reproduzível via linha de comando (`./gradlew pmd` e `./gradlew lintDebug`), gerando relatórios em HTML e XML.

### 3.2. Teste Unitário
- **Abordagem:** Testes de caixa-branca e caixa-preta (particionamento de equivalência e análise de valor limite) focados nas regras de negócio do domínio (cálculo de missões, bônus diário, redimensionamento proporcional, validação de publicações, formatação de histórico e ranking) de forma rápida e isolada na JVM.
- **Ferramentas:** **JUnit 4 / JUnit 5**, **Mockito** (para isolamento de dependências externas como `FirebaseFirestore` e `FirebaseAuth`) e **JaCoCo** para aferição de cobertura de código.
- **Execução:** `./gradlew testDebugUnitTest jacocoTestReport`.

### 3.3. Teste de Componente
- **Abordagem:** Validação de componentes do sistema em granularidade intermediária, testando a integração entre múltiplas classes, adaptadores de interface (`RankingAdapter`), persistência local (`SharedPreferences`), execução de tarefas em segundo plano (`MissaoWorker` com `WorkManager`), construção de Intents entre telas e integração com camadas de repositório/dados.
- **Ferramentas:** **Robolectric** + **AndroidX Test Core** + **WorkManager Testing** + **Mockito**, permitindo executar componentes Android reais (Activities, Adapters, Workers, SharedPreferences, Dialogs) de forma determinística e isolada.
- **Execução:** `./gradlew testDebugUnitTest`.

### 3.4. Teste de Sistema (End-to-End / UI)
- **Abordagem:** Validação do comportamento do software como um todo sob a perspectiva do usuário final, interagindo com os elementos visuais das telas, fluxos de navegação, diálogos de alerta e validações de formulário.
- **Ferramentas:** **Espresso** (`androidx.test.espresso:espresso-core` e `espresso-intents`) em conjunto com **AndroidJUnitRunner** (testes instrumentados em dispositivo/emulador Android) e testes de sistema simulados ponta a ponta.
- **Execução:** `./gradlew connectedDebugAndroidTest` (em emulador/dispositivo) e suíte de validação de fluxos de UI.

### 3.5. Testes Extras (Segurança e Carga/Desempenho)
- **Testes de Segurança:** Auditoria automatizada e documentada cobrindo:
  1. Prevenção de injeção/corrupção de dados e validação de limites nos documentos enviados ao Firestore;
  2. Verificação de controle de acesso e autenticação (prevenção de auto-pontuação na Missão Social e ações sem usuário autenticado);
  3. Análise de exposição de dados sensíveis e chaves de API no manifesto e arquivos de configuração;
  4. Segurança no compartilhamento de arquivos via `FileProvider` (`file_paths.xml` e `FLAG_IMMUTABLE` em `PendingIntent`).
- **Testes de Carga / Desempenho de Processamento:** Avaliação do comportamento do sistema sob volume elevado de registros no Ranking/Mapa e processamento em lote de payloads Base64 e consultas de publicações.

---

## 4. Critérios de Entrada e Saída

### 4.1. Critérios de Entrada (Quando os testes começam)
1. Ambiente de desenvolvimento configurado com JDK 11+ e Android SDK (API 36) instalado.
2. Projeto compilando sem erros de sintaxe via Gradle (`./gradlew assembleDebug`).
3. Dependências de teste (JUnit, Mockito, Robolectric, Espresso, JaCoCo e PMD) declaradas e resolvidas no arquivo `app/build.gradle`.
4. Plano de teste revisado e casos de teste especificados.

### 4.2. Critérios de Saída (Quando os testes são considerados concluídos)
1. **Execução completa:** 100% dos testes unitários, de componente e de sistema planejados executados.
2. **Taxa de aprovação:** Zero falhas ou erros nos testes automatizados (`BUILD SUCCESSFUL`).
3. **Cobertura de código:** Cobertura mínima de **80%** nas classes e métodos de regras de negócio/domínio do sistema medida pelo **JaCoCo**.
4. **Análise estática:** Execução concluída do **PMD** e **Android Lint** sem violações críticas bloqueantes e com relatórios gerados e versionados/reproduzíveis no repositório.
5. **Documentação de evidências:** Relatórios de testes, cobertura e análise de segurança disponíveis e reproduzíveis pela avaliação.

### 4.3. Critérios de Suspensão e Retomada
- **Suspensão:** Quebra na compilação principal do projeto (`assembleDebug`) ou falha de ambiente que impeça a inicialização da JVM/Android Runtime.
- **Retomada:** Correção imediata do erro de compilação ou restabelecimento do ambiente do SDK.

---

## 5. Riscos e Mitigação

| ID | Risco Identificado | Probabilidade | Impacto | Estratégia de Mitigação |
| :--- | :--- | :---: | :---: | :--- |
| **R01** | **Forte acoplamento com serviços em nuvem (Firebase Auth / Firestore)** dificultando testes isolados e determinísticos. | Alta | Alto | Extrair e modularizar a lógica de domínio/regras de negócio e utilizar **Mockito** para simular respostas assíncronas do Firebase sem depender de rede externa. |
| **R02** | **Dependência de hardware/emulador para Google Maps e GPS (`FusedLocationProviderClient`)** em testes automatizados. | Média | Médio | Testar o envio e recebimento de coordenadas (`latitude`/`longitude`) via Intents e componentes simulados com Robolectric/Espresso, isolando a renderização proprietária do SDK de mapas. |
| **R03** | **Estouro de memória (`OutOfMemoryError`) ou corrupção ao manipular imagens em Base64.** | Média | Alto | Implementar testes unitários e de componente específicos para o redimensionamento proporcional (`1024px`) e codificação `Base64.NO_WRAP`. |
| **R04** | **Flakiness (instabilidade) em testes de UI com animações ou chamadas assíncronas.** | Média | Médio | Desabilitar animações no ambiente de teste e validar estados de UI de forma síncrona/controlada via Espresso e ActivityScenario. |
| **R05** | **Manipulação indevida de pontuação (bônus diário ou missão social duplicada).** | Baixa | Alto | Criar casos de teste de valor limite para a janela de 24h (`86.400.000 ms`) e validar o bloqueio quando `donoDoPostId.equals(meuId)`. |

---

## 6. Cronograma das Atividades

| Etapa | Atividade | Entregável / Artefato | Status |
| :---: | :--- | :--- | :---: |
| **1** | Definição do Projeto e Escopo Inicial | Documento PDF (Etapa 1) | ✅ Concluído |
| **2** | Elaboração do Plano de Teste | [`plano-de-teste.md`](./plano-de-teste.md) | ✅ Concluído |
| **3** | Configuração e Execução de Análise Estática (PMD + Android Lint) | Tarefas no [`app/build.gradle`](./app/build.gradle) e [`relatorio-analise-estatica.md`](./docs/relatorios/analise-estatica/relatorio-analise-estatica.md) | ✅ Concluído |
| **4** | Implementação de Testes Unitários e Cobertura (JUnit 5 + Mockito + JaCoCo) | Classes em `app/src/test/.../domain/` e [`relatorio-testes-unitarios.md`](./docs/relatorios/testes-unitarios/relatorio-testes-unitarios.md) | ✅ Concluído |
| **5** | Implementação de Testes de Componente (Repositórios, Ranking, Mapa, Preferências) | Suíte em `app/src/test/.../component/` e [`relatorio-testes-componente.md`](./docs/relatorios/testes-componente/relatorio-testes-componente.md) | ✅ Concluído |
| **6** | Implementação de Testes de Sistema / UI (Espresso + Jornadas End-to-End) | Suítes em `app/src/androidTest/` e `app/src/test/.../system/` + [`relatorio-testes-sistema.md`](./docs/relatorios/testes-sistema/relatorio-testes-sistema.md) | ✅ Concluído |
| **7** | Testes Extras (Segurança e Carga com JUnit + K6) e Consolidação de Evidências | Suíte em `app/src/test/.../extra/`, [`load-test-k6.js`](./docs/relatorios/testes-extras/load-test-k6.js) e [`relatorio-testes-extras.md`](./docs/relatorios/testes-extras/relatorio-testes-extras.md) | ✅ Concluído |

---

## 7. Ambiente e Ferramentas

### 7.1. Ambiente de Hardware e Software
- **Sistema Operacional:** Windows / Linux / macOS (compatível com Android SDK)
- **Linguagem de Programação:** Java 11
- **Plataforma / SDK:** Android SDK (`minSdk 24`, `targetSdk 36`, `compileSdk 36`)
- **Gerenciador de Build:** Gradle 9.x com Android Gradle Plugin (AGP) `9.0.1`
- ** Principais Bibliotecas da Aplicação:**
  - AndroidX (`AppCompat`, `ConstraintLayout`, `Activity`, `CardView`, `RecyclerView`, `WorkManager 2.9.0`)
  - Material Design Components (`com.google.android.material`)
  - Firebase (`firebase-auth`, `firebase-firestore`, `firebase-storage`, `firebase-database`)
  - Google Play Services (`play-services-maps`, `play-services-location`, `play-services-auth`)
  - Glide `4.16.0` (carregamento e transformação de imagens)

### 7.2. Ferramentas de Verificação e Validação

| Categoria | Ferramenta | Finalidade no Projeto | Comando de Execução |
| :--- | :--- | :--- | :--- |
| **Análise Estática** | **PMD 6.55.0** + **Android Lint** | Detecção de defeitos estáticos, más práticas de código Java, problemas de recursos XML e segurança Android. | `./gradlew pmd` |
| **Teste Unitário** | **JUnit 5 (`5.10.2`)** + **Mockito (`5.11.0`)** | Testes isolados das regras de domínio, cálculos de gamificação, validações e processamento de dados. | `./gradlew unitTest` |
| **Cobertura de Código** | **JaCoCo (`0.8.12`)** | Geração de métricas e relatórios visuais (HTML/XML) de cobertura de instruções, linhas e branches nos testes. | `./gradlew jacocoTestReport` |
| **Teste de Componente** | **JUnit 5** + Repositórios em Memória | Validação isolada de componentes e módulos integrados (`RankingComponent`, `MapaPublicacaoComponent`, `PreferenciasETarefasComponent`). | `./gradlew unitTest` |
| **Teste de Sistema** | **Espresso** + **Orquestrador E2E** | Validação funcional ponta a ponta das interfaces gráficas e jornadas completas sob a perspectiva do usuário final. | `./gradlew unitTest` / `./gradlew connectedDebugAndroidTest` |
| **Testes Extras** | **JUnit 5 (Segurança/Carga)** + **K6** | Verificação de vulnerabilidades (autorização, injeção, manifesto Android) e testes de carga/concorrência. | `./gradlew unitTest` / `k6 run docs/relatorios/testes-extras/load-test-k6.js` |
