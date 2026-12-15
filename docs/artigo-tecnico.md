# Guardião de Segurança e Auditoria para Operações em Nuvem e Clusters: uma arquitetura SA3 com gRPC

**Renato Borges Campos**  
Faculdade SENAI FATESG – Curso Superior de Tecnologia em Análise e Desenvolvimento de Sistemas  
Unidade Curricular: Desenvolvimento de Sistemas Distribuídos  
Docente: Prof. Ramyres P. Aquino

## Resumo

A administração de clusters distribuídos exige mecanismos consistentes de autenticação, autorização e rastreabilidade, uma vez que operações como implantação de versões, reinicialização de serviços e consulta de registros podem afetar a disponibilidade e a confidencialidade de ambientes computacionais. Este trabalho apresenta o projeto de um protótipo de arquitetura SA3 (Segurança, Autenticação, Autorização e Auditoria) para intermediar operações administrativas em nuvem. A solução foi implementada em Java, utilizando gRPC e Protocol Buffers para comunicação entre cliente e servidor, tokens JSON Web Token (JWT) para identificação, controle de acesso baseado em papéis (RBAC) por meio de interceptador do servidor, TLS para proteção do canal e auditoria persistente em arquivo JSON Lines com encadeamento de hashes SHA-256. O protótipo contempla os papéis Developer, SRE e Admin e as operações Deploy, Restart e ReadLogs. Os resultados esperados e os procedimentos de validação são discutidos, bem como limitações relacionadas à persistência local, à ausência de mTLS e à simulação das ações de cluster. Conclui-se que a separação das responsabilidades de segurança em um ponto de mediação reduz a duplicação de regras nos serviços, embora uma implantação real demande armazenamento inviolável externo, gestão de chaves e mecanismos de alta disponibilidade.

**Palavras-chave:** sistemas distribuídos; gRPC; JWT; RBAC; auditoria; DevSecOps.

## 1. Introdução

A adoção de microsserviços e infraestrutura em nuvem amplia a necessidade de controlar operações administrativas executadas remotamente. Em um cluster, uma implantação inadequada ou uma reinicialização não autorizada pode comprometer a continuidade dos serviços. Além de impedir acessos indevidos, é necessário produzir evidências que permitam responder quem realizou determinada ação, quando ela ocorreu, qual recurso foi afetado e se a solicitação foi aceita ou negada.

O cenário proposto neste trabalho é o de um serviço central denominado Guardião SA3. Ele atua como intermediário entre operadores e operações administrativas, aplicando autenticação, autorização e auditoria antes do encaminhamento da chamada. A solução foi delimitada a três operações: Deploy, Restart e ReadLogs. Os perfis considerados são Developer, SRE (Site Reliability Engineer) e Admin.

O objetivo é projetar e implementar um protótipo funcional em Java com comunicação gRPC, contrato definido em Protocol Buffers, validação de JWT em metadados RPC, autorização RBAC em `ServerInterceptor`, transporte TLS e registro persistente de eventos. Para manter o ambiente acadêmico seguro, as operações de cluster são simuladas: o protótipo não executa comandos de sistema operacional nem acessa clusters reais.

## 2. Fundamentação teórica

### 2.1 Sistemas distribuídos e gRPC

Sistemas distribuídos são compostos por processos independentes que se comunicam por uma rede e precisam lidar com latência, falhas parciais e heterogeneidade. A definição explícita de contratos reduz ambiguidades entre consumidores e provedores. gRPC é um framework de chamadas de procedimento remoto que utiliza HTTP/2 como transporte e Protocol Buffers como formato de serialização. O contrato `.proto` descreve serviços e mensagens e permite gerar código cliente e servidor em diferentes linguagens [1].

Em comparação com uma API REST/JSON tradicional, gRPC oferece contratos tipados, serialização binária e suporte nativo a chamadas unárias e streaming. Essas características podem reduzir o volume de dados transmitidos e facilitar a comunicação entre serviços internos. A escolha, entretanto, não significa que gRPC seja sempre superior: navegadores, integração com clientes legados e inspeção manual podem favorecer REST em determinados contextos.

### 2.2 Autenticação JWT e autorização RBAC

JSON Web Token é um formato compacto para transportar declarações entre partes. Um token assinado pode carregar a identificação do sujeito, o papel atribuído e os instantes de emissão e expiração. A assinatura permite verificar integridade e origem, desde que a chave seja protegida e a validação seja corretamente implementada [2]. JWT não deve ser tratado como mecanismo de criptografia por si só: o conteúdo de um token assinado pode ser decodificado, portanto não deve conter segredos.

RBAC associa permissões a papéis, simplificando a administração de privilégios em organizações [3]. No protótipo, Developer pode executar Deploy e ReadLogs; SRE e Admin podem executar as três operações. O servidor aplica a política antes de encaminhar a chamada, evitando que a decisão dependa exclusivamente do cliente.

### 2.3 TLS e auditoria

TLS fornece confidencialidade, integridade e autenticação do servidor no canal de comunicação [4]. O cliente confia na autoridade certificadora (CA) que emitiu o certificado do servidor. A auditoria, por sua vez, registra eventos relevantes para responsabilização e análise posterior. A inclusão do hash do evento anterior em cada registro cria uma cadeia que permite detectar alterações acidentais ou adulterações sem recálculo consistente dos hashes subsequentes. Contudo, um arquivo local não é imutável contra um administrador privilegiado; armazenamento WORM ou serviço remoto segregado é necessário para garantias mais fortes.

## 3. Tecnologias e ferramentas

A implementação utiliza Java 17 como linguagem, Maven para gerenciamento de dependências e construção, gRPC Java para chamadas remotas, Protocol Buffers para definição do contrato, JJWT para emissão e validação de tokens, Netty para o transporte gRPC com TLS, Docker para empacotamento e Docker Compose para execução do serviço. O log de auditoria é persistido em arquivo JSONL com encadeamento SHA-256.

O contrato `cloud_ops.proto` define `CloudOperations` e três métodos RPC unários. As mensagens `OperationRequest` e `OperationResponse` transportam o nó de destino, ambiente, descrição, resultado e identificador da operação. O uso de tipos explícitos facilita a evolução controlada do contrato.

## 4. Metodologia e arquitetura da solução

O desenvolvimento foi organizado em etapas: (1) definição do contrato; (2) implementação do emissor e validador JWT; (3) definição da matriz RBAC; (4) implementação do interceptador; (5) construção do serviço de operações; (6) criação do módulo de auditoria; e (7) configuração de TLS e Docker.

O fluxo começa no cliente, que envia uma chamada gRPC com o metadado `authorization` no formato `Bearer <token>`. O canal é protegido por TLS. Antes de a chamada chegar à implementação do serviço, o `Sa3ServerInterceptor` extrai o token, valida assinatura e expiração e obtém `subject` e `role`. Em seguida, consulta a matriz RBAC associada ao nome do método. Se a autenticação falhar, a chamada termina com `UNAUTHENTICATED`; se o usuário não possuir permissão, termina com `PERMISSION_DENIED`. Em ambos os casos, o evento é registrado. Quando autorizado, o contexto da chamada recebe a identidade autenticada e o método é encaminhado ao serviço.

**Figura 1 – Arquitetura lógica do Guardião SA3.**  
O diagrama `docs/arquitetura.mmd` representa o operador, cliente gRPC, interceptador, validação JWT, política RBAC, serviço de operações e auditoria persistente.

**Figura 2 – Sequência de autenticação, autorização e auditoria.**  
O diagrama `docs/fluxo-seguranca.mmd` detalha os caminhos de sucesso e falha, incluindo os códigos de status retornados ao cliente.

O componente `AuditLogger` grava cada evento em formato JSON Lines. Cada registro contém identificador único, timestamp UTC, usuário, papel, método invocado, resultado, detalhe, endereço remoto, hash anterior e hash atual. A escrita é sincronizada no processo para evitar intercalação de linhas entre threads. O Docker Compose mantém os dados em volume nomeado, permitindo persistência após a recriação do contêiner.

## 5. Resultados e análise crítica

A arquitetura implementada demonstra a separação entre transporte, autenticação, autorização, execução e auditoria. O contrato gRPC permite que clientes gerados a partir do mesmo `.proto` invoquem operações tipadas. A aplicação do RBAC no interceptador centraliza a política e reduz a possibilidade de um método esquecer uma verificação de permissão.

A validação funcional deve contemplar, no mínimo, quatro casos: token válido com papel SRE e chamada Deploy (autorizada); token válido com papel Developer e chamada Restart (negada); token expirado ou assinatura inválida (não autenticada); e consulta do arquivo de auditoria para verificar os eventos correspondentes. O cliente de demonstração permite validar a chamada Deploy em ambiente local. Os demais casos podem ser exercitados alterando o método chamado e as variáveis de ambiente do cliente.

Quanto ao desempenho, gRPC e Protocol Buffers evitam a representação textual de mensagens JSON e utilizam HTTP/2, o que é adequado para comunicação serviço a serviço. Entretanto, não foram conduzidos testes quantitativos de latência, throughput ou consumo de memória; portanto, não se afirma ganho numérico em relação a REST. A validação JWT e a escrita de auditoria adicionam custo por chamada. A auditoria sincronizada oferece simplicidade e ordenação local, mas pode se tornar gargalo sob carga elevada.

A solução apresenta limitações relevantes. Primeiro, o registro em arquivo e a cadeia de hashes não garantem imutabilidade absoluta contra agentes com privilégio sobre o volume. Segundo, a configuração implementa TLS com autenticação do servidor, mas não mTLS. Terceiro, as ações são simuladas e não existe integração com Kubernetes, SSH ou APIs de provedores de nuvem. Quarto, não há revogação imediata de JWT, replicação do serviço ou armazenamento distribuído. Por fim, a origem de rede observada pode representar um proxy, caso exista um intermediário.

Como evolução, recomenda-se adotar chaves assimétricas com rotação, mTLS com certificados individuais de clientes, armazenamento de auditoria remoto e WORM, sincronização de tempo confiável, métricas e tracing distribuído, testes de carga e integração com uma API de cluster que aplique listas de comandos permitidos. Essas medidas ampliariam resiliência, rastreabilidade e adequação a ambientes produtivos.

## 6. Conclusão

O trabalho apresentou um protótipo de Guardião SA3 para operações administrativas em clusters, utilizando Java, gRPC, Protocol Buffers, JWT, RBAC, TLS, Docker e auditoria persistente. A implementação demonstra como um interceptador gRPC pode concentrar autenticação e autorização antes da execução de operações, enquanto os registros encadeados fornecem evidências de rastreabilidade. A solução atende ao propósito didático de demonstrar os componentes centrais de segurança distribuída, mas não deve ser implantada diretamente em produção. A adoção de mTLS, armazenamento WORM, gestão robusta de chaves, alta disponibilidade e integração segura com a infraestrutura real constitui o caminho de evolução.

## Referências

[1] GOOGLE. **gRPC: A high performance, open source universal RPC framework**. Disponível em: https://grpc.io/docs/ . Acesso em: 15 dez. 2026.

[2] JONES, M.; BRADLEY, J.; SAKIMURA, N. **JSON Web Token (JWT)**. RFC 7519. IETF, 2015. Disponível em: https://www.rfc-editor.org/rfc/rfc7519 . Acesso em: 15 dez. 2026.

[3] SANDHU, R. S. et al. Role-Based Access Control Models. **Computer**, v. 29, n. 2, p. 38–47, 1996. DOI: 10.1109/2.485845.

[4] RESCORLA, E. **The Transport Layer Security (TLS) Protocol Version 1.3**. RFC 8446. IETF, 2018. Disponível em: https://www.rfc-editor.org/rfc/rfc8446 . Acesso em: 15 dez. 2026.

[5] FIELDING, R. et al. **HTTP Semantics**. RFC 9110. IETF, 2022. Disponível em: https://www.rfc-editor.org/rfc/rfc9110 . Acesso em: 15 dez. 2026.
