# Loja API

Backend do sistema para gerenciamento da loja de veículos.

## Tecnologias

- Java 21
- Spring Boot 4.1.2
- Maven Wrapper
- Spring Web MVC
- Spring Data JPA
- MySQL 8
- Flyway
- Spring Security e OAuth2 Resource Server
- Jakarta Bean Validation


## Arquitetura

O backend será organizado por funcionalidade, com os arquivos separados por responsabilidade:

```text
br.edu.ifrn.loja_api
├── auth
│   ├── controller
│   ├── dto
│   └── service
├── usuario
│   ├── model
│   └── repository
├── veiculo
│   ├── controller
│   ├── dto
│   ├── model
│   ├── repository
│   ├── service
│   └── storage
├── config
└── security
```


Pacote base:
```text
br.edu.ifrn.loja_api
```


Nesta etapa, a migração inicial define:

- `usuarios`: identificação, credenciais e perfil.
- `veiculos`: dados do catálogo e situação.
- `fotografias_veiculo`: metadados dos arquivos associados aos veículos.


Relacionamento:

```text
Veículo 1 ─── N Fotografias
```


Os arquivos das fotografias serão armazenados na pasta `IMG`. O banco guardará seus metadados e a associação com o veículo.


## Pré-requisitos

- JDK 21
- MySQL 8 em execução
- Acesso à internet para baixar as dependências


Não é necessário instalar Maven separadamente, pois o projeto utiliza Maven Wrapper.


## Configuração do banco

Crie o banco no MySQL:

```sql
CREATE DATABASE loja_veiculos
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'admin'@'localhost'
    IDENTIFIED BY 'admin';

ALTER USER 'admin'@'localhost'
    IDENTIFIED BY 'admin';

GRANT SELECT, INSERT, UPDATE, DELETE,
      CREATE, ALTER, DROP, INDEX, REFERENCES
ON loja_veiculos.*
TO 'admin'@'localhost';

SHOW GRANTS FOR 'admin'@'localhost';
```

Utilize um usuário com permissões nesse banco, incluindo as necessárias para executar as migrações.

Configure as variáveis no PowerShell:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/loja_veiculos'
$env:DB_USER = 'SEU_USUARIO'
$env:DB_PASSWORD = 'SUA_SENHA'
```

Variáveis disponíveis:

| Variável | Descrição | Valor padrão |
|---|---|---|
| `DB_URL` | Endereço JDBC do banco | `jdbc:mysql://localhost:3306/loja_veiculos` |
| `DB_USER` | Usuário do banco | Obrigatório |
| `DB_PASSWORD` | Senha do banco | Obrigatório |
| `IMG_DIR` | Diretório das fotografias | `./img` |

As variáveis configuradas dessa forma valem para a sessão atual do terminal. Um arquivo `.env` não é carregado automaticamente.

## Executando

Na raiz do projeto, confira o JDK usado pelo Maven:

```powershell
.\mvnw.cmd -v
```

Compile:

```powershell
.\mvnw.cmd clean compile
```

Inicie a aplicação no mesmo terminal em que configurou as variáveis:

```powershell
.\mvnw.cmd spring-boot:run
```

Endereço local:

```text
http://localhost:8080
```

A inicialização completa deve apresentar uma mensagem semelhante a:

```text
Started LojaApiApplication
```

Ainda não existem endpoints de negócio. O Spring Security pode exigir autenticação usando sua configuração inicial; isso não representa a implementação do JWT do projeto.

## Migrações

Os scripts ficam em:

```text
src/main/resources/db/migration
```

O Flyway aplica as migrações pendentes na inicialização.

Após aplicar uma migração com sucesso, alterações de estrutura deverão ser feitas em novos arquivos versionados, sem modificar os anteriores.