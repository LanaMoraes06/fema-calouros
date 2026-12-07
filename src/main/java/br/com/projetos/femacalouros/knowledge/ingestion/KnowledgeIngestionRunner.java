package br.com.projetos.femacalouros.knowledge.ingestion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Executa a sincronizacao apenas quando explicitamente habilitada.
 * A inicializacao normal da aplicacao nao reprocessa embeddings.
 */
@Component
@ConditionalOnProperty(prefix = "fema.knowledge.ingestion", name = "enabled", havingValue = "true")
public class KnowledgeIngestionRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeIngestionRunner.class);

    private final DocumentIngestionService ingestionService;

    public KnowledgeIngestionRunner(DocumentIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @Override
    public void run(ApplicationArguments args) {
        var result = ingestionService.ingestPublished();
        log.info("Base sincronizada: {} documentos aprovados indexados; {} IDs de rascunhos removidos (quando presentes).",
                result.indexed(), result.withdrawn());
    }
}
