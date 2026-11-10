# Relatório de Testes de Sistema (End-to-End & UI) — PreservaRS 📱

## 1. Estratégia e Ferramentas Utilizadas

Em conformidade com a **Etapa 2.5** do enunciado ([`regras.md`](../../../regras.md)), os **Testes de Sistema** validam o comportamento do software como um todo sob a perspectiva do usuário final em duas frentes complementares:

1. **Testes Instrumentados de UI Android com Espresso (`androidTest`):**
   - **Classe:** [`PreservaRSSystemEspressoTest.java`](../../../app/src/androidTest/java/com/example/preservars/PreservaRSSystemEspressoTest.java)
   - **Ferramentas:** **Espresso** (`androidx.test.espresso:espresso-core:3.7.0`) + **ActivityScenario** (`androidx.test.ext:junit:1.3.0`) + **AndroidJUnitRunner**.
   - **Objetivo:** Interagir diretamente com as Views das Activities (`LoginActivity`, `HomeActivity`, `NovaPublicacaoActivity`, `ProfileActivity` e `RankingActivity`), verificando visibilidade, textos, cliques de botão, diálogos de alerta e transições de tela em dispositivo/emulador Android.

2. **Testes de Jornadas Ponta a Ponta de Sistema (`test`):**
   - **Classes:** [`PreservaRSSystemController.java`](../../../app/src/main/java/com/example/preservars/system/PreservaRSSystemController.java) e [`PreservaRSSystemEndToEndTest.java`](../../../app/src/test/java/com/example/preservars/system/PreservaRSSystemEndToEndTest.java)
   - **Ferramentas:** **JUnit 5** + Orquestrador de Estado de Sistema End-to-End.
   - **Objetivo:** Executar de forma determinística as jornadas completas do usuário final atravessando todas as 6 telas do sistema (`TELA_LOGIN` → `TELA_HOME` → `TELA_NOVA_PUBLICACAO` → `TELA_DETALHE_PUBLICACAO` → `TELA_PERFIL` → `TELA_RANKING`).

---

## 2. Jornadas do Usuário Final Testadas

| ID | Jornada de Sistema | Fluxo Exercitado sob a Perspectiva do Usuário | Resultado |
| :---: | :--- | :--- | :---: |
| **SYS-01** | **Onboarding, Boas-Vindas e Publicação no Mapa** | Login com Google (`+5 pts`) → Visualização e fechamento do Card de Boas-Vindas (`Começar a explorar`) → Clique em `Nova Planta` com GPS → Bloqueio ao tentar salvar sem nome → Cadastro completo da planta *Macela* com foto (`+50 pts` Missão Diária) → Retorno ao mapa com pino visível → Conferência no Perfil (`55 pts`, `#1`, histórico). | ✅ Aprovado |
| **SYS-02** | **Interação Social Multi-Usuário, Reação, Moderação e Ranking** | Autora publica uma *Araucária* → Segundo usuário faz login → Toca no pino da *Araucária* no mapa → Abre detalhes e ganha `+50 pts` da Missão Social → Clica em `Útil (0)` atualizando para `Útil (1)` → Clica em `Denunciar` e confirma no diálogo (`status_analise = "em_revisao"`) → Abre Perfil e navega para `Top Usuários Preservars` → Recebe notificação periódica de 24h. | ✅ Aprovado |
| **SYS-03** | **Fluxos de Exceção, Permissão GPS Negada e Login Diário** | Tentativa de login sem credencial válida (`Falha no login com Google`) → Retorno após 25h recebendo bônus diário (`+5 pts`) → Tentativa de criar postagem com GPS negado (`Precisamos da sua localização...`) → Bloqueio de ações fora de estado. | ✅ Aprovado |
| **SYS-04** | **Validação de Componentes Visuais via Espresso** | Inspeção visual e interação nas Activities `LoginActivity`, `HomeActivity`, `NovaPublicacaoActivity` (diálogo `Adicionar foto da planta`), `ProfileActivity` e `RankingActivity`. | ✅ Especificado / Instrumentado |

---

## 3. Como Reproduzir

- **Execução dos Testes de Sistema End-to-End na JVM (com relatório HTML e JaCoCo):**
  ```bash
  ./gradlew unitTest jacocoTestReport
  ```
- **Execução dos Testes Instrumentados Espresso (com emulador/dispositivo Android conectado):**
  ```bash
  ./gradlew connectedDebugAndroidTest
  ```
