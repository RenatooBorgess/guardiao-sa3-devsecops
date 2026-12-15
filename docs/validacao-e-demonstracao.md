# Roteiro de validação para apresentação

> Preencha os resultados observados durante a execução real. Não apresente resultados hipotéticos como medições realizadas.

| Caso | Preparação | Resultado esperado | Resultado observado |
|---|---|---|---|
| Acesso autorizado | JWT válido, papel SRE, método Deploy | accepted=true e evento AUTHORIZED | Preencher |
| RBAC negado | JWT válido, papel Developer, método Restart | PERMISSION_DENIED e evento DENIED | Preencher |
| JWT ausente | Chamada sem metadado authorization | UNAUTHENTICATED e evento DENIED | Preencher |
| JWT inválido/expirado | Token alterado ou expirado | UNAUTHENTICATED e evento DENIED | Preencher |
| TLS | Cliente confia em certs/ca.crt | Handshake concluído | Preencher |
| Auditoria | Consultar arquivo JSONL/volume | Eventos com timestamp, usuário, método e hash | Preencher |

## Teste RBAC de Restart
No ClientMain, substitua temporariamente stub.deploy(request) por stub.restart(request). Configure CLIENT_ROLE=DEVELOPER, execute e observe a rejeição. Restaure o método após o teste.

## Conferência da cadeia
Cada linha inclui previousHash e hash. Recompute SHA-256 de cada objeto sem o campo hash e compare com o valor registrado, verificando se previousHash corresponde ao hash da linha anterior. A implementação registra a cadeia, mas não fornece ferramenta independente de verificação.