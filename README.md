<div align="center">

# Voxen API

### *Ouça o que suas reuniões têm a dizer.*

Backend principal do Voxen: autenticação, regras de negócio, motor de scores e ponte entre o front-end e os serviços de IA e voz.

![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-pgvector-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Railway-2496ED?logo=docker&logoColor=white)
![License](https://img.shields.io/badge/Licen%C3%A7a-Apache_2.0-2E2A6B)

</div>

---

## Sumário

1. [Sobre](#-sobre)
2. [Responsabilidades](#-responsabilidades)
3. [Arquitetura](#-arquitetura)
4. [Estrutura do projeto](#-estrutura-do-projeto)
5. [Pré-requisitos](#-pré-requisitos)
6. [Configuração](#-configuração)
7. [Executando](#-executando)
8. [Autenticação](#-autenticação)
9. [Endpoints](#-endpoints)
10. [Chat por voz (WebSocket)](#-chat-por-voz-websocket)
11. [Deploy](#-deploy)
12. [Equipe](#-equipe)
13. [Licença](#-licença)

---

## 🎙️ Sobre

A **Voxen API** é o serviço em **Java + Spring Boot** que o front-end consome. Ela é dona do CRUD, da autenticação, do cálculo dos scores e das conversas. Tudo que envolve IA generativa ou áudio é delegado a dois serviços Python internos, e o front-end nunca fala com eles diretamente.

---

## 🧭 Responsabilidades

| | Área | O que a API faz |
|---|---|---|
| 🔐 | **Usuários e acesso** | Cadastro, login com JWT, redefinição de senha, perfis `SALESPERSON`, `MANAGER` e `DIRECTOR`. |
| 🏢 | **Multi-tenant** | O tenant do usuário vai no token e isola os dados por organização. |
| 👥 | **Clientes e squads** | CRUD de clientes, consulta de squads e endereços (com consulta de CEP via ViaCEP). |
| 📅 | **Reuniões** | Cadastro, upload de áudio, análise por IA, estágio da reunião (concluir, cancelar), stakeholders e insights. |
| 📊 | **Motor de scores** | Score **Estratégico** (cliente) e score de **Desempenho** (vendedor), calculados por regras determinísticas a partir da análise da IA e do histórico. |
| 🔮 | **Previsões** | Leitura prospectiva de uma reunião futura e da trajetória de um cliente. |
| 💬 | **Chat** | Sessões, mensagens e títulos automáticos, por texto. |
| 🔊 | **Chat por voz** | WebSocket em tempo real que orquestra o serviço de voz. |
| ✉️ | **E-mails** | Notificações transacionais em HTML. |

---

## 🧩 Arquitetura

```mermaid
flowchart LR
    F["👤 Front-end<br/>Next.js"]

    subgraph API["Voxen API · Java + Spring Boot"]
        direction TB
        REST["REST + JWT"]
        SCORE["Score Engine"]
        WS["WebSocket<br/>/v1/chat/voice"]
        HOOK["Webhook<br/>/webhook/meeting"]
    end

    PROC["🧠 Processing<br/>Python · Gemini + RAG"]
    VOICER["🔊 Voicer<br/>Python · Whisper + TTS"]
    DB[("🗄️ PostgreSQL<br/>+ pgvector")]

    F -- "HTTPS" --> REST
    F <-- "áudio e eventos" --> WS
    REST --- SCORE
    REST -- "análises e chat<br/>chave compartilhada" --> PROC
    WS -- "HTTP + SSE" --> VOICER
    REST -- "áudio da reunião" --> VOICER
    VOICER -. "transcrição" .-> HOOK
    REST --> DB
    PROC --> DB
```

| Integração | Direção | Como |
|---|---|---|
| **Processing** (IA) | API → Processing | HTTP, autenticado por chave compartilhada (`PY_SECRET_KEY`). |
| **Voicer** (voz) | API → Voicer | HTTP e SSE, autenticado pelo header `X-VOICER-KEY` (`VOICER_SECRET_KEY`). |
| **Webhook de reunião** | Voicer → API | `POST /webhook/meeting`, validado por chave compartilhada (`VC_WEBHOOK_KEY`). |
| **Banco** | API → PostgreSQL | JPA/Hibernate com pool pequeno (Supabase). O schema é aplicado à mão. |
| **E-mail** | API → SMTP | Provedor Maileroo, ativado por `SEND_EMAIL`. |

---

## 🗂️ Estrutura do projeto

```text
src/main/java/com/api/tca
├── common/            Clientes dos serviços externos (AI, Voicer), segurança,
│                      exceções globais, healthcheck e utilitários
├── config/            Segurança (JWT, handshake do WebSocket), clients HTTP,
│                      WebSocket e Swagger
└── domain/
    ├── user/          Autenticação, usuários e perfis
    ├── client/        Clientes
    ├── meeting/       Reuniões, análises, scores e webhook
    ├── chat/          Sessões, mensagens e chat por voz
    ├── squad/         Squads
    ├── address/       Endereços e consulta de CEP
    ├── transcript/    Transcrições
    └── email/         Envio e templates de e-mail
```

Cada domínio segue a mesma divisão: `controller`, `service`, `repository`, `entity`, `dto` e `exception`.

---

## ✅ Pré-requisitos

- **JDK 25** (o projeto compila para a versão 25)
- **PostgreSQL 16+** com a extensão **pgvector**. Pode ser o Supabase.
- Os serviços **Processing** e **Voicer** no ar, para as funções de IA e voz
- Docker, se for rodar por container

> O projeto usa recursos do Java 22 em diante, como variáveis sem nome em `switch`. Por isso ele **não compila em Java 21**.

---

## ⚙️ Configuração

A aplicação lê as variáveis de um arquivo `.env` na raiz (ou do ambiente do servidor). **Nunca versione o `.env`.**

| Variável | Para que serve |
|---|---|
| `SP_HOST` | URL JDBC do PostgreSQL |
| `SP_USERNAME` | Usuário do banco |
| `SP_PASSWORD` | Senha do banco |
| `JWT_SECRET_KEY` | Segredo usado para assinar os tokens JWT |
| `SEND_EMAIL` | `true` ou `false`. Em desenvolvimento, prefira `false`. |
| `SMTP_HOST` | Servidor SMTP (só se `SEND_EMAIL=true`) |
| `SMTP_PASSWORD` | Senha SMTP (só se `SEND_EMAIL=true`) |
| `SMTP_SENDING_KEY` | Chave de envio do provedor (só se `SEND_EMAIL=true`) |
| `PY_HOST_URL` | URL base do serviço **Processing** |
| `PY_SECRET_KEY` | Chave compartilhada com o Processing |
| `VOICER_HOST_URL` | URL base do serviço **Voicer** |
| `VOICER_SECRET_KEY` | Chave enviada ao Voicer no header `X-VOICER-KEY` |
| `VC_WEBHOOK_KEY` | Chave que o Voicer usa para autenticar o webhook de reunião |

Exemplo de `.env` (valores fictícios):

```bash
SP_HOST=jdbc:postgresql://<host-do-pooler>:5432/postgres?sslmode=require
SP_USERNAME=<usuario>
SP_PASSWORD=<senha>
JWT_SECRET_KEY=<sua-chave-secreta>
SEND_EMAIL=false
PY_HOST_URL=http://localhost:8000
PY_SECRET_KEY=<chave-compartilhada>
VOICER_HOST_URL=http://localhost:8001
VOICER_SECRET_KEY=<chave-compartilhada>
VC_WEBHOOK_KEY=<chave-compartilhada>
```

Pontos de atenção:
- A aplicação roda com `ddl-auto=validate`: ela **não cria tabelas**. O schema do banco precisa estar aplicado antes de subir (scripts no repositório `tca-database`).
- Com o Supabase, use a connection string do **Session pooler** (porta 5432, usuário no formato `postgres.<ref>`).
- As chaves de `PY_SECRET_KEY`, `VOICER_SECRET_KEY` e `VC_WEBHOOK_KEY` precisam ser as **mesmas** configuradas nos respectivos serviços Python.

---

## ▶️ Executando

### Local

```bash
./mvnw spring-boot:run
```

No Windows, use `mvnw.cmd spring-boot:run`. A API sobe em `http://localhost:7057`.

### Docker

```bash
docker build -t voxen-api .
docker run --env-file .env -p 8080:8080 voxen-api
```

O container escuta na porta definida pela variável `PORT` (padrão `8080`), e fica em `http://localhost:8080`.

### Verificando

| URL | O que mostra |
|---|---|
| `GET /health` | A API está de pé |
| `GET /health/ai` | O serviço de IA responde |
| `GET /health/all` | Estado geral das dependências |
| `/swagger-ui.html` | Documentação interativa dos endpoints |

---

## 🔑 Autenticação

O login devolve um **JWT**, e todas as rotas protegidas exigem esse token.

```http
POST /auth
Content-Type: application/json

{ "email": "seu@email.com", "password": "sua-senha" }
```

A resposta traz o token em `content.token`:

```http
Authorization: Bearer <token>
```

**Rotas públicas:** `POST /auth`, `POST /user/forgot-password`, `GET /address/viacep/{cep}`, `/health/**`, a documentação do Swagger e o `POST /webhook/meeting` (protegido por chave). O `/v1/chat/voice` também não passa pelo filtro padrão: o token vai no subprotocolo do WebSocket, como descrito mais abaixo.

---

## 📡 Endpoints

> O Swagger (`/swagger-ui.html`) é a referência completa de parâmetros e respostas. A tabela abaixo é um mapa rápido das rotas.

### Usuários e autenticação

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/auth` | Login |
| `POST` | `/user` | Criar usuário |
| `GET` | `/user` · `/user/{id}` | Listar e consultar |
| `PATCH` | `/user/{id}` | Atualizar |
| `DELETE` | `/user/{id}` | Remover |
| `POST` | `/user/forgot-password` | Solicitar redefinição de senha |
| `PATCH` | `/user/{id}/reset-password` | Redefinir senha |

### Clientes

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/client` · `/client/{id}` | Listar e consultar |
| `POST` | `/client` | Criar |
| `PATCH` | `/client/{id}` | Atualizar |
| `DELETE` | `/client/{id}` | Remover |
| `POST` | `/client/predict` | Previsão de trajetória do cliente |

### Reuniões

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/meeting` · `/meeting/{id}` · `/meeting/minimal` | Listar e consultar |
| `POST` | `/meeting` | Criar |
| `POST` | `/meeting/live` | Enviar áudio da reunião (multipart) |
| `POST` | `/meeting/new-analyse` | Nova análise |
| `PUT` | `/meeting/{id}/analyse` | Reanalisar |
| `PATCH` | `/meeting/{id}` | Atualizar |
| `PATCH` | `/meeting/{id}/complete` · `/meeting/{id}/cancel` | Concluir ou cancelar |
| `DELETE` | `/meeting/{id}` | Remover |
| `GET` | `/meeting/user/{id}` · `/meeting/client/{id}` | Reuniões por usuário ou cliente |
| `GET` | `/meeting/user/{id}/insight` · `/meeting/client/{id}/insight` | Insights |
| `POST` / `DELETE` | `/meeting/{id}/stakeholder` | Adicionar ou remover stakeholder |
| `POST` | `/meeting/predict` | Previsão de reunião futura |
| `POST` | `/meeting/{id}/score` | Calcular scores |
| `POST` | `/webhook/meeting` | **Interno.** Recebe a transcrição enviada pelo Voicer |

### Chat

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/chat` | Iniciar uma conversa |
| `POST` | `/chat/{id}/message` | Enviar mensagem |
| `GET` | `/chat/user/{id}` | Sessões do usuário |
| `GET` | `/chat/{sessionId}/messages` | Mensagens da sessão |
| `PATCH` | `/chat/{sessionId}/title` | Renomear |
| `DELETE` | `/chat/{sessionId}` | Remover |

### Apoio

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/squad` | Squads |
| `GET` | `/address` · `/address/{id}` | Endereços |
| `GET` | `/address/viacep/{cep}` | Consulta de CEP |
| `POST` | `/address` | Cadastrar endereço |

---

## 🔊 Chat por voz (WebSocket)

```text
ws://localhost:7057/v1/chat/voice?speaker=SERENA&sessionId=<opcional>
```

- **Token:** vai no subprotocolo `Sec-WebSocket-Protocol: bearer, <token>`.
- **Origem permitida:** `http://localhost:3000` (ajuste para o domínio do front em produção).
- **Vozes:** `SERENA` (feminina) e `RYAN` (masculina).
- **`sessionId`:** opcional. Sem ele, cria uma nova conversa. Com ele, continua a conversa.
- **Envio:** cada fala é uma mensagem **binária** com o áudio (WebM/Opus).
- **Uma fala por vez:** enquanto uma resposta está em andamento, uma nova fala recebe `error`.

Os eventos chegam como JSON no formato `{ "type": "...", "data": { ... } }`:

| `type` | Quando chega | Conteúdo |
|---|---|---|
| `session` | Primeiro evento | `sessionId` da conversa |
| `user` | Após a transcrição | O que o usuário disse |
| `text` | Durante a resposta | Trechos de texto |
| `audio` | Durante a resposta | PCM 16 bits, 24 kHz, mono, em base64 |
| `title` | Primeira fala da sessão | Título gerado |
| `done` | Final da resposta | Identificador da interação |
| `error` | A qualquer momento | Mensagem de erro |

---

## 🚀 Deploy

O deploy de referência é no **Railway**, com a imagem construída pelo `Dockerfile`:

- **Build:** JDK 25 (`./mvnw clean package -DskipTests`).
- **Runtime:** JRE 25. As versões dos dois estágios precisam ser **iguais**.
- **Porta:** lida da variável `PORT`.
- **Variáveis:** configure as mesmas da seção [Configuração](#-configuração) no painel do serviço.
- **Memória:** `JAVA_OPTS` vem com `-Xmx350m -Xss256k`. Ajuste conforme o plano.

---

## 📄 Licença

Distribuído sob a licença **Apache 2.0**. Consulte o arquivo [`LICENSE`](./LICENSE) para o texto completo.

<div align="center">

**Voxen API** · *Ouça o que suas reuniões têm a dizer.*

</div>