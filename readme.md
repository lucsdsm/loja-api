# Loja API

Backend da aplicação de gerenciamento de uma loja de veículos, desenvolvido
com Java e Spring Boot.

## Tecnologias

- Java 21
- Spring Boot 4.1.2
- Maven Wrapper
- Spring Web MVC
- Spring Data JPA e Hibernate
- MySQL 8
- Flyway
- Spring Security com OAuth2 Resource Server
- JWT com algoritmo HS256
- Jakarta Bean Validation
- RabbitMQ e Spring AMQP para auditoria assíncrona

## Estrutura do projeto

```text
loja-api/
├── img/                              # Arquivos de imagem mantidos no projeto
├── src/
│   ├── main/
│   │   ├── java/br/edu/ifrn/loja_api/
│   │   │   ├── LojaApiApplication.java
│   │   │   ├── auth/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   └── service/
│   │   │   ├── config/
│   │   │   ├── security/
│   │   │   ├── testdrive/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── model/
│   │   │   │   ├── repository/
│   │   │   │   └── service/
│   │   │   ├── usuario/
│   │   │   │   ├── model/
│   │   │   │   └── repository/
│   │   │   └── veiculo/
│   │   │       ├── controller/
│   │   │       ├── dto/
│   │   │       ├── model/
│   │   │       ├── repository/
│   │   │       ├── service/
│   │   │       └── storage/
│   │   ├── resources/
│   │   │   ├── application.properties
│   │   │   ├── application-dev.properties
│   │   │   └── db/migration/
│   │   └── test/
│   │       └── java/br/edu/ifrn/loja_api/
├── uploads/
│   └── veiculos/                     # Fotos enviadas em tempo de execução
├── mvnw
├── mvnw.cmd
├── pom.xml
└── wrapper/
    └── maven-wrapper.properties
```

### Pacote principal

O código Java fica em `br.edu.ifrn.loja_api`. A aplicação é organizada por
funcionalidade, e cada funcionalidade separa suas responsabilidades entre
controladores, serviços, modelos, DTOs e repositórios.

### `auth/`

Implementa o fluxo de autenticação:

- `controller/`: endpoints de cadastro, login e consulta do usuário autenticado.
- `dto/`: objetos de entrada e saída da autenticação (`LoginRequest`,
  `CadastroRequest` e `UsuarioResponse`).
- `service/`: regras de cadastro e login, validação de credenciais e geração
  de tokens JWT.

Endpoints principais: `POST /api/auth/cadastro`, `POST /api/auth/login` e
`GET /api/usuarios/me`.

### `config/`

Contém configurações de inicialização da aplicação. No perfil `dev`,
`AdminDevInitializer` cria automaticamente o administrador configurado caso
ele ainda não exista no banco.

### `security/`

Configura o Spring Security e o resource server JWT. Define a chave de
assinatura, valida emissor e expiração dos tokens, converte o perfil do
usuário em autoridade e controla quais rotas exigem o papel `ADMIN`.

### `usuario/`

Representa os usuários do sistema:

- `model/`: entidade `Usuario` e enum `Perfil` (`ADMIN` ou `CLIENTE`).
- `repository/`: acesso aos usuários persistidos no banco.

### `veiculo/`

Concentra o catálogo de veículos e suas fotografias:

- `controller/`: endpoints REST de veículos, fotos e tratamento de erros de
  upload.
- `dto/`: objetos usados nas requisições e respostas da API.
- `model/`: entidades `Veiculo`, `FotografiaVeiculo` e o enum de situação.
- `repository/`: consultas e operações de persistência de veículos e fotos.
- `service/`: regras de negócio, paginação, CRUD, associação de fotos e
  limpeza de arquivos após transações.
- `storage/`: validação, gravação, leitura e exclusão dos arquivos de imagem.

Rotas `GET` do catálogo são públicas. Criação, alteração, exclusão e
gerenciamento de fotos exigem um token com perfil `ADMIN`.

### `testdrive/`

Implementa a agenda de test-drives:

- `controller/`: endpoints de consulta da agenda, disponibilidade, criação e cancelamento.
- `dto/`: dados recebidos no agendamento e resposta apresentada ao painel.
- `model/`: entidade que relaciona cliente, veículo, início e fim do test-drive.
- `repository/`: consultas de agenda e detecção de intervalos sobrepostos.
- `service/`: regras de horário, disponibilidade e proteção contra conflitos concorrentes.

Os test-drives duram 30 minutos e podem começar a cada 30 minutos, de segunda a
sábado, entre 9h e 16h30. O término ocorre até 17h. Apenas veículos com situação
`DISPONIVEL` e clientes ativos podem ser selecionados.

Antes de salvar, o serviço bloqueia no banco o veículo e o cliente envolvidos.
Em seguida, verifica sobreposição pelo intervalo `inicio < novoFim` e
`fim > novoInicio`. Assim, pedidos simultâneos não conseguem reservar o mesmo
veículo nem o mesmo cliente em horários conflitantes.

### `src/main/resources/`

- `application.properties`: configurações comuns, banco, porta, JWT,
  Flyway e upload.
- `application-dev.properties`: valores locais do perfil `dev`, incluindo
  credenciais padrão de desenvolvimento.
- `db/migration/`: migrações versionadas do Flyway. A migração inicial cria
  as tabelas `usuarios`, `veiculos` e `fotografias_veiculo`. A V2 cria
  `agendamentos_test_drive`, e a V3 configura a exclusão em cascata dos
  agendamentos vinculados a usuários ou veículos removidos. A V4 adiciona a situação dos agendamentos existentes como `CONFIRMADO`.
- `static/`: recursos estáticos da aplicação, quando necessários.
- `templates/`: templates server-side, quando necessários.

### `src/test/`

Contém testes unitários com JUnit 5 e Mockito e testes de integração com Spring
Boot Test e MockMvc. Os testes de integração usam o perfil `test` e um banco H2
em memória, isolado do MySQL. O Hibernate cria o esquema para os testes; as
migrações Flyway específicas de MySQL não são executadas nesse perfil.

Os testes unitários ficam em `src/test/java/br/edu/ifrn/loja_api/unitarios/`,
organizados por funcionalidade. Os testes de integração ficam em
`src/test/java/br/edu/ifrn/loja_api/integracao/`.

#### Cobertura funcional dos testes

| Classe | Teste | O que verifica |
|---|---|---|
| `VeiculoServiceTest` | `cadastraVeiculoComFotoPrincipal` | Cadastra um veículo e marca a primeira fotografia como principal. |
| `VeiculoServiceTest` | `rejeitaCadastroSemFoto` | Rejeita o cadastro sem fotos com HTTP 400 e não salva o veículo. |
| `VeiculoServiceTest` | `atualizaVeiculoExistente` | Atualiza os dados e a situação de um veículo existente. |
| `VeiculoServiceTest` | `rejeitaAnoAlemDoProximoAnoCivil` | Rejeita ano acima do próximo ano civil antes de consultar o repositório. |
| `VeiculoRequestTest` | `rejeitaCamposObrigatoriosAusentes` | Identifica marca em branco, modelo ausente e ano de fabricação ausente. |
| `VeiculoControllerTest` | `rejeitaCadastroSemFotos` | Retorna HTTP 400 quando a requisição de cadastro não inclui fotos. |
| `VeiculoControllerTest` | `recebeAsFotosNaOrdemEnviada` | Entrega as fotos ao serviço na ordem recebida e retorna HTTP 201 com `Location`. |
| `AuthServiceTest` | `autenticaCredenciaisValidasComEmailNormalizado` | Normaliza o e-mail, valida a senha e retorna o token gerado. |
| `AuthServiceTest` | `rejeitaSenhaIncorretaSemEmitirToken` | Retorna HTTP 401 para senha incorreta e não gera token. |
| `SecurityConfigTest` | `convertePerfilAdminEmAutoridadeAdministrativa` | Converte o perfil `ADMIN` do JWT na autoridade `ROLE_ADMIN`. |
| `SecurityConfigTest` | `clienteNaoRecebeAutoridadeAdministrativa` | Confirma que o perfil `CLIENTE` não recebe `ROLE_ADMIN`. |
| `PermissoesVeiculoTest` | `clienteNaoPodeExcluirVeiculo` | Bloqueia a exclusão de veículo por cliente com HTTP 403, sem chamar o serviço. |
| `PermissoesVeiculoTest` | `administradorPodeExcluirVeiculo` | Permite a exclusão por administrador e retorna HTTP 204. |
| `AgendamentoServiceTest` | `mostraHorarioLivreEEscondeHorarioOcupado` | Mostra horários disponíveis e omite um horário com conflito. |
| `AgendamentoServiceTest` | `veiculoIndisponivelNaoTemHorariosLivres` | Retorna lista vazia para veículo vendido. |
| `AgendamentoServiceTest` | `rejeitaAgendamentoEmHorarioOcupado` | Retorna HTTP 409 e não salva um agendamento conflitante. |
| `AgendamentoServiceTest` | `agendaHorarioLivrePorTrintaMinutos` | Salva um agendamento livre com duração de 30 minutos. |
| `AgendamentoServiceTest` | `cancelaAgendamentoExistente` | Marca o agendamento como cancelado. |
| `AgendamentoServiceTest` | `rejeitaCancelamentoDeAgendamentoInexistente` | Retorna HTTP 404 e não exclui quando o agendamento não existe. |

Há ainda `LojaApiApplicationTests.contextLoads`, que verifica a inicialização
do contexto Spring com o banco H2 de teste. A tabela descreve cenários testados;
não representa uma porcentagem de cobertura de código.

#### Testes de integração

Os testes de `ApiIntegracaoTest` enviam requisições HTTP pelo MockMvc e utilizam
as camadas reais de segurança, serviço e persistência. Cada teste reverte suas
alterações no banco, e as fotos usam um diretório temporário.

| Teste | O que verifica |
|---|---|
| `cadastraVeiculoComFotografiaEConsultaDadosPersistidos` | Autentica um administrador, cadastra um veículo com foto e consulta os dados e a foto persistidos. |
| `loginGeraJwtAceitoEmEndpointProtegido` | Faz login e usa o JWT retornado para consultar o usuário autenticado. |
| `rejeitaAcessoProtegidoSemAutenticacao` | Confirma que uma rota protegida retorna HTTP 401 sem autenticação. |
| `rejeitaSegundoAgendamentoNoMesmoHorario` | Salva um agendamento e verifica que outro no mesmo horário retorna HTTP 409. |
| `cancelarAgendamentoLiberaHorario` | Cancela um agendamento, verifica o histórico, a liberação do horário e a resposta HTTP 409 para novo cancelamento. |
| `clienteAgendaConsultaECancelaApenasSeuAgendamento` | Verifica acesso de cliente, registro de criação e restrição de cancelamento ao proprietário. |
| `permiteHorarioSeguinteEOutroVeiculoMasRejeitaSobreposicao` | Verifica horários coincidentes, o próximo intervalo e outro veículo. |

`ConcorrenciaAgendamentoTest` executa duas reservas simultâneas para o mesmo
veículo e verifica que apenas uma é aceita. Esse teste usa o H2 em memória.

Para executar os comandos abaixo, abra o PowerShell na raiz do projeto e use
o JDK 21. A primeira execução pode precisar baixar dependências pela internet.

Execute todos os testes (unitários, integração e carregamento do contexto):

```powershell
.\mvnw.cmd test
```

Execute somente os testes unitários:

```powershell
.\mvnw.cmd '-Dtest=br/edu/ifrn/loja_api/unitarios/**/*Test' test
```

Execute somente os testes de integração:

```powershell
.\mvnw.cmd '-Dtest=br/edu/ifrn/loja_api/integracao/**/*Test' test
```

Os resultados detalhados ficam em `target/surefire-reports/`. Para limpar os
arquivos compilados antes de executar toda a suíte, use `.\mvnw.cmd clean test`.

#### Relatório de cobertura JaCoCo

Para executar os testes unitários e de integração e gerar o relatório de cobertura,
use o JDK 21 e execute:

```powershell
.\mvnw.cmd clean verify
```

Abra `target/site/jacoco/index.html` no navegador. O JaCoCo também gera os dados
em XML e CSV na mesma pasta. O relatório inclui todas as classes da aplicação;
os testes de integração usam H2 e simulam o RabbitMQ, portanto não substituem a
validação com MySQL e o broker reais. Entre os cenários cobertos estão permissões
de usuários, senhas e e-mails inválidos, persistência de fotos, formatos de
imagem, limpeza de arquivos e manutenção de reservas e eventos de auditoria.

### Diretórios e arquivos da raiz

- `uploads/veiculos/`: diretório externo ao código compilado onde as fotos
  enviadas são armazenadas. O caminho pode ser alterado por `app.upload.dir`.
- `img/`: imagens mantidas como arquivos do projeto; não é o diretório padrão
  usado pelos uploads da API.
- `pom.xml`: dependências e configuração do build Maven.
- `mvnw` e `mvnw.cmd`: Maven Wrapper para executar o projeto sem instalar o
  Maven separadamente.
- `wrapper/`: configuração usada pelo Maven Wrapper.
- `target/`: arquivos gerados pelo Maven; não deve ser editado manualmente.

## Banco de dados e configuração

Pré-requisitos:

- JDK 21
- MySQL 8 em execução (ou MariaDB fornecido pelo XAMPP)
- Acesso à internet para baixar as dependências

### Usando o XAMPP

No painel de controle do XAMPP, inicie o módulo **MySQL**. No XAMPP para
Windows, esse módulo fornece MariaDB. Em seguida, abra o phpMyAdmin em
`http://localhost/phpmyadmin`. Crie o banco abaixo com uma conta que tenha
permissão para isso. No servidor do professor, use o usuário já disponibilizado
`aluno` e a senha fornecida pelo professor; confirme que ele tem acesso ao banco:

```sql
CREATE DATABASE IF NOT EXISTS loja_lucas_eduardo
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

```

No perfil padrão `dev`, a aplicação usa:

```text
URL:      jdbc:mysql://localhost:3306/loja_lucas_eduardo
Usuário:  aluno
Senha:    configurada em DB_PASSWORD
```

Para outros ambientes, configure as variáveis no PowerShell:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/loja_lucas_eduardo'
$env:DB_USER = 'aluno'
$env:DB_PASSWORD = 'SENHA_FORNECIDA_PELO_PROFESSOR'
$env:JWT_SECRET = 'CHAVE_BASE64_COM_PELO_MENOS_32_BYTES'
```

| Variável | Finalidade | Padrão |
|---|---|---|
| `DB_URL` | Endereço JDBC do banco | `jdbc:mysql://localhost:3306/loja_lucas_eduardo` |
| `DB_USER` | Usuário do banco | `aluno` |
| `DB_PASSWORD` | Senha do banco | definida pelo ambiente |
| `JWT_SECRET` | Chave Base64 usada para assinar os tokens | obrigatória fora de `dev` |
| `app.upload.dir` | Diretório das fotografias | `./uploads/veiculos` |
| `app.dev.admin.email` | E-mail do administrador de desenvolvimento | `admin@loja.local` |
| `app.dev.admin.senha` | Senha do administrador de desenvolvimento | `admin` |

O perfil `dev` gera uma chave JWT temporária quando `app.jwt.secret` está
vazio. Essa configuração é apropriada apenas para desenvolvimento local.

## Executando

No PowerShell, a partir da raiz do projeto, defina o JDK 21. Ajuste o caminho
de `JAVA_HOME` para a pasta do JDK instalada na sua máquina:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21.0.12.1'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
.\mvnw.cmd -v
```

Compile e execute os testes:

```powershell
.\mvnw.cmd clean test
```

Com o MySQL/MariaDB iniciado, o banco criado e o usuário `aluno` autorizado, inicie a
aplicação. O perfil `dev` é o perfil padrão:

```powershell
.\mvnw.cmd spring-boot:run
```

A API ficará disponível em `http://localhost:8080`.

## Auditoria com RabbitMQ

O repositório independente `../loja-logs` recebe os eventos da API pela fila durável `loja.auditoria.v1` e grava os registros na tabela `logs_auditoria`. A API registra primeiro os eventos em `auditoria_pendente`; um processo periódico os envia ao RabbitMQ e remove a pendência somente após confirmação de entrega e roteamento. Se o broker estiver indisponível, as pendências são reenviadas quando ele voltar. O consumidor ignora duplicatas pelo identificador do evento.

A API pode iniciar e atender requisições mesmo que o RabbitMQ ou o serviço `loja-logs` estejam desligados. Quando o RabbitMQ estiver inacessível ou não houver credenciais configuradas, os eventos permanecem no banco para nova tentativa. Se o RabbitMQ estiver disponível e apenas o consumidor estiver desligado, as mensagens confirmadas ficam na fila durável até o serviço de logs voltar. O banco de dados da API continua sendo necessário para iniciar e guardar as pendências.

Os registros contêm horário em UTC, ID do usuário autenticado (ou `anonimo`), método HTTP, rota, identificadores numéricos associados e resultado HTTP. Senhas, tokens, corpo de requisições e parâmetros de consulta não são incluídos nos eventos. Os IDs criados em operações de cadastro de usuário, veículo e test-drive também são registrados. Requisições de preflight `OPTIONS` não são auditadas.

Configure as mesmas variáveis de RabbitMQ **nos dois processos**. No ambiente informado pelo professor ele estará em `localhost`; use um dos usuários e a senha fornecidos pelo professor:

| Variável | Padrão | Uso |
|---|---|---|
| `RABBITMQ_HOST` | `localhost` | IP ou nome do servidor RabbitMQ |
| `RABBITMQ_PORT` | `5672` | Porta AMQP |
| `RABBITMQ_USER` | `aluno` | Usuário do RabbitMQ |
| `RABBITMQ_PASSWORD` | definida pelo ambiente | Senha do RabbitMQ |
| `RABBITMQ_VHOST` | `/` | Virtual host do RabbitMQ |
| `AUDITORIA_DB_URL` | `DB_URL` ou banco local | JDBC do banco usado pelo microsserviço |
| `AUDITORIA_DB_USER` | `DB_USER` ou `aluno` | Usuário do banco do microsserviço |
| `AUDITORIA_DB_PASSWORD` | `DB_PASSWORD` | Senha do banco do microsserviço |

O banco escolhido para o microsserviço deve existir e permitir a criação da tabela de logs. A API aplica a migração V5 automaticamente.

O arquivo `.env.example` serve como modelo. A API carrega automaticamente o arquivo `.env` opcional da pasta em que é iniciada. Variáveis já definidas no ambiente têm prioridade. Para preparar o arquivo local, copie o exemplo caso ainda não exista e preencha as senhas:

```powershell
Copy-Item .env.example .env
# Edite .env e informe as senhas fornecidas pelo professor.
```

Em dois terminais com as mesmas variáveis de RabbitMQ carregadas, inicie a API e o microsserviço, respectivamente:

```powershell
.\mvnw.cmd spring-boot:run
```

```powershell
cd ..\loja-logs
.\mvnw.cmd spring-boot:run
```

Para executar os testes do microsserviço, use `.\mvnw.cmd test` na pasta `loja-logs`. Os testes automatizados usam H2 e não precisam de RabbitMQ; para validar o fluxo completo, inicie o broker, a API e o microsserviço, faça uma operação e consulte `SELECT * FROM logs_auditoria ORDER BY ocorrido_em DESC;` no banco configurado para a auditoria.

### Gerar os arquivos para entrega

Na raiz da API, use `.\mvnw.cmd clean package` e execute o JAR gerado com `java -jar target/loja-api-0.0.1-SNAPSHOT.jar`. No Windows, `api.cmd` inicia o mesmo JAR a partir da pasta correta e mantém a janela aberta caso haja erro. Na raiz de `loja-logs`, execute os mesmos comandos Maven e use `java -jar target/loja-logs-0.0.1-SNAPSHOT.jar`. Ambos exigem Java 21 e o `.env` preenchido ou variáveis do ambiente. Veja o README da `loja-web` para gerar o ZIP de produção e configurar o proxy `/api`.

Na primeira inicialização do banco, a API aplica as migrações a partir da versão 1, mesmo se o `loja-logs` já tiver criado sua tabela. O banco deve estar criado e acessível; bancos com tabelas de versões anteriores não gerenciadas pelo Flyway podem precisar de migração manual.

O perfil padrão `dev` cria o administrador de demonstração configurado quando necessário. Para manter as sessões válidas após reiniciar, defina `JWT_SECRET` como uma chave Base64 de pelo menos 32 bytes; em PowerShell, ela pode ser gerada com `[Convert]::ToBase64String([System.Security.Cryptography.RandomNumberGenerator]::GetBytes(32))`. O `dev` escuta apenas em `127.0.0.1`; mantenha esse endereço quando usar o proxy local ou defina `SERVER_ADDRESS` caso precise de outro endereço.

A gravação da pendência ocorre ao final da requisição, em operação separada da transação de negócio; uma falha do banco nesse momento é registrada no log da API e não impede a resposta ao cliente. Exclusões anteriores a esta implementação não podem ser recuperadas pela auditoria.

O Flyway executa automaticamente as migrações pendentes durante a
inicialização. Depois que uma migração for aplicada, alterações no schema
devem ser feitas em um novo arquivo versionado, sem modificar os anteriores.

## API disponível

### Autenticação

- `POST /api/auth/cadastro` — cadastra um cliente.
- `POST /api/auth/login` — autentica e retorna um token Bearer.
- `GET /api/usuarios/me` — retorna os dados do usuário autenticado.

### Veículos

- `GET /api/veiculos` — lista somente veículos disponíveis, com paginação (`pagina` e `tamanho`). Aceita os filtros opcionais `busca` (marca ou modelo), `precoMin`, `precoMax`, `anoMin` e `anoMax`; os limites são inclusivos e o ano se refere ao ano-modelo.
- `GET /api/admin/veiculos` — lista veículos de todas as situações, com paginação (ADMIN).
- `GET /api/veiculos/{id}` — consulta um veículo.
- `POST /api/veiculos` — cadastra um veículo (ADMIN) via `multipart/form-data`.
  Envie o JSON do veículo na parte `dados` com tipo `application/json` e ao menos
  uma foto JPEG, PNG ou WebP na parte `fotos` (repita o campo para várias fotos).
  A primeira foto é a principal. O limite é de 5 MB por arquivo e 12 MB por requisição.
- `PUT /api/veiculos/{id}` — atualiza um veículo (ADMIN).
- `DELETE /api/veiculos/{id}` — desativa o veículo logicamente, alterando sua situação para `INATIVO` (ADMIN). Fotos e agendamentos existentes são preservados; o veículo deixa o catálogo público e não aceita novos agendamentos. Para reativá-lo, atualize sua situação para `DISPONIVEL`.

### Fotografias

- `GET /api/veiculos/{veiculoId}/fotos` — lista as fotos.
- `POST /api/veiculos/{veiculoId}/fotos` — envia uma foto no campo
  multipart `arquivo` (ADMIN).
- `GET /api/veiculos/{veiculoId}/fotos/{fotoId}` — retorna o arquivo.
- `PUT /api/veiculos/{veiculoId}/fotos/{fotoId}/principal` — define a foto
  principal (ADMIN).
- `DELETE /api/veiculos/{veiculoId}/fotos/{fotoId}` — exclui uma foto (ADMIN).

As imagens aceitas são JPEG, PNG e WebP, com limite de 5 MB e 20 milhões de pixels. O plugin TwelveMonkeys ImageIO é utilizado para validar imagens WebP.
Os metadados ficam no banco, enquanto o conteúdo é salvo em
`uploads/veiculos/`.

### Test-drives

As rotas exigem autenticação. Clientes podem consultar disponibilidade e seus
próprios agendamentos, criar reservas e cancelar suas reservas futuras. Somente
administradores podem consultar a agenda geral ou agendar para outro usuário.

- `GET /api/test-drives?data=AAAA-MM-DD&veiculoId={id}` — lista os agendamentos da data, com filtro opcional por veículo (ADMIN).
- `GET /api/test-drives/disponibilidade?veiculoId={id}&data=AAAA-MM-DD` —
  retorna os horários livres do veículo.
- `GET /api/test-drives/meus` — lista os agendamentos associados ao usuário
  autenticado.
- `POST /api/test-drives` — cria um agendamento.
- `DELETE /api/test-drives/{id}` — cancela um agendamento.
- `POST /api/test-drives/{id}/realizar` — marca como realizado um test-drive confirmado e já terminado (ADMIN).

Exemplo do corpo enviado em `POST /api/test-drives`:

```json
{
  "usuarioId": 5,
  "veiculoId": 12,
  "inicio": "2026-11-28T10:30:00"
}
```

O campo `fim` é calculado pela API. Horários passados, domingos, períodos fora
do atendimento, veículos indisponíveis e conflitos de veículo ou cliente são
rejeitados. Conflitos retornam HTTP `409`, e dados de horário inválidos retornam
HTTP `400`.

O campo `usuarioId` é opcional: clientes sempre agendam para si, e administradores
podem informar outro usuário ativo. O horário deve começar em hora cheia ou meia
hora. O campo `criadoEm` registra quando a reserva foi criada. O cancelamento
marca uma reserva futura como `CANCELADO` e libera o horário; clientes só cancelam as próprias.
O histórico inclui as situações `CONFIRMADO`, `CANCELADO` e `REALIZADO`.
Reservas criadas antes da mudança mantêm seus horários e duração originais.
