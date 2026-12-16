# Sistema de Chamados do IFRN — API REST (v2)

API REST para abrir, atender e acompanhar chamados de suporte do IFRN (projetor quebrado, Wi-Fi caído etc.).
Projeto da disciplina **Desenvolvimento de Sistemas Corporativos (DSC) — 2026.2**.

| Item | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 3.4 (Web, Data JPA, Validation, Security) |
| Banco | PostgreSQL 16 |
| DTO ↔ Entidade | MapStruct 1.6 |
| Autenticação | JWT (jjwt 0.12, HMAC-SHA256) + BCrypt |
| Entrega | Docker + Docker Compose |

---

## 1. Como subir o projeto

Pré-requisito: **somente o Docker** (com Docker Compose). Não é preciso ter Java nem Maven instalados.

```bash
git clone <url-do-repositorio>
cd sistema-chamados
docker compose up --build
```

- A API fica em **http://localhost:8080**.
- O PostgreSQL fica exposto em `localhost:5433` (usuário/senha/banco: `chamados`), só para inspeção com DBeaver/pgAdmin.
- O `Dockerfile` é *multi-stage*: a 1ª etapa compila com Maven (é aqui que o MapStruct gera os mappers) e a 2ª roda apenas o `.jar` numa imagem com JRE.
- O serviço `api` só inicia depois que o `db` está saudável (`depends_on` + `healthcheck`).

Para parar: `docker compose down` (os dados ficam no volume `pgdata`). Para zerar o banco: `docker compose down -v`.

### Variáveis de ambiente (definidas no `docker-compose.yml`)

| Variável | Para quê |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexão com o PostgreSQL |
| `JWT_SECRET` | Chave de assinatura do token (mín. 32 caracteres) |
| `JWT_EXPIRATION` | Validade do token em ms (`7200000` = 2 horas) |
| `ADMIN_EMAIL`, `ADMIN_SENHA` | Credenciais do ADMIN criado pelo seed |

Nenhum segredo está no código: o `application.yml` só referencia essas variáveis (`${JWT_SECRET}` etc.).

## 2. Credenciais do ADMIN (seed)

Ao subir, o `DataSeeder` (um `CommandLineRunner`) cria o administrador se ele ainda não existir:

| Email | Senha |
|---|---|
| `admin@ifrn.edu.br` | `admin123` |

Solicitantes se cadastram sozinhos em `POST /auth/registrar`. Técnicos são cadastrados pelo ADMIN em `POST /tecnicos`.

---

## 3. Modelo de domínio

```
Setor 1 ──── N Categoria 1 ──── N Chamado N ──── 1 Usuario (solicitante)
  │                                 │  N
  │ 1                               │  └──────── 0..1 Usuario (técnico)
  └──── N Usuario (técnico)         │ 1
                                    └──── N Interacao N ──── 1 Usuario (autor)
```

| Entidade | Atributos | Relacionamentos |
|---|---|---|
| **Setor** | id, nome, sigla (única) | tem várias categorias e vários técnicos |
| **Categoria** | id, nome, descricao | pertence a um setor |
| **Usuario** | id, nome, email (único, login), senha (BCrypt), matricula, tipo (`ADMIN`, `SOLICITANTE`, `TECNICO`), **ativo** | técnico pertence a um setor |
| **Chamado** | id, titulo, descricao, local, prioridade, status, dataAbertura, dataFechamento, solucao | tem um solicitante, uma categoria e, opcionalmente, um técnico |
| **Interacao** | id, texto, dataHora | pertence a um chamado e tem um autor |

Atributo extra: `Usuario.ativo` — permite **desativar** um técnico (exclusão lógica) sem apagar o histórico dos chamados que ele atendeu. Usuário desativado não consegue logar nem usar um token antigo.

Todos os `@ManyToOne` são `LAZY`. As consultas que precisam dos relacionamentos usam `@EntityGraph` para buscar tudo num único `SELECT` com `JOIN` (evita o problema N+1).

## 4. Regras de negócio

**Status do chamado:** `ABERTO` → `EM_ATENDIMENTO` → `RESOLVIDO` (sem pular etapas nem voltar).
**Prioridade:** `BAIXA`, `MEDIA`, `ALTA`.

1. **O setor do chamado é o setor da sua categoria.** Não existe `setorId` no chamado; ele é derivado de `chamado.categoria.setor`.
2. **Registro público sempre cria SOLICITANTE.** O cliente não escolhe o perfil.
3. **Abrir chamado** (SOLICITANTE): o solicitante é o usuário do token (não vem no JSON); status inicial `ABERTO`; `dataAbertura` = agora.
4. **Listar chamados** depende do perfil: ADMIN vê todos; SOLICITANTE só os próprios; TECNICO só os do seu setor.
5. **Consultar chamado / histórico:** SOLICITANTE só se for o dono (senão **403**); TECNICO só se for do seu setor (senão **403**); ADMIN qualquer um.
6. **Assumir** (TECNICO): só chamado `ABERTO` (senão **409**) e do seu setor (senão **403**). Vira `EM_ATENDIMENTO` e o técnico do token passa a ser o responsável.
7. **Encerrar** (TECNICO): só chamado `EM_ATENDIMENTO` (senão **409**), do seu setor (senão **403**) e somente pelo técnico que o assumiu (senão **403**). Exige `solucao`; vira `RESOLVIDO` e grava `dataFechamento`.
8. **Interação** (SOLICITANTE dono ou TECNICO do setor): não é permitida em chamado `RESOLVIDO` (**409**). Autor e data/hora são definidos pelo servidor.
9. **Setor:** sigla única (sem diferenciar maiúsculas; é salva em maiúsculas). Não pode ser excluído se tiver categorias ou técnicos (**409**).
10. **Categoria:** não pode ser excluída se tiver chamados (**409**).
11. **Técnico:** email único; sempre vinculado a um setor; "desativar" = `ativo=false` (não apaga).
12. **A senha nunca aparece em nenhuma resposta** (nenhum DTO de resposta tem o campo `senha`).

## 5. Endpoints

Todas as rotas, exceto as de `/auth`, exigem o cabeçalho `Authorization: Bearer <token>`.

### Autenticação (públicas)

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| POST | `/auth/registrar` | público | Cria um usuário **SOLICITANTE** |
| POST | `/auth/login` | público | Recebe email e senha, devolve o token JWT |

### Setores

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| GET | `/setores` | qualquer autenticado | Lista setores |
| GET | `/setores/{id}` | qualquer autenticado | Busca setor |
| POST | `/setores` | ADMIN | Cria setor |
| PUT | `/setores/{id}` | ADMIN | Atualiza setor |
| DELETE | `/setores/{id}` | ADMIN | Exclui setor (se não tiver vínculos) |

### Categorias

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| GET | `/categorias` | qualquer autenticado | Lista categorias (com setor) |
| GET | `/categorias/{id}` | qualquer autenticado | Busca categoria |
| POST | `/categorias` | ADMIN | Cria categoria vinculada a um setor |
| PUT | `/categorias/{id}` | ADMIN | Atualiza categoria |
| DELETE | `/categorias/{id}` | ADMIN | Exclui categoria (se não tiver chamados) |

### Técnicos

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| GET | `/tecnicos` | ADMIN | Lista técnicos |
| GET | `/tecnicos/{id}` | ADMIN | Busca técnico |
| POST | `/tecnicos` | ADMIN | Cadastra técnico vinculado a um setor |
| PATCH | `/tecnicos/{id}` | ADMIN | Edita técnico (atualização parcial) |
| PATCH | `/tecnicos/{id}/desativar` | ADMIN | Desativa técnico |

### Chamados e interações

| Método | Rota | Perfil | Descrição |
|---|---|---|---|
| POST | `/chamados` | SOLICITANTE | Abre chamado |
| GET | `/chamados` | ADMIN / SOLICITANTE / TECNICO | ADMIN: todos · SOLICITANTE: os próprios · TECNICO: os do seu setor |
| GET | `/chamados/{id}` | ADMIN / SOLICITANTE (dono) / TECNICO (setor) | Consulta chamado |
| PATCH | `/chamados/{id}/assumir` | TECNICO (setor) | `ABERTO` → `EM_ATENDIMENTO` |
| PATCH | `/chamados/{id}/encerrar` | TECNICO (responsável) | `EM_ATENDIMENTO` → `RESOLVIDO` (body: `solucao`) |
| POST | `/chamados/{id}/interacoes` | SOLICITANTE (dono) / TECNICO (setor) | Adiciona interação ao histórico |
| GET | `/chamados/{id}/interacoes` | ADMIN / SOLICITANTE (dono) / TECNICO (setor) | Histórico do chamado |

### Onde cada regra de acesso está

| Mecanismo | Onde | Exemplo |
|---|---|---|
| Regra por URL | `config/SecurityConfig.java` | `/tecnicos/**` → `hasRole("ADMIN")`; `POST /chamados` → `hasRole("SOLICITANTE")` |
| Segurança de método | `controller/ChamadoController.java` | `@PreAuthorize("hasRole('TECNICO')")` em assumir/encerrar |
| Dono do recurso | `service/ChamadoService.verificarAcesso` | solicitante vendo chamado de outro → 403 |
| Setor do técnico | `service/ChamadoService.verificarMesmoSetor` | técnico de outro setor assumindo → 403 |

## 6. Exemplo do fluxo de login

**1. Login**

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "admin@ifrn.edu.br", "senha": "admin123"}'
```

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbkBpZnJuLmVkdS5iciIsInBlcmZpbCI6IkFETUlOIi...",
  "tipo": "Bearer",
  "expiraEmMs": 7200000,
  "usuario": { "id": 1, "nome": "Administrador", "email": "admin@ifrn.edu.br", "matricula": null,
               "tipo": "ADMIN", "setorId": null, "setorNome": null, "ativo": true }
}
```

O *payload* do token (parte do meio, em Base64) contém:

```json
{ "sub": "admin@ifrn.edu.br", "perfil": "ADMIN", "nome": "Administrador", "iat": 1797271434, "exp": 1797278634 }
```

**2. Usar o token nas próximas requisições**

```bash
curl http://localhost:8080/chamados -H "Authorization: Bearer eyJhbGciOiJIUzI1NiJ9..."
```

**3. O que acontece por dentro**

1. `AuthService.login` chama o `AuthenticationManager`, que usa o `UsuarioDetailsService` (busca pelo email) e o `BCryptPasswordEncoder` (compara a senha).
2. Se estiver correto, o `JwtService` gera o token assinado com `JWT_SECRET`.
3. Em cada requisição seguinte, o `JwtAuthenticationFilter` lê o cabeçalho, valida assinatura e expiração, carrega o usuário pelo email (`sub`) e coloca no `SecurityContext`.
4. O `SecurityFilterChain` aplica as regras por URL; o `@PreAuthorize` e os services aplicam o restante.

### Fluxo completo da demonstração

`login ADMIN` → cria setor, categoria e técnico → `registrar` solicitante → `login` → `abrir chamado` → `login técnico` → `assumir` → `interação` → `encerrar` → caso de acesso negado (401/403).

## 7. Formato dos erros

Todos os erros (inclusive 401 e 403) seguem o mesmo JSON:

```json
{
  "timestamp": "2026-12-14T18:03:54.35",
  "status": 403,
  "erro": "Forbidden",
  "mensagem": "Você só pode acessar os seus próprios chamados",
  "caminho": "/chamados/1"
}
```

Em erros de validação (400) aparece também `campos`:

```json
{ "status": 400, "erro": "Bad Request", "mensagem": "Dados inválidos",
  "campos": { "titulo": "não deve estar em branco", "categoriaId": "não deve ser nulo" } }
```

| Status | Quando |
|---|---|
| 400 | Bean Validation falhou, JSON malformado ou enum inválido |
| 401 | Sem token, token inválido/expirado, login errado, usuário desativado |
| 403 | Autenticado, mas sem permissão (perfil, dono do recurso ou setor) |
| 404 | Recurso ou rota inexistente |
| 409 | Regra de negócio violada (transição de status inválida, sigla/email duplicados, exclusão com vínculos) |

Quem gera cada um: `GlobalExceptionHandler` (`@RestControllerAdvice`) para exceções lançadas nos controllers/services; `JsonAuthenticationEntryPoint` (401) e `JsonAccessDeniedHandler` (403) para o que é barrado ainda nos filtros do Spring Security.

## 8. Coleção do Postman

Arquivo: [`postman/sistema-chamados.postman_collection.json`](postman/sistema-chamados.postman_collection.json)

1. No Postman: **Import** → selecione o arquivo.
2. Rode a coleção inteira pelo **Runner** (ou request por request, na ordem).
3. Tokens e ids são salvos automaticamente nas variáveis da coleção. Um sufixo aleatório é gerado a cada execução, então a coleção pode ser rodada várias vezes sem conflito.

| Pasta | Conteúdo |
|---|---|
| 0 - Setup (ADMIN) | Login ADMIN, cria 2 setores, categoria e 2 técnicos (um de cada setor) |
| 1 - Fluxo principal | registrar → login → abrir chamado → técnico assume → interações → encerrar → histórico |
| 2 - Acesso negado e erros | 401 (sem token, token inválido, senha errada), 403 (perfil, dono do recurso, outro setor), 409, 400, 404 |
| 3 - CRUD do ADMIN | PUT/DELETE de setor e categoria, PATCH e desativação de técnico |

Todas as requisições têm teste de status code. Para rodar pela linha de comando (opcional):

```bash
docker run --rm --add-host=host.docker.internal:host-gateway -v "$PWD/postman:/etc/newman" \
  postman/newman:6-alpine run sistema-chamados.postman_collection.json \
  --env-var baseUrl=http://host.docker.internal:8080
```

## 9. Organização do código

```
src/main/java/br/edu/ifrn/chamados
├── config/        SecurityConfig (SecurityFilterChain, BCrypt, AuthenticationManager), DataSeeder (seed do ADMIN)
├── controller/    Recebem a requisição (DTO), chamam o service e devolvem DTO. Nenhuma regra de negócio.
├── dto/           Records de entrada (*Request) e saída (*Response) + ErroResponse
├── entity/        Entidades JPA e enums (Usuario implementa UserDetails)
├── exception/     Exceções de negócio + GlobalExceptionHandler (@RestControllerAdvice)
├── mapper/        Interfaces MapStruct (@Mapper(componentModel = "spring"))
├── repository/    Interfaces Spring Data JPA
├── security/      JwtService, JwtAuthenticationFilter, UsuarioDetailsService, handlers JSON de 401/403
└── service/       Regras de negócio, @Transactional, uso dos mappers
```

- **Injeção de dependência por construtor** em todas as classes (sem `@Autowired` em atributo).
- **Nenhum controller recebe ou devolve entidade**; toda conversão é feita pelos mappers do MapStruct dentro dos services.

### Recursos do MapStruct usados

| Recurso | Onde |
|---|---|
| Conversão de listas | `toResponseList(...)` em todos os mappers |
| Campo achatado | `ChamadoMapper`: `categoria.nome → categoriaNome`, `categoria.setor.sigla → setorSigla`, `solicitante.nome → solicitanteNome`, `tecnico.nome → tecnicoNome` |
| `@Mapping(target = ..., ignore = true)` | `ChamadoMapper.toEntity` (id, status, dataAbertura...), `UsuarioMapper.toEntity` (id, senha, tipo...) |
| `@MappingTarget` | `SetorMapper.atualizar` / `CategoriaMapper.atualizar` (PUT) e `UsuarioMapper.atualizar` (PATCH parcial com `NullValuePropertyMappingStrategy.IGNORE`) |

O código gerado fica em `target/generated-sources/annotations/br/edu/ifrn/chamados/mapper/*MapperImpl.java` após `mvn compile`.

## 10. Rodar sem Docker (opcional, para desenvolvimento)

Requer JDK 21 e Maven, e um PostgreSQL acessível. Exemplo usando o banco do compose:

```bash
docker compose up -d db
export DB_URL=jdbc:postgresql://localhost:5433/chamados DB_USERNAME=chamados DB_PASSWORD=chamados \
       JWT_SECRET=troque-esta-chave-em-producao-ifrn-dsc-2026-chamados-v2-jwt JWT_EXPIRATION=7200000 \
       ADMIN_EMAIL=admin@ifrn.edu.br ADMIN_SENHA=admin123
mvn spring-boot:run
```
