# Nível RS — Monitoramento hidrometeorológico e risco de enchentes

Aplicativo Android (Java) da disciplina de Programação para Dispositivos Móveis — **Opção 3** do enunciado.
Consulta níveis de rios, chuva e condições das estações da Rede Hidrometeorológica da Defesa Civil do RS,
com histórico, mapa e alertas **indicativos**.

> Os alertas do app não são oficiais nem previsão de enchente. Em emergência, siga a Defesa Civil (199) e os Bombeiros (193).

## Sumário

1. [Como compilar e executar](#1-como-compilar-e-executar)
2. [Como gerar o APK](#2-como-gerar-o-apk)
3. [Telas](#3-telas)
4. [Fluxos de navegação](#4-fluxos-de-navegação)
5. [Endpoints consumidos](#5-endpoints-consumidos)
6. [Regras de alerta](#6-regras-de-alerta)
7. [Permissões do dispositivo](#7-permissões-do-dispositivo)
8. [Notificações (HM-07)](#8-notificações-hm-07)
9. [Tratamento de falhas](#9-tratamento-de-falhas)
10. [Testes](#10-testes)
11. [Situação dos requisitos](#11-situação-dos-requisitos)
12. [Decisões do projeto](#12-decisões-do-projeto)
13. [Estrutura do código](#13-estrutura-do-código)

---

## 1. Como compilar e executar

**Requisitos**

- Android Studio recente (o projeto usa Android Gradle Plugin 9.4 e `compileSdk` 37)
- JDK 17 ou superior (o próprio Android Studio já traz um)
- Celular ou emulador com **Android 7.0 (API 24)** ou superior, com internet

**Passos**

1. Clone o repositório:
   ```bash
   git clone https://github.com/Felipox/AppMobileMonitoramentoChuvas.git
   ```
2. No Android Studio: **File > Open** e escolha a pasta clonada. Espere o Gradle sincronizar.
3. Escolha um emulador ou conecte o celular (com *Depuração USB* ativada).
4. Clique em **Run ▶** (módulo `app`).

Não é preciso chave de API nem login: a API da Defesa Civil é pública e o mapa usa OpenStreetMap.
O app compila e roda **sem** o Firebase; ele só é necessário para receber notificações do serviço
externo de disparo (seção 8).

## 2. Como gerar o APK

**APK pronto:** baixe o `NivelRS.apk` na página de
[Releases](https://github.com/Felipox/AppMobileMonitoramentoChuvas/releases) do repositório.

**APK de testes (debug)** — para gerar de novo a partir do código:

- Android Studio: **Build > Generate App Bundles or APKs > Generate APKs**
- ou no terminal: `./gradlew assembleDebug` (no Windows: `gradlew.bat assembleDebug`)
- O arquivo fica em `app/build/outputs/apk/debug/app-debug.apk`.

**APK assinado (release)**, se o professor pedir:

1. **Build > Generate Signed App Bundle or APK > APK**
2. Em *Key store path*, clique em **Create new…** e crie a chave (guarde a senha; **não suba o arquivo `.jks` para o GitHub**).
3. Escolha a variante `release` e finalize. O arquivo fica em `app/release/`.

**AAB:** o enunciado pede AAB "quando aplicável". O AAB (*Android App Bundle*) é o formato exigido para publicar
na Google Play. Como o app **não será publicado na loja**, o AAB não se aplica; a entrega é o APK.

Para instalar o APK no celular: copie o arquivo para o aparelho e abra-o (o Android pede para permitir
"instalar apps desconhecidos" na primeira vez).

## 3. Telas

| Tela | Classe | Requisitos | O que mostra |
|---|---|---|---|
| Inicial | `MainActivity` | HM-01, HM-07, HM-09 | Resumo das estações favoritas, contagem por nível (normal, atenção, alerta, emergência, sem dados), horário da última consulta, botão **Atualizar**, chave para ligar as notificações e botão **Testar notificação** |
| Estações | `ui.ListaActivity` | HM-02, HM-05, HM-09 | Lista de todas as estações com busca (nome, local ou código, sem acento), filtro por região, filtro por tipo (fluviométrica/meteorológica) e "somente favoritas" |
| Mapa | `ui.MapaActivity` | HM-02 | Mapa do RS (OpenStreetMap) com um marcador colorido por estação; ao tocar, mostra o resumo e o botão "Ver detalhes" |
| Detalhes | `ui.DetalheActivity` | HM-03, HM-04, HM-06, HM-08, HM-09 | Situação dos dados, alerta por chuva (24h, 48h e 72h), situação do rio, limiares, aviso sobre o risco de alagamento, medições atuais e gráficos de chuva e nível do rio por período |
| Sobre | `ui.SobreActivity` | HM-10 | Fonte dos dados, como os indicadores são calculados, limites, contatos de emergência e privacidade |

Além disso, há uma **notificação** (`notificacao.Notificacoes`) que, ao ser tocada, abre os detalhes da estação.

**Cores usadas em todo o app**

| Cor | Significado |
|---|---|
| Cinza | Sem dados |
| Verde | Normal |
| Amarelo | Atenção |
| Laranja | Alerta |
| Vermelho | Emergência (chuva) ou Inundação (rio) |

## 4. Fluxos de navegação

```
                    ┌──────────────┐
                    │ Tela inicial │◄────────── toque na notificação de teste
                    └──────┬───────┘
         ┌─────────────────┼──────────────────┬────────────────┐
         ▼                 ▼                  ▼                ▼
   ┌──────────┐      ┌──────────┐       ┌──────────┐     (card de favorita)
   │ Estações │      │   Mapa   │       │  Sobre   │           │
   └────┬─────┘      └────┬─────┘       └──────────┘           │
        │ toque           │ toque no marcador                  │
        │ na estação      │ > "Ver detalhes"                   │
        ▼                 ▼                                    ▼
   ┌────────────────────────────────────────────────────────────────┐
   │                      Detalhes da estação                       │◄── toque em notificação de alerta
   └────────────────────────────────────────────────────────────────┘
```

**Fluxo principal (primeiro uso)**

1. A tela inicial abre vazia e sugere escolher estações.
2. **Estações** → busca ou filtra → toca numa estação.
3. Em **Detalhes**, marca **★ Acompanhar esta estação**.
4. Volta: a estação aparece na tela inicial com a cor do seu estado.
5. Liga **Notificar alertas das favoritas** (no Android 13+ o sistema pede a permissão).
6. **Testar notificação** mostra uma notificação de teste para conferir se o aparelho recebe.

O botão **Voltar** do Android retorna sempre à tela anterior.

## 5. Endpoints consumidos

Documentação oficial: <https://sistemas.defesacivil.rs.gov.br/api-redehidrometeorologica>

| Item | Valor |
|---|---|
| URL | `POST https://redehidrometeorologica.defesacivil.rs.gov.br/graphql` |
| Formato | GraphQL sobre HTTPS, corpo JSON `{"query": "...", "variables": {...}}` |
| Autenticação | Nenhuma (API pública) |
| Limite | 120 requisições por minuto por IP |
| Atualização dos dados | A cada 5 minutos |

A API **só aceita o texto exato das consultas do guia** (outra consulta gera `QUERY_NOT_ALLOWED`).
Por isso elas ficam em arquivos separados, copiados da documentação, e **não devem ser editadas**:

| Consulta | Arquivo | Variáveis | Uso no app |
|---|---|---|---|
| `Tags_data` | `res/raw/consulta_tags_data.graphql` | nenhuma | Leitura atual de todas as estações (~130): nome, posição, região, chuva acumulada, nível e situação do rio, temperatura, umidade, vento etc. |
| `Historic` | `res/raw/consulta_historic.graphql` | `stationCode`, `startDate`, `endDate` (`AAAA-MM-DD HH:MM:SS`, horário de Brasília), `interval` | Gráficos (24h, 72h, 7 e 30 dias) e cálculo da chuva de 72h |

Toda chamada passa por `api.Repositorio`, que usa Retrofit + Gson e guarda a última resposta em memória
(estações por 5 min; chuva de 72h por 15 min) para respeitar o limite da API.

**Serviços externos**

- Mapa: imagens de `tile.openstreetmap.org` (biblioteca osmdroid).
- Disparo de notificações: Firebase Cloud Messaging (seção 8), quando configurado.

## 6. Regras de alerta

**Alerta por chuva** (`model.NivelAlerta.porChuva`) — tabela do enunciado; basta **uma** condição e vale o **maior** nível atingido:

| Nível | Condição |
|---|---|
| Normal | nenhuma condição atingida |
| Atenção | mm24 ≥ 30 **ou** mm48 ≥ 50 **ou** mm72 ≥ 60 |
| Alerta | mm24 ≥ 50 **ou** mm48 ≥ 70 **ou** mm72 ≥ 90 |
| Emergência | mm24 ≥ 80 **ou** mm48 ≥ 100 **ou** mm72 ≥ 120 |

- `mm24` e `mm48` vêm prontos da API (`chuva.acumulado.h024` e `h048`).
- A API **não tem acumulado de 72h**. O app soma a chuva hora a hora da consulta `Historic`; se faltarem horas, o valor aparece como parcial.
- Sem leitura **não** é tratado como normal: aparece "Sem dados".

**Situação do rio** (`model.NivelAlerta.porRio`) — vem pronta da API em `rio.rio_alarmes.inundacao`:
`status` 0 = normalidade, 1 = atenção, 2 = alerta, 3 = inundação. Se `ativo` for falso, a estação não tem limiar cadastrado e o app mostra "Sem dados".

**Estado geral** (cor da lista, do mapa e do resumo): o mais grave entre chuva e rio. Os dois continuam aparecendo separados nos detalhes.

## 7. Permissões do dispositivo

| Permissão | Para quê | Quando é pedida |
|---|---|---|
| `INTERNET` | Consultar a API e baixar o mapa | Automática (instalação) |
| `ACCESS_NETWORK_STATE` | Saber se há conexão (verificação periódica só roda com internet) | Automática |
| `POST_NOTIFICATIONS` | Mostrar notificações (Android 13 ou superior) | Ao ligar as notificações ou tocar em "Testar notificação". Se negada, o app avisa e desliga a chave |

A biblioteca do Firebase acrescenta sozinha as permissões internas que o push precisa
(`WAKE_LOCK` e `com.google.android.c2dm.permission.RECEIVE`); o usuário não é consultado sobre elas.

O app **não** usa localização, câmera, contatos nem armazenamento externo.

## 8. Notificações (HM-07)

O app tem duas formas de avisar, e as duas usam a chave **Notificar alertas das favoritas** da tela inicial:

| Forma | Como funciona | Depende de |
|---|---|---|
| **Push do serviço de disparo** | Um serviço externo (Firebase Cloud Messaging) envia a mensagem; o app a recebe e mostra como notificação local | Projeto Firebase configurado (abaixo) |
| **Verificação no aparelho** | A cada 15 min (mínimo do Android) o app consulta a API e notifica se o nível de uma favorita **subir** | Só internet |

Cada aparelho se inscreve em **tópicos** do Firebase:

- `todos` — avisos gerais (use para a notificação de teste);
- `estacao_CODIGO` — um tópico por estação favorita (caracteres fora de `A-Z a-z 0-9 - _ . ~ %` viram `_`).

Ao desligar a chave ou desmarcar a favorita, o aparelho sai dos tópicos.
A tela inicial mostra se o serviço de disparo está configurado.

### Como configurar o Firebase (uma vez, ~10 min)

1. Acesse <https://console.firebase.google.com> com uma conta Google e clique em **Criar projeto** (pode desativar o Google Analytics). É gratuito.
2. No projeto, clique no ícone do **Android** para adicionar um app.
3. Em *Nome do pacote*, digite exatamente `com.example.warningrs`. Os outros campos podem ficar em branco.
4. Baixe o arquivo **`google-services.json`** e coloque-o na pasta **`app/`** do projeto (ao lado de `app/build.gradle.kts`).
5. No Android Studio: **File > Sync Project with Gradle Files** e rode o app de novo.
6. Na tela inicial deve aparecer "Serviço de disparo (Firebase): configurado". Ligue a chave de notificações e aceite a permissão.

O `google-services.json` do projeto Firebase do grupo (`monitoramentochuvas`) **já está no repositório**:
ele identifica o projeto, mas não é uma senha. Quem clonar o projeto já compila com o push funcionando;
para enviar mensagens pelo console, o dono do projeto Firebase precisa adicionar os outros membros em
**Configurações do projeto > Usuários e permissões**.

### Como mandar a notificação de teste (critério de aceite)

1. No console do Firebase: menu **Executar > Messaging** (ou *Cloud Messaging*) > **Nova campanha > Notificações**.
2. Preencha título e texto (por exemplo, "Teste Nível RS").
3. Em **Segmentação**, escolha **Tópico** e digite `todos`.
4. (Opcional) Em **Outras opções > Dados personalizados**, adicione a chave `codigo` com o código de uma estação: ao tocar na notificação, abre os detalhes dela.
5. Clique em **Revisar > Publicar**. A notificação chega em alguns segundos.

Também dá para mandar só para um aparelho: o token aparece no **Logcat** do Android Studio filtrando pela tag
`WarningRS-Push`; cole-o em **Enviar mensagem de teste**.

Com o app aberto, a mensagem passa pelo app (`PushService`), que acrescenta o aviso de alerta indicativo.
Com o app fechado, o próprio Android mostra a notificação no canal "Alertas das estações".

### Limitações

- A Defesa Civil **não** oferece um serviço de disparo; o Firebase faz esse papel. Para alertas automáticos reais
  seria preciso um backend que leia a API e envie as mensagens aos tópicos, o que está fora do escopo do app.
- A verificação no aparelho pode atrasar por regras de bateria do Android.

## 9. Tratamento de falhas

| Situação | O que o app faz |
|---|---|
| Sem internet / API fora do ar | Mensagem "⚠ Sem conexão com o serviço"; se já havia dados, continua mostrando-os com o horário da última consulta |
| Resposta inválida ou erro GraphQL (HTTP 200 com `errors`) | Mensagem "Serviço indisponível" / "Erro ao ler a resposta" |
| Leitura com mais de 30 min | "⚠ Dados atrasados ou ausentes" |
| Estação em manutenção | "⚠ Estação em manutenção" (e não gera notificação) |
| Sensor não homologado | "⚠ Há sensor não homologado" |
| Valor ausente | "sem dado" (nunca vira zero) |
| Período sem registros no gráfico | "Sem registros no período" |
| Troca rápida de período no gráfico | Respostas antigas são descartadas |

## 10. Testes

**Testes unitários** (`app/src/test/.../TestesUnitarios.java`, 19 testes) — rodam no computador, sem emulador:

| Grupo | O que confere |
|---|---|
| Regras de alerta | cada limiar da tabela, valores logo abaixo do limiar, maior nível atingido, "sem leitura" não vira normal, todos os status do rio |
| Chuva de 72h | soma com horas faltando, aviso de cálculo parcial |
| Notificações | só notifica quando o nível **sobe**; "sem dados" nunca notifica |
| Datas | horário de Brasília, formatos de tela e da consulta, regra de atraso de 30 min, datas inválidas |
| Falhas da API | resposta GraphQL só com `errors` (ex.: `QUERY_NOT_ALLOWED`, limite de requisições), histórico com buracos, JSON com campos ausentes |
| Telas | textos de resumo, estado geral (chuva × rio), aviso de dado ausente |
| Busca e filtros | sem acento, maiúsculas, por código, região, tipo, favoritas, lista vazia |

Para rodar: botão direito em `TestesUnitarios` > **Run**, ou `./gradlew test`.

**Testes de navegação** (`app/src/androidTest/.../NavegacaoTest.java`, Espresso) — rodam no emulador ou no celular:

- a tela inicial mostra os botões e o estado do serviço de disparo;
- Estações abre com busca e filtros, aceita digitação e volta;
- Mapa abre e volta;
- Sobre abre com o texto explicativo e volta;
- abrir os detalhes de uma estação inexistente não fecha o app.

Não dependem da API, então passam mesmo sem internet. Para rodar: com o emulador aberto, botão direito em
`NavegacaoTest` > **Run**, ou `./gradlew connectedDebugAndroidTest`.

**Teste de integração** (`app/src/androidTest/.../IntegracaoApiTest.java`) — consulta a **API real** da Defesa Civil:

- a consulta `Tags_data` devolve estações, e pelo menos uma tem código, nome e data de leitura válida (critério de aceite);
- a consulta `Historic` é aceita e devolve o acumulado de 72h de uma estação que mede chuva.

Precisa de internet no aparelho; se a API estiver fora do ar, ele falha.

**Resultado da última execução** (emulador Pixel 7, Android 17, 29/11/2026): 19 unitários, 5 de navegação e 2 de integração, todos passando.

**Autenticação:** não se aplica, porque o app não tem login (seção 12).

**Compatibilidade:** `minSdk` 24 (Android 7.0) e `targetSdk` 37. Datas usam `SimpleDateFormat` (não `java.time`) para funcionar no Android 7.

## 11. Situação dos requisitos

| Código | Situação | Observação |
|---|---|---|
| HM-01 | ✅ | Tela inicial com as favoritas e contagem por nível |
| HM-02 | ✅ | Lista e mapa (OpenStreetMap) |
| HM-03 | ✅ | Mostra só as variáveis que a estação realmente envia |
| HM-04 | ✅ | Gráficos de chuva e nível por período, com unidade e horário (toque para ver cada ponto) |
| HM-05 | ✅ | Busca, região, tipo, período (no gráfico) e favoritas. A API não tem campo "município"; a busca procura no nome e no local da estação |
| HM-06 | ⚠️ Parcial | Limiares de chuva exibidos (tabela do enunciado). Para o rio, a API informa só a **situação**; as **cotas em metros não fazem parte das consultas permitidas** (confirmado na documentação da API) |
| HM-07 | ✅ | Recebe push do serviço de disparo (Firebase Cloud Messaging) por tópico de estação favorita, e também verifica as favoritas no próprio aparelho. Exige configurar o Firebase (seção 8). A Defesa Civil não fornece serviço de disparo |
| HM-08 | ⚠️ Fora do alcance | A API **não fornece** resultado de risco de alagamento e o enunciado exclui a modelagem de risco do app. A tela de detalhes informa isso; o app não calcula o risco por conta própria |
| HM-09 | ✅ | Data/hora da leitura e da consulta, avisos de atraso, manutenção e serviço indisponível |
| HM-10 | ⚠️ Aguarda validação | Tela "Sobre" com fonte, cálculo de cada indicador, limites, caráter não oficial, emergência e privacidade; falta a validação do responsável técnico |

**Critérios de aceite**

- Dados e atualização temporal de ao menos uma estação: ✅ (todas as estações da API)
- Mapa, gráficos e categorias coerentes com os parâmetros recebidos: ✅
- Recepção de notificação de teste: ✅ enviada pelo console do Firebase para o tópico `todos` (seção 8). O botão "Testar notificação" confere a notificação local sem depender do serviço

## 12. Decisões do projeto

O enunciado pede que estas decisões sejam definidas. As adotadas foram:

| Decisão | Escolha |
|---|---|
| Opção | 3 — Monitoramento hidrometeorológico |
| Tecnologia | Android nativo em Java |
| Versão mínima | Android 7.0 (API 24) |
| Perfis de usuário | Um único perfil público, sem login. A API é pública e não exige autenticação, por isso não há JWT |
| API | Rede Hidrometeorológica da Defesa Civil do RS (GraphQL) |
| Mapa | OpenStreetMap via osmdroid (não exige chave nem conta) |
| Serviço de disparo | Firebase Cloud Messaging (gratuito), com tópicos por estação |
| Identidade visual | Tema Material padrão; cores de alerta da tabela da seção 3 |
| Privacidade | Nenhum dado pessoal coletado; favoritos salvos só no aparelho (`SharedPreferences`) |
| Distribuição | APK para testes; sem publicação na Google Play |
| Homologação | Feita contra a API de produção, única disponibilizada; não houve ambiente de testes nem credenciais fornecidas |

## 13. Estrutura do código

```
app/src/main/java/com/example/warningrs/
├── MainActivity.java          tela inicial
├── api/
│   ├── DefesaCivilApi.java    interface Retrofit
│   ├── GraphQLRequest.java    corpo do POST
│   └── Repositorio.java       único ponto de acesso à API + cache
├── model/
│   ├── TagsDataResponse.java  resposta da consulta Tags_data
│   ├── HistoricoResponse.java resposta da consulta Historic
│   ├── NivelAlerta.java       regras de alerta
│   └── Chuva72h.java          resultado do cálculo de 72h
├── notificacao/
│   ├── AlertasWorker.java     verificação periódica (WorkManager)
│   ├── Notificacoes.java      criação das notificações
│   ├── Push.java              inscrição nos tópicos do Firebase
│   ├── RegraAlerta.java       quando notificar (testável sem Android)
│   └── PushService.java       recebe as mensagens do serviço de disparo
├── ui/                        telas, adapter da lista e gráfico
└── util/                      datas, favoritos e filtros
```

## Equipe

- Adolfo Augusto Ferrugem
- Artur Gabriel Frantz Henn
- Felipe Barbian Müller
