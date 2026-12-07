package br.com.projetos.femacalouros.knowledge.ingestion;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.ai.document.Document;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Converte a base institucional em documentos para a futura etapa de RAG.
 * Esta classe nao grava vetores nem envia conteudo para modelos externos.
 */
@Component
public class KnowledgeDocumentLoader {

    private static final String KNOWLEDGE_PATTERN =
            "classpath*:br/com/projetos/femacalouros/knowledge/**/*.json";

    private final JsonMapper jsonMapper;
    private final ResourcePatternResolver resourceResolver;

    public KnowledgeDocumentLoader(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
        this.resourceResolver = new PathMatchingResourcePatternResolver();
    }

    /** Leitura para revisao e testes. Inclui rascunhos ainda nao publicados. */
    public List<Document> loadAll() {
        try {
            Resource[] resources = resourceResolver.getResources(KNOWLEDGE_PATTERN);
            Arrays.sort(resources, Comparator.comparing(Resource::getDescription));

            if (resources.length == 0) {
                throw new IllegalStateException("Nenhum arquivo JSON da base de conhecimento foi encontrado no classpath.");
            }

            List<Document> documents = new ArrayList<>();
            Set<String> ids = new HashSet<>();

            for (Resource resource : resources) {
                Document document = readDocument(resource);
                if (!ids.add(document.getId())) {
                    throw new IllegalStateException("ID duplicado na base de conhecimento: " + document.getId());
                }
                documents.add(document);
            }
            return List.copyOf(documents);
        }
        catch (IOException e) {
            throw new IllegalStateException("Nao foi possivel localizar os JSONs da base de conhecimento.", e);
        }
    }

    /** Somente documentos aprovados podem ser usados para respostas publicas. */
    public List<Document> loadPublished() {
        return loadAll().stream()
                .filter(document -> Boolean.TRUE.equals(document.getMetadata().get("publicado")))
                .toList();
    }

    private Document readDocument(Resource resource) {
        try (InputStream input = resource.getInputStream()) {
            JsonNode root = jsonMapper.readTree(input);
            if (root == null || !root.isObject()) {
                throw new IllegalArgumentException("O conteudo deve ser um objeto JSON.");
            }

            String id = requiredText(root, "id");
            String titulo = requiredText(root, "titulo");
            JsonNode publication = root.path("publicado");
            if (!publication.isBoolean()) {
                throw new IllegalArgumentException("O campo 'publicado' deve ser booleano: " + id);
            }

            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("id", id);
            metadata.put("titulo", titulo);
            metadata.put("categoria", textOrEmpty(root.path("categoria")));
            metadata.put("sistema", textOrEmpty(root.path("sistema")));
            metadata.put("fonte", textOrEmpty(root.path("fonte").path("titulo")));
            metadata.put("url", sourceUrl(root));
            metadata.put("arquivo", resource.getFilename());
            metadata.put("publicado", publication.booleanValue());

            StringBuilder text = new StringBuilder();
            for (Map.Entry<String, JsonNode> entry : root.properties()) {
                if (!"id".equals(entry.getKey()) && !"publicado".equals(entry.getKey())) {
                    appendContent(text, entry.getKey(), entry.getValue());
                }
            }

            return Document.builder()
                    .id(id)
                    .text(text.toString().trim())
                    .metadata(metadata)
                    .build();
        }
        catch (Exception e) {
            throw new IllegalStateException("Falha ao processar o arquivo: " + resource.getDescription(), e);
        }
    }

    private static String requiredText(JsonNode root, String field) {
        String value = textOrEmpty(root.path(field));
        if (value.isBlank()) {
            throw new IllegalArgumentException("Campo obrigatorio ausente ou vazio: " + field);
        }
        return value;
    }

    private static String textOrEmpty(JsonNode node) {
        return node != null && node.isTextual() ? node.asText().trim() : "";
    }

    private static String sourceUrl(JsonNode root) {
        JsonNode links = root.path("links");
        if (links.isArray()) {
            for (JsonNode link : links) {
                String url = textOrEmpty(link.path("url"));
                if (!url.isBlank()) {
                    return url;
                }
            }
        }
        return textOrEmpty(root.path("fonte").path("url"));
    }

    private static void appendContent(StringBuilder output, String key, JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return;
        }
        if (node.isObject()) {
            for (Map.Entry<String, JsonNode> entry : node.properties()) {
                appendContent(output, key + "." + entry.getKey(), entry.getValue());
            }
        }
        else if (node.isArray()) {
            int index = 1;
            for (JsonNode item : node) {
                appendContent(output, key + "[" + index++ + "]", item);
            }
        }
        else {
            output.append(key).append(": ").append(node.asText()).append('\n');
        }
    }
}
