# EventIF — Sistema de Gestão de Eventos Acadêmicos

## 1. Nome do projeto e integrantes

**EventIF** — Sistema de Gestão de Eventos Acadêmicos.

| Integrante | Papel |
| --- | --- |
| João Fernandes | Desenvolvimento completo (modelagem, backend, telas, testes e empacotamento) |

Disciplina: Tópicos em Java para a Web — IFCE.

## 2. Objetivo do sistema

O EventIF centraliza a divulgação e a gestão de eventos acadêmicos (palestras,
minicursos e oficinas). O sistema atende quatro perfis:

- **Visitante** — consulta os eventos publicados, sem autenticação.
- **Participante** — cadastra-se, inscreve-se em atividades, acompanha suas
  inscrições, tem a presença registrada e emite o certificado.
- **Organizador** — cria e publica eventos, gerencia atividades e controla a
  presença dos inscritos.
- **Administrador** — gerencia categorias e concede/retira o perfil de
  organizador.

A aplicação é server-side, com páginas renderizadas por Thymeleaf; não há SPA nem
consumo de API por JavaScript.

## 3. Tecnologias utilizadas

| Camada | Tecnologia |
| --- | --- |
| Linguagem | Java 21 |
| Framework | Spring Boot 3.5.16 (Spring MVC) |
| Template engine | Thymeleaf + `thymeleaf-extras-springsecurity6` |
| Persistência | Spring Data JPA + Hibernate 6 |
| Segurança | Spring Security 6 (form login, BCrypt, CSRF) |
| Banco de produção/dev | PostgreSQL 16 |
| Banco de testes | H2 em memória |
| Build | Maven (wrapper `./mvnw` incluso) |
| Front-end | Bootstrap 5.3.3 (WebJar, sem CDN) + CSS próprio |
| Empacotamento | Docker (build multi-stage) + Docker Compose |

## 4. Pré-requisitos e versões

**Para executar com Docker (recomendado):**

- Docker Engine 24+ (testado com 29.9.2)
- Docker Compose v2+ (testado com v5.6.1)

Não é necessário instalar Java, Maven ou PostgreSQL na máquina.

**Para executar sem Docker:**

- JDK 21
- Maven 3.9+ (ou usar o wrapper `./mvnw`)
- PostgreSQL 16 (local ou em container) acessível na porta configurada

## 5. Como configurar as variáveis de ambiente

Todas as credenciais têm **valores padrão de desenvolvimento** embutidos, então o
projeto sobe sem nenhuma configuração extra. Para personalizar, crie o `.env`:

```bash
cp .env.example .env
```

O `.env` é lido **tanto pelo Spring Boot** (execução local) **quanto pelo Docker
Compose**, e **não é versionado** (está no `.gitignore`). Nenhuma senha real deve ser
gravada nele.

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `DB_NAME` | `eventif` | nome do banco criado pelo container |
| `DB_USERNAME` | `eventif` | usuário do banco |
| `DB_PASSWORD` | `eventif` | senha do banco |
| `DB_PORT` | `5433` | porta do host mapeada para o PostgreSQL |
| `DB_URL` | `jdbc:postgresql://localhost:5433/eventif` | URL usada **apenas na execução local**; no Docker a URL é montada automaticamente |
| `APP_PORT` | `8080` | porta do host mapeada para a aplicação |
| `EVENTIF_ADMIN_EMAIL` | `admin@eventif.local` | e-mail do administrador de demonstração |
| `EVENTIF_ADMIN_PASSWORD` | `admin1234` | senha do administrador de demonstração |
| `EVENTIF_ORGANIZADOR_EMAIL` | `organizador@eventif.local` | e-mail do organizador de demonstração |
| `EVENTIF_ORGANIZADOR_PASSWORD` | `organizador1234` | senha do organizador de demonstração |
| `EVENTIF_PARTICIPANTE_EMAIL` | `participante@eventif.local` | e-mail do participante de demonstração |
| `EVENTIF_PARTICIPANTE_PASSWORD` | `participante1234` | senha do participante de demonstração |

> A porta **5433** é usada no host para não conflitar com um PostgreSQL já instalado
> na 5432. Dentro da rede do Compose, a aplicação fala com o serviço `postgres` na
> porta interna 5432.

## 6. Como executar com Docker

```bash
docker compose up --build
```

O comando constrói a imagem da aplicação (build multi-stage com Maven + JRE 21) e
sobe os dois serviços:

1. `postgres` — PostgreSQL 16 com volume persistente e healthcheck (`pg_isready`);
2. `app` — Spring Boot, que **só inicia depois** que o banco fica saudável
   (`depends_on: condition: service_healthy`).

Aguarde a mensagem `Started EventifApplication` e o status `healthy`:

```bash
docker compose ps
```

Comandos úteis:

```bash
docker compose logs -f app     # acompanhar os logs da aplicação
docker compose down            # parar os containers (mantém os dados)
docker compose down -v         # parar e apagar o volume (zera o banco)
docker compose up --build -d   # subir em segundo plano
```

Na primeira execução o `DataInitializer` cria perfis, usuários de demonstração,
categorias, eventos e atividades. A carga é **idempotente**: reiniciar a aplicação
não duplica registros.

## 7. URL de acesso

- Aplicação: <http://localhost:8080>
- Login: <http://localhost:8080/login>
- Cadastro público: <http://localhost:8080/cadastro>

Se `APP_PORT` for alterado no `.env`, use a porta correspondente.

## 8. Como executar sem Docker

É necessário um PostgreSQL acessível. A forma mais simples é subir apenas o banco
pelo Compose:

```bash
docker compose up -d postgres
```

Depois:

```bash
./mvnw spring-boot:run
```

A aplicação usa `DB_URL` (padrão `jdbc:postgresql://localhost:5433/eventif`). Se o
banco estiver em outro host/porta, ajuste o `.env`.

Para compilar o jar e executá-lo manualmente:

```bash
./mvnw clean package
java -jar target/eventif-0.0.1-SNAPSHOT.jar
```

## 9. Usuários de teste e senhas de demonstração

Criados automaticamente na primeira execução (somente para desenvolvimento):

| Perfil | E-mail | Senha |
| --- | --- | --- |
| Administrador | `admin@eventif.local` | `admin1234` |
| Organizador | `organizador@eventif.local` | `organizador1234` |
| Participante | `participante@eventif.local` | `participante1234` |

> Essas credenciais podem ser trocadas pelas variáveis `EVENTIF_*` do `.env`.
> **Não use estas senhas em ambiente real.**

Também é possível criar um participante novo em `/cadastro`.

## 10. Principais pacotes e estrutura do projeto

```
src/main/java/br/edu/ifce/eventif/
├── config/       SecurityConfig, DataInitializer (carga inicial idempotente)
├── controller/   Home, Cadastro, Admin*, Organizador*, Participante*
├── service/      regras de negócio (Evento, Atividade, Inscricao, Usuario, Categoria)
├── repository/   interfaces Spring Data JPA
├── model/        entidades JPA (Usuario, Perfil, Categoria, Evento, Atividade, Inscricao)
├── dto/          formulários e objetos de tela (EventoForm, AtividadeForm, CertificadoDTO...)
├── enums/        StatusEvento, TipoAtividade
└── exception/    exceções de regra de negócio

src/main/resources/
├── templates/            páginas Thymeleaf (fragments, admin, organizador, participante)
├── static/css/           estilos próprios (inclui regras de impressão do certificado)
└── application.properties

src/test/java/...         testes unitários, de repositório, de segurança e de integração web
Dockerfile                build multi-stage (Maven -> JRE 21 Alpine)
docker-compose.yml        aplicação + PostgreSQL + healthchecks + volume
.env.example              modelo das variáveis de ambiente (o .env não é versionado)
```

Entidades e tabelas principais: `usuarios`, `perfis`, `usuarios_perfis`, `categorias`,
`eventos`, `atividades` e `inscricoes`. `Inscricao` é única por par
(usuário, atividade). As datas de início e fim do evento são persistidas como
`LocalDateTime` (data e hora), e os nomes dos perfis incluem o prefixo `ROLE_`
(`ROLE_ADMIN`, `ROLE_ORGANIZADOR`, `ROLE_PARTICIPANTE`). A carga inicial migra nomes
legados sem criar perfis duplicados.

## 11. Funcionalidades implementadas

### Área pública (visitante)

- Listagem apenas de eventos `PUBLICADO`, com paginação de 6 itens e filtro por
  categoria via formulário GET (sem JavaScript).
- Página de detalhes do evento com descrição, local, período, vagas restantes e
  atividades (com total de inscritos e saldo de vagas compartilhado do evento).
- Cadastro público de conta, que sempre cria um usuário com perfil `ROLE_PARTICIPANTE`.
- Login e logout; página dedicada de erro 403.

### Administrador (`ROLE_ADMIN`)

| Rota | Funcionalidade |
| --- | --- |
| `/admin` | painel com atalhos e totais |
| `/admin/categorias` | listar, criar, editar e excluir categorias |
| `/admin/usuarios` | listar usuários e conceder/retirar `ROLE_ORGANIZADOR` |

Categorias com eventos vinculados não podem ser excluídas. Nome, e-mail, senha e
situação das contas são somente leitura; `ROLE_ADMIN` não é removível e o
`ROLE_PARTICIPANTE` é mantido como perfil padrão.

### Organizador (`ROLE_ORGANIZADOR`)

| Rota | Funcionalidade |
| --- | --- |
| `/organizador/eventos` | listar os próprios eventos |
| `/organizador/eventos/novo` | criar evento (sempre nasce `RASCUNHO`) |
| `/organizador/eventos/{id}` | detalhes do evento |
| `/organizador/eventos/{id}/editar` | editar evento (enquanto não encerrado) |
| `/organizador/eventos/{id}/publicar` | publicar rascunho |
| `/organizador/eventos/{id}/encerrar` | encerrar evento publicado |
| `/organizador/eventos/{id}/excluir` | excluir evento em rascunho e sem atividades |
| `/organizador/eventos/{id}/atividades` | listar, criar, editar e excluir atividades |
| `/organizador/eventos/{id}/atividades/{a}/inscritos` | listar inscritos |
| `/organizador/eventos/{id}/atividades/{a}/presencas` | registrar presença em lote |

Ciclo de vida do evento: `RASCUNHO -> PUBLICADO -> ENCERRADO`. O organizador é
sempre obtido da sessão autenticada, nunca do formulário. Tentativas de acessar o
evento de outro organizador retornam HTTP 403. As atividades devem ocorrer dentro
do período do evento e só podem ser excluídas quando não há inscrições.

### Participante (`ROLE_PARTICIPANTE`)

| Rota | Funcionalidade |
| --- | --- |
| `GET /minhas-inscricoes` | listar inscrições com evento, atividade, data, horário e presença |
| `POST /minhas-inscricoes/atividades/{id}` | inscrever-se em uma atividade |
| `POST /minhas-inscricoes/{id}/cancelar` | cancelar a própria inscrição |
| `GET /minhas-inscricoes/certificados/{eventoId}` | emitir o certificado imprimível |

Regras aplicadas: inscrição apenas em evento publicado; sem duplicidade; respeito ao
total de vagas do evento; cancelamento somente antes do início da atividade e apenas
pelo próprio dono (HTTP 403 caso contrário). O certificado exige evento `ENCERRADO`
e presença em ao menos uma atividade; a carga horária é a soma das durações das
atividades frequentadas.

### Regras de negócio centrais

- Senhas armazenadas com BCrypt; nenhuma senha em texto puro no banco.
- Validação de formulários com Bean Validation no servidor.
- Propriedade de recursos verificada na camada de serviço em toda operação.
- Datas coerentes (fim nunca antes do início; atividade dentro do evento).

## 12. Extras implementados

- **Certificado imprimível** gerado a partir das inscrições, sem entidade JPA de
  certificado, com layout próprio e regras `@media print`.
- **Carga inicial idempotente** com credenciais configuráveis por ambiente.
- **Docker multi-stage** com imagem final apenas de JRE, execução como usuário
  não-root e cache de dependências Maven.
- **Healthchecks** de banco e aplicação + `depends_on: condition: service_healthy`
  evitando falha de conexão na subida.
- **Volume nomeado** garantindo persistência do PostgreSQL entre reinícios.
- **`.dockerignore`** impedindo que `.env`, `.git` e `target/` entrem na imagem.
- **Página de erro 403** amigável e mensagens de flash padronizadas.
- **Testes automatizados** em H2 (104 testes: unidade, repositórios, segurança e
  integração web com MockMvc).

## 13. Funcionalidades pendentes

Não há funcionalidade do escopo atual pendente de implementação. Limitações
conhecidas do escopo entregue:

- Sem envio de e-mail (confirmação de inscrição, recuperação de senha).
- Sem upload de imagens/banners dos eventos.
- Sem migrações versionadas de banco (o schema é criado por `ddl-auto=update`,
  adequado a este projeto didático).
- Lista do organizador sem paginação (volume pequeno de eventos por organizador).
- Autenticação apenas por formulário (sem login social ou API REST).

## 14. Vídeo explicativo

Link do vídeo: **a ser inserido após a gravação.**

> Este campo está reservado para o link do vídeo de demonstração. Nenhum link
> foi inventado; ele deve ser adicionado somente depois que o vídeo for gravado
> e publicado.

---

## Testes

```bash
./mvnw test
```

Os testes usam H2 em memória (`src/test/resources/application.properties`), portanto
não dependem de Docker nem do PostgreSQL. Resultado atual: **104 testes, 0 falhas**.

## Segurança

- Nenhuma senha real, token ou `.env` é versionado; apenas `.env.example`.
- Credenciais de demonstração existem somente para desenvolvimento.
- Rotas protegidas por perfil (`ROLE_ADMIN`, `ROLE_ORGANIZADOR`,
  `ROLE_PARTICIPANTE`) no `SecurityConfig`.
- CSRF habilitado por padrão no Spring Security (formulários enviam `_csrf`).
- Sessão invalidada no logout; cookie `JSESSIONID` removido.
- Container da aplicação roda como usuário `eventif`, sem privilégios de root.

As diretrizes permanentes do projeto estão em [AGENTS.md](AGENTS.md).
