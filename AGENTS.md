# AGENTS.md

Instruções permanentes para qualquer agente de código (OpenCode, Claude Code, Copilot, etc.)
que trabalhe neste repositório. Leia este arquivo antes de qualquer alteração.

---

## PROJETO

**EventIF** — Sistema de Gestão de Eventos Acadêmicos.

---

## TECNOLOGIAS OBRIGATÓRIAS

- Java 21
- Spring Boot 3.x
- Spring MVC
- Thymeleaf
- Spring Data JPA
- Hibernate
- Spring Security 6
- PostgreSQL
- Maven
- Docker

Não introduza bibliotecas, frameworks ou serviços fora desta lista sem aprovação explícita.
Em caso de conflito entre este arquivo e o estado atual do repositório, **este arquivo prevalece**
e a divergência deve ser reportada ao responsável.

---

## ARQUITETURA

| Camada | Responsabilidade |
| --- | --- |
| **Controller** | Recebe requisições e controla respostas. |
| **Service** | Concentra as regras de negócio. |
| **Repository** | Acesso e consultas ao banco. |
| **Model** | Entidades JPA. |
| **DTO** | Objetos de transferência e formulários. |
| **Config** | Configurações da aplicação e segurança. |
| **Enums** | Tipos e estados do sistema. |

Os pacotes devem ser criados dentro do pacote-base da aplicação, um por camada
(`controller`, `service`, `repository`, `model`, `dto`, `config`, `enums`).
As páginas Thymeleaf ficam em `src/main/resources/templates`.

---

## REGRAS DE DESENVOLVIMENTO

1. Não utilizar React, Angular ou arquitetura SPA.
2. Utilizar Thymeleaf para renderizar as páginas.
3. Não colocar regras de negócio nos Controllers.
4. Não realizar consultas ao banco diretamente nos Controllers.
5. Utilizar injeção de dependências por construtor.
6. Não utilizar Lombok; escrever explicitamente os métodos Java.
7. Utilizar Bean Validation.
8. Utilizar BCrypt para senhas.
9. Utilizar transações quando necessário.
10. Não duplicar código ou criar abstrações desnecessárias.
11. Não armazenar senhas reais ou segredos no Git.
12. Não alterar arquivos sem relação com a etapa solicitada.
13. Manter o código simples, organizado e compreensível para estudantes.
14. Documentar decisões importantes.
15. Executar testes e verificar compilação após cada etapa.

---

## MODELO OBRIGATÓRIO

- `Usuario`
- `Perfil`
- `Categoria`
- `Evento`
- `Atividade`
- `Inscricao`

---

## REQUISITOS

O sistema deverá atender aos 14 requisitos funcionais, às 7 regras de negócio e aos
7 requisitos de segurança especificados no trabalho.

O sistema atende quatro perfis: **visitante**, **participante**, **organizador** e
**administrador**.

---

## COMANDOS

```bash
./mvnw spring-boot:run     # executar a aplicação (PostgreSQL já no ar)
./mvnw test                # executar os testes (H2 em memória)
./mvnw clean package       # compilar e empacotar
docker compose up --build  # subir banco + aplicação (entrega)
docker compose up -d postgres  # subir apenas o banco para a execução local
docker compose down        # parar os containers (mantém o volume)
docker compose down -v     # parar e apagar o volume do banco
```

---

## DECISÕES REGISTRADAS

- **Pacote-base:** `br.edu.ifce.eventif`. O pacote `br.edu.if.eventif` é inválido em Java,
  pois `if` é palavra reservada e não pode ser usado como identificador de pacote.
- **Spring Boot:** 3.5.16 (última versão da linha 3.x), com Security 6 e starter `-web`.
- **Lombok:** ausente do projeto, conforme a regra 6.
- **Banco local:** PostgreSQL via `docker compose` na porta **5433** (a 5432 já é usada
  pelo PostgreSQL do sistema), com o banco `eventif`.
  As credenciais de desenvolvimento têm valores padrão e podem ser sobrescritas por
  variáveis de ambiente; nenhum segredo real é versionado.
- **Configuração local:** as variáveis ficam em `.env` (ignorado pelo Git), criado a
  partir de `.env.example`. O Spring Boot importa esse arquivo automaticamente.
- **Testes:** usam H2 em memória (`src/test/resources/application.properties`), portanto
  não dependem de Docker nem do PostgreSQL.
- **Bootstrap:** 5.3.3 via WebJar (`org.webjars:bootstrap`), servido localmente por
  `/webjars/bootstrap/5.3.3/**`; não há dependência de CDN. O JavaScript do Bootstrap
  é usado apenas em componentes visuais (ex.: fechar alertas), nunca para substituir
  o processamento do servidor.
- **Layout público:** `templates/fragments/layout.html` define o cabeçalho, a navbar,
  o rodapé e o layout recebido pelas páginas; `fragments/mensagens.html` concentra
  as mensagens de flash e os retornos de login/logout. As páginas públicas são
  `index`, `eventos/detalhe`, `login` e `cadastro`.
- **Listagem pública:** apenas eventos com status `PUBLICADO` são exibidos, em páginas
  de 6 itens ordenadas por data de início, com filtro opcional por categoria via
  formulário GET (sem JavaScript). As rotas são `/` e `/eventos`.
- **Detalhes do evento:** a página mostra as atividades com o total de inscritos e o
  saldo de vagas do evento. Como a capacidade é compartilhada por todas as atividades
  (RN05), o saldo é calculado sobre as inscrições do evento, não por atividade.
- **Cadastro público:** toda conta criada em `/cadastro` recebe automaticamente o
  perfil `PARTICIPANTE`; a senha é armazenada como hash BCrypt. A duplicidade de
  e-mail é exibida como erro do campo, e o sucesso é comunicado por flash attribute.
- **Área administrativa:** `/admin` e `/admin/**` exigem `ROLE_ADMIN`. O administrador
  gerencia categorias (criar, editar e excluir, com bloqueio de exclusão de categoria
  que possui eventos) e consulta usuários, concedendo ou retirando apenas
  `ORGANIZADOR`. Nome, e-mail, senha e situação das contas não são editáveis nessa
  área. `ADMIN` e `PARTICIPANTE` não são removidos pela interface; se a conta ficaria
  sem perfil ao retirar `ORGANIZADOR`, o `PARTICIPANTE` é readicionado. A coleção de
  perfis é um `Set`, e a concessão repetida é recusada para não duplicar vínculos.
- **Área do organizador:** `/organizador/eventos` e `/organizador/eventos/**` exigem
  `ROLE_ORGANIZADOR`. O organizador autenticado é obtido pelo e-mail da sessão e nunca
  por campo do formulário. O `EventoService` centraliza a criação (sempre em
  `RASCUNHO`), a edição, a exclusão (somente rascunho sem atividades) e as transições
  `RASCUNHO -> PUBLICADO -> ENCERRADO`. A propriedade do evento é verificada em toda
  operação, inclusive ao detalhar e editar; tentativas sobre evento de outro
  organizador lançam `AcessoNegadoException`, respondida como HTTP 403.
- **Atividades e presença:** `/organizador/eventos/{eventoId}/atividades` e
  `/organizador/eventos/{eventoId}/atividades/**` exigem `ROLE_ORGANIZADOR` e
  verificam a propriedade do evento em toda operação, inclusive na listagem de
  inscritos e no registro de presença. O evento da URL é a fonte da verdade, então
  um `eventoId` forjado no formulário não vincula a atividade a outro evento. A
  `AtividadeService` aplica a RN02 (fim posterior ao início e horários dentro do
  período do evento) e só permite excluir atividade sem inscrições. O
  `InscricaoService` atualiza o campo `presente` das inscrições da atividade em
  lote e recusa identificadores que não pertençam a ela, protegendo inscrições de
  eventos alheios.
- **Área do participante:** `/minhas-inscricoes` e `/minhas-inscricoes/**` exigem
  `ROLE_PARTICIPANTE`. O participante é obtido exclusivamente do e-mail da sessão;
  nenhum `usuarioId` de formulário define o proprietário da inscrição. O
  `InscricaoService` centraliza inscrição, cancelamento e consulta, aplicando RN03
  (evento publicado), RN04 (sem duplicidade), RN05 (vagas do evento) e RN06
  (cancelamento só antes do início). A listagem usa apenas as inscrições do
  usuário autenticado e o cancelamento de inscrição alheia responde HTTP 403. A
  página pública de detalhes do evento exibe o botão de inscrição somente para
  participantes autenticados, e a tela Minhas Inscrições exibe evento, atividade,
  data, horário e presença, oferecendo o cancelamento apenas quando permitido.
- **Certificados (RF14):** a rota
  `GET /minhas-inscricoes/certificados/{eventoId}` emite o certificado do próprio
  participante autenticado, sem entidade JPA `Certificado`. O `InscricaoService`
  lê usuário, evento, atividades e inscrições, exige evento `ENCERRADO` e presença
  em ao menos uma atividade. A carga horária é a soma das durações das atividades
  frequentadas (`fim - início`), pois `Atividade` não possui carga horária; o
  `Evento.cargaHoraria` não é usado no certificado. A página Thymeleaf
  `participante/certificado.html` é standalone, tem botão "Imprimir certificado" e
  usa `@media print` em `eventif.css` para ocultar menus, botões e ações. A tela
  Minhas Inscrições mostra o atalho de emissão apenas quando evento e presença
  liberam o certificado.
- **Entrega em Docker:** `Dockerfile` multi-stage (build com
  `maven:3.9-eclipse-temurin-21`, runtime com `eclipse-temurin:21-jre-alpine`),
  executando como usuário `eventif` (não-root) e com `curl` para o healthcheck. O
  `docker-compose.yml` sobe `postgres` (16-alpine, volume nomeado `postgres-data`,
  healthcheck `pg_isready`) e `app`, que depende de `condition: service_healthy`.
  Dentro da rede o banco é `postgres:5432`; no host a porta é `${DB_PORT:-5433}`. O
  `.env` (não versionado) alimenta ambos os serviços e o Spring Boot local; o
  `.dockerignore` exclui `.env`, `.git`, `target` e `src/test` do contexto de build.
  Os testes não fazem parte da imagem: rodam com `./mvnw test` sobre H2.

## MODELO DE DADOS

- **Datas:** `Evento.dataInicio`/`dataFim`, `Atividade.inicio`/`fim` e
  `Inscricao.dataHora` são `LocalDateTime`. O período do evento é validado com data e
  horário, e a atividade deve estar inteiramente contida nele.
- **Perfis:** os nomes persistidos são `ROLE_ADMIN`, `ROLE_ORGANIZADOR` e
  `ROLE_PARTICIPANTE`. O `UsuarioDetailsService` usa o nome persistido como authority,
  sem acrescentar outro prefixo `ROLE_`. A carga inicial migra nomes legados
  (`ADMIN`, `ORGANIZADOR`, `PARTICIPANTE`) sem criar perfis duplicados.
- **Lados proprietários:** `Usuario` é dono de `usuarios_perfis`; `Evento` é dono de
  `categoria_id` e `organizador_id`; `Atividade` é dono de `evento_id`; `Inscricao` é dona
  de `usuario_id` e `atividade_id`. As coleções `@OneToMany` usam `mappedBy`.
- **Carregamento:** associações `@ManyToOne` são `LAZY` e não há `cascade`/`orphanRemoval`;
  remoções e carregamentos são responsabilidade da camada de serviço.
- **Unicidade:** `usuarios.email`, `perfis.nome`, `categorias.nome`, a combinação
  `inscricoes(usuario_id, atividade_id)` e a combinação
  `usuarios_perfis(usuario_id, perfil_id)`.
- **equals/hashCode/toString:** baseados no `id` (hashCode constante por classe) e sem
  navegar por associações, evitando recursão entre entidades.

