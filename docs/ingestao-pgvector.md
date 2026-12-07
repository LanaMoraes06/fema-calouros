# Etapa 2 — Ingestao da base institucional no pgvector

Esta etapa adiciona `DocumentIngestionService`, `KnowledgeIngestionRunner` e testes, sem modificar os JSONs ou expor rotas administrativas.

## Regras da sincronizacao

- `publicado: true`: gera embedding e indexa no pgvector.
- `publicado: false`: nao gera embedding; remove um registro antigo com o mesmo ID estavel, se houver.
- O ID vetorial e um UUID deterministico derivado do `id` institucional; reimportar o mesmo JSON atualiza o mesmo registro (UPSERT no PgVectorStore 2.0.1).
- Reexecutar a sincronizacao volta a gerar embeddings dos aprovados, mesmo sem alteracoes; pode consumir cota da API.
- Um JSON excluido fisicamente nao e detectado automaticamente para remocao do banco. Esta limpeza sera tratada na etapa de gerenciamento administrativo.
- **A aplicacao nao indexa nada automaticamente** sem a variavel `FEMA_KNOWLEDGE_INGESTION_ENABLED=true` e o perfil `rag-local`.

## Testes unitarios (sem banco de dados nem API do Gemini)

```bash
./mvnw -Dtest=DocumentIngestionServiceTest,KnowledgeDocumentLoaderTest test
```

## Teste integrado local (PostgreSQL com extensao pgvector)

1. Garanta que o PostgreSQL esteja disponivel, com a extensao `vector` instalada (use um usuario que possa habilitar a extensao no banco local).
2. Configure as variaveis `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` e `GEMINI_API_KEY` no ambiente local. **Nunca coloque credenciais no Git.**
3. Para iniciar o perfil sem indexar nada: `./mvnw spring-boot:run -Dspring-boot.run.profiles=rag-local`.
4. Somente quando houver pelo menos um documento revisado com `publicado: true`, execute intencionalmente:

```bash
FEMA_KNOWLEDGE_INGESTION_ENABLED=true ./mvnw spring-boot:run -Dspring-boot.run.profiles=rag-local
```

Se todos os documentos estiverem com `publicado: false`, o resultado correto e **zero documentos indexados**.

## Configuracao adotada

- Embedding `gemini-embedding-001`, com 768 dimensoes (configuracao inicial sujeita a revisao antes de criar dados de producao).
- `spring.ai.vectorstore.pgvector.dimensions=768`: a coluna do banco precisa usar a mesma dimensionalidade.
- `spring.ai.vectorstore.pgvector.initialize-schema=true` somente no perfil local `rag-local`.
- `spring.ai.vectorstore.pgvector.remove-existing-vector-store-table=false` para nao derrubar o armazenamento existente.

**Atenção:** caso a tabela `vector_store` ja tenha sido criada com outra dimensionalidade, nao altere nem remova a tabela automaticamente. Revise a configuracao e planeje uma migracao segura.

## Proxima etapa

Implementar busca semantica com filtragem de metadados e `ChatService` para fornecer contexto recuperado ao Gemini, com citacoes das fontes.
