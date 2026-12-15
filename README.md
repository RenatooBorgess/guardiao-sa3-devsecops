# Guardião SA3 – DevSecOps (gRPC + Java)

**Aluno:** Renato Borges Campos  
**Curso:** Tecnologia em Análise e Desenvolvimento de Sistemas – SENAI FATESG  
**Unidade curricular:** Desenvolvimento de Sistemas Distribuídos  
**Docente:** Prof. Ramyres P. Aquino  
**Cenário:** Opção 5 – Guardião de Segurança e Auditoria para Operações em Nuvem e Clusters.

## Visão geral
Protótipo acadêmico de um serviço central de segurança distribuída que recebe solicitações administrativas por gRPC e aplica autenticação JWT, autorização RBAC em ServerInterceptor, transporte TLS e auditoria persistente com encadeamento SHA-256.

O serviço disponibiliza Deploy, Restart e ReadLogs. Para evitar efeitos reais em infraestrutura, as operações são simuladas. Integração com Kubernetes/SSH não faz parte do escopo.

## Requisitos
- Java 17+
- Maven 3.9+
- Docker e Docker Compose (opcional)
- OpenSSL

## Gerar certificados TLS locais
Na raiz do projeto:
```bash
chmod +x scripts/generate-certs.sh
./scripts/generate-certs.sh
```
Gere os certificados antes de executar o Docker Compose. São certificados locais de desenvolvimento; não use em produção.

## Executar com Docker Compose
```bash
cp .env.example .env
# Defina JWT_SECRET com um segredo aleatório forte (mínimo 32 bytes).
docker compose up --build -d
```
Servidor em localhost:8443. Os registros ficam no volume Docker audit-data.

## Executar localmente
Terminal 1:
```bash
export JWT_SECRET='substitua-por-segredo-aleatorio-com-mais-de-32-bytes'
export TLS_CERT=certs/server.crt
export TLS_KEY=certs/server.key
export AUDIT_FILE=data/audit.jsonl
mvn clean package
mvn exec:java -Dexec.mainClass=br.com.fatesg.sa3.ServerMain
```
Terminal 2:
```bash
export JWT_SECRET='substitua-por-segredo-aleatorio-com-mais-de-32-bytes'
export TLS_CA=certs/ca.crt
export GRPC_HOST=localhost
export GRPC_PORT=8443
mvn exec:java -Dexec.mainClass=br.com.fatesg.sa3.ClientMain
```

## Emissão de token
```bash
mvn exec:java -Dexec.mainClass=br.com.fatesg.sa3.TokenIssuer -Dexec.args="renato SRE 3600"
```
O cliente gera um JWT de demonstração para renato/SRE quando JWT_TOKEN não é informado. Para alterar o papel, defina CLIENT_USER e CLIENT_ROLE.

## Matriz RBAC
| Papel | Deploy | Restart | ReadLogs |
|---|---:|---:|---:|
| Developer | Sim | Não | Sim |
| SRE | Sim | Sim | Sim |
| Admin | Sim | Sim | Sim |

Chamada sem token válido recebe UNAUTHENTICATED; chamada sem permissão recebe PERMISSION_DENIED.

## Auditoria
O arquivo data/audit.jsonl registra timestamp UTC, usuário, papel, método RPC, resultado, detalhe, origem de rede, hash anterior e hash atual. O encadeamento SHA-256 evidencia alterações, mas não garante imutabilidade absoluta contra quem controla o volume. Para produção, use armazenamento WORM ou serviço remoto segregado.

## Estrutura
- src/main/java: servidor, cliente, JWT, RBAC e auditoria
- src/main/proto/cloud_ops.proto: contrato gRPC
- scripts: geração dos certificados
- docs: artigo técnico e diagramas

## Validação antes da apresentação
1. Execute mvn clean test package.
2. Gere certificados e execute docker compose up --build.
3. Teste Deploy com papel SRE.
4. Teste Restart com papel Developer (deve ser negado).
5. Inspecione os eventos no arquivo de auditoria.
6. Demonstre a conexão TLS.

## Limitações
- Operações simuladas; não executa comandos reais no cluster.
- TLS com autenticação do servidor; não configura mTLS.
- JWT HMAC-SHA256; sem revogação imediata ou rotação automatizada.
- Sem banco relacional, alta disponibilidade ou replicação.
- IP observado pode ser o de um proxy.
- A cadeia local de hashes não substitui armazenamento imutável externo.

Não publique segredos, tokens ou chaves privadas.