package br.com.projetos.femacalouros.knowledge.ingestion;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

/**
 * Sincroniza documentos aprovados com o pgvector.
 *
 * O ID vetorial e deterministico (UUID), enquanto o ID institucional original
 * continua no metadata. Assim, reimportacoes fazem upsert, e nao duplicatas.
 *
 * A sincronizacao e explicita: nao roda automaticamente ao iniciar o backend.
 */
@Service
public class DocumentIngestionService {

    private static final String ID_NAMESPACE = "fema-calouros:knowledge:v1:";

    private final KnowledgeDocumentLoader loader;
    private final VectorStore vectorStore;

    public DocumentIngestionService(KnowledgeDocumentLoader loader, VectorStore vectorStore) {
        this.loader = loader;
        this.vectorStore = vectorStore;
    }

    public IngestionResult ingestPublished() {
        List<Document> sourceDocuments = loader.loadAll();
        List<String> revokedIds = new ArrayList<>();
        List<Document> approvedDocuments = new ArrayList<>();

        for (Document source : sourceDocuments) {
            boolean published = Boolean.TRUE.equals(source.getMetadata().get("publicado"));
            if (published) {
                approvedDocuments.add(toVectorDocument(source));
            }
            else {
                // Se um documento antes publicado foi revogado, remove sua versao
                // previamente indexada para nao aparecer mais nas buscas.
                revokedIds.add(stableVectorId(source.getId()));
            }
        }

        if (!revokedIds.isEmpty()) {
            vectorStore.delete(revokedIds);
        }
        if (!approvedDocuments.isEmpty()) {
            // O PgVectorStore 2.0.1 usa ON CONFLICT(id) DO UPDATE.
            vectorStore.add(approvedDocuments);
        }

        return new IngestionResult(approvedDocuments.size(), revokedIds.size());
    }

    private static Document toVectorDocument(Document source) {
        Map<String, Object> metadata = new java.util.LinkedHashMap<>(source.getMetadata());
        metadata.put("knowledgeId", source.getId());

        return Document.builder()
                .id(stableVectorId(source.getId()))
                .text(source.getText())
                .metadata(metadata)
                .build();
    }

    static String stableVectorId(String knowledgeId) {
        return UUID.nameUUIDFromBytes((ID_NAMESPACE + knowledgeId).getBytes(StandardCharsets.UTF_8))
                .toString();
    }

    public record IngestionResult(int indexed, int withdrawn) { }
}
