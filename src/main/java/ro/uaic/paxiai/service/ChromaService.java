package ro.uaic.paxiai.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pastreaza clauzele unui acord in ChromaDB si gaseste clauzele
 * cele mai apropiate de o acuzatie. Foloseste API-ul REST
 */
@Service
public class ChromaService {

    private static final String COLLECTIONS =
            "/api/v2/tenants/default_tenant/databases/default_database/collections";

    private final RestClient http;

    public ChromaService(@Value("${paxiai.chroma.url}") String url) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3_000);
        factory.setReadTimeout(30_000);
        this.http = RestClient.builder().requestFactory(factory).baseUrl(url).build();
    }

    /** salveaza clauzele, colectia veche se sterge intai */
    public void index(Long agreementId, List<String> clauses, List<double[]> embeddings) {
        delete(agreementId);

        String collectionId = createCollection(agreementId);
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < clauses.size(); i++) ids.add("clause-" + i);

        Map<String, Object> body = Map.of(
                "ids", ids,
                "documents", clauses,
                "embeddings", embeddings);
        http.post().uri(COLLECTIONS + "/" + collectionId + "/add").body(body).retrieve().toBodilessEntity();
    }

    /**intoarce cele mai apropiate n clauze */
    public List<String> search(Long agreementId, double[] queryEmbedding, int n) {
        String collectionId = createCollection(agreementId);     // colectia exista deja
        Map<String, Object> body = Map.of(
                "query_embeddings", List.of(queryEmbedding),
                "n_results", n,
                "include", List.of("documents"));

        JsonNode answer = http.post().uri(COLLECTIONS + "/" + collectionId + "/query")
                .body(body).retrieve().body(JsonNode.class);

        List<String> clauses = new ArrayList<>();
        if (answer != null) {
            for (JsonNode document : answer.path("documents").path(0)) {
                clauses.add(document.asText());
            }
        }
        return clauses;
    }

    /**sterge colectia unui acord */
    public void delete(Long agreementId) {
        try {
            http.delete().uri(COLLECTIONS + "/" + name(agreementId)).retrieve().toBodilessEntity();
        } catch (Exception ignored) {
            // nu exista colectia sau Chroma nu ruleaza
        }
    }

    // ia colectia existenta sau o creeaza
    private String createCollection(Long agreementId) {
        Map<String, Object> body = Map.of("name", name(agreementId), "get_or_create", true);
        JsonNode answer = http.post().uri(COLLECTIONS).body(body).retrieve().body(JsonNode.class);
        return answer.path("id").asText();
    }

    private String name(Long agreementId) {
        return "agreement-" + agreementId;
    }
}
