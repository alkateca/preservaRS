# Relatório de Testes de Componente — PreservaRS 🧩

## 1. Visão Geral e Estratégia

Em conformidade com a **Etapa 2.4** do enunciado ([`regras.md`](../../../regras.md)), os **Testes de Componente** foram implementados para validar subsistemas em granularidade maior que o teste unitário, exercitando:
1. **Persistência e Repositórios de Banco de Dados** (`InMemoryUsuarioRepository` e `InMemoryPublicacaoRepository`, simulando as coleções `usuarios` e `publicacoes` do Cloud Firestore com consultas, ordenação, filtros e agregações de contagem);
2. **Integração entre Módulos e Serviços de Domínio** (`RankingComponent`, `MapaPublicacaoComponent`, `GamificacaoService`, `PublicacaoService` e `ImagemUtils`);
3. **Preferências Locais e Tarefas em Segundo Plano** (`PreferenciasETarefasComponent`, validando o estado do Card de Boas-Vindas via `SharedPreferences` e o agendamento periódico de 24h do `MissaoWorker` com política `KEEP`).

### Como Reproduzir a Execução
```bash
./gradlew unitTest jacocoTestReport
```
> No Windows (PowerShell/CMD): `.\gradlew.bat unitTest jacocoTestReport`

---

## 2. Componentes Testados e Cenários Validados

| Suíte de Teste de Componente | Componentes Integrados | Cenários Validados |
| :--- | :--- | :--- |
| [`RankingComponentTest`](../../../app/src/test/java/com/example/preservars/component/RankingComponentTest.java) | `RankingComponent` + `GamificacaoService` + `InMemoryUsuarioRepository` | • Ciclo de vida completo do bônus diário no banco (1º acesso `+5 pts`, bloqueio no mesmo dia, renovação após 24h para `10 pts`)<br>• Consolidação do painel de perfil (`PainelPerfilDto`) integrando dados cadastrais, cálculo de ranking (`#1`, `#2`, `#3`) e status de missões<br>• Ordenação decrescente do Ranking Global e paginação limitada aos **Top 50** dentre 60 usuários persistidos |
| [`MapaPublicacaoComponentTest`](../../../app/src/test/java/com/example/preservars/component/MapaPublicacaoComponentTest.java) | `MapaPublicacaoComponent` + `PublicacaoService` + `ImagemUtils` + `GamificacaoService` + `InMemoryPublicacaoRepository` + `InMemoryUsuarioRepository` | • Fluxo integrado de criação de publicação georreferenciada com redimensionamento proporcional e concessão automática da Missão Diária (`+50 pts`) ao autor<br>• Carregamento de marcadores (`PinoMapaDto`) com coordenadas e snippet padrão<br>• Abertura de detalhes da planta (`DetalhePublicacaoDto`) acionando a Missão Social (`+50 pts`) apenas quando o leitor é distinto do autor e fora do cooldown<br>• Incremento de reações `"Útil (1)" -> "Útil (2)"`, denúncia para moderação (`status_analise = "em_revisao"`) e listagem de histórico por usuário |
| [`PreferenciasETarefasComponentTest`](../../../app/src/test/java/com/example/preservars/component/PreferenciasETarefasComponentTest.java) | `PreferenciasETarefasComponent` (`SharedPreferences` + `MissaoWorker`) | • Exibição do Card de Boas-Vindas na primeira abertura (`primeira_vez_home = true`) e ocultação persistente após fechamento<br>• Idempotência do agendamento periódico de 24h (`LembreteMissao24h`) sob a política `ExistingPeriodicWorkPolicy.KEEP`<br>• Construção da notificação e canal `canal_missoes_preservars` |

---

## 3. Cobertura Alcançada nos Componentes e Repositórios

| Pacote | Instruções | Linhas | Métodos | Classes |
| :--- | :---: | :---: | :---: | :---: |
| `com.example.preservars.component` | **98%** (705 / 713) | **99.5%** (183 / 184) | **100%** (54 / 54) | **100%** (8 / 8) |
| `com.example.preservars.repository` | **99%** (382 / 384) | **100%** (96 / 96) | **100%** (38 / 38) | **100%** (3 / 3) |
| `com.example.preservars.domain` | **100%** (529 / 529) | **100%** (118 / 118) | **100%** (28 / 28) | **100%** (3 / 3) |
| **Total Consolidado** | **99%** (1.616 / 1.626) | **99.7%** (397 / 398) | **100%** (120 / 120) | **100%** (14 / 14) |
