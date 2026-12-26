package ro.uaic.paxiai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClient;
import ro.uaic.paxiai.util.HashEmbedder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Vorbeste cu un API de LLM in format OpenAI, de exemplu Gemini.
 * Furnizorul se alege din application.properties.
 * Fara cheie merge in modul DEMO, cu raspunsuri de exemplu.
 */
@Service
public class LlmService {

    private final RestClient http;
    private final ObjectMapper mapper;
    private final String apiKey;
    private final String model;
    private final String embeddingModel;

    public LlmService(ObjectMapper mapper,
                      @Value("${paxiai.llm.base-url}") String baseUrl,
                      @Value("${paxiai.llm.api-key}") String apiKey,
                      @Value("${paxiai.llm.model}") String model,
                      @Value("${paxiai.llm.embedding-model}") String embeddingModel) {
        this.mapper = mapper;
        this.apiKey = apiKey;
        this.model = model;
        this.embeddingModel = embeddingModel;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(120_000);
        this.http = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
    }

    public boolean isDemo() {
        return apiKey == null || apiKey.isBlank();
    }

    /**
     * Trimite un prompt si intoarce raspunsul ca JSON
     * task e numele functiei, folosit la raspunsurile demo.
     */
    public JsonNode askJson(String task, String systemPrompt, String userText) {
        if (isDemo()) {
            return readDemo(task);
        }
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.1,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userText)));

        String response = post("/chat/completions", body);
        String content = parse(response).path("choices").path(0).path("message").path("content").asText();
        return parse(cleanJson(content));
    }

    /**transforma textele in embeddings, adica liste de numere*/
    public List<double[]> embed(List<String> texts) {
        List<double[]> result = new ArrayList<>();
        if (isDemo()) {
            for (String t : texts) result.add(HashEmbedder.embed(t));
            return result;
        }
        for (int i = 0; i < texts.size(); i += 100) {     // maxim 100 de texte pe cerere
            List<String> batch = texts.subList(i, Math.min(i + 100, texts.size()));
            Map<String, Object> body = Map.of("model", embeddingModel, "input", batch);
            String response = post("/embeddings", body);
            for (JsonNode item : parse(response).path("data")) {
                JsonNode numbers = item.path("embedding");
                double[] vector = new double[numbers.size()];
                for (int j = 0; j < vector.length; j++) vector[j] = numbers.get(j).asDouble();
                result.add(vector);
            }
        }
        return result;
    }

    /**
     * Trimite o cerere POST. Planul gratuit are limita mica,
     * deci la erorile 429 si 503 asteapta si incearca din nou, maxim 4 ori
     */
    private String post(String path, Object body) {
        for (int attempt = 1; ; attempt++) {
            try {
                return http.post().uri(path).body(body).retrieve().body(String.class);
            } catch (RestClientResponseException e) {
                int code = e.getStatusCode().value();
                boolean canRetry = (code == 429 || code == 503) && attempt < 4;
                if (!canRetry) throw e;
                try {
                    Thread.sleep(attempt * 10_000L);     // asteapta 10, 20, 30 secunde
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    private String cleanJson(String text) {
        String t = text.trim();
        if (t.startsWith("```")) {
            t = t.replaceFirst("^```[a-zA-Z]*\\s*", "").replaceFirst("\\s*```$", "");
        }
        return t;
    }

    private JsonNode readDemo(String task) {
        try {
            return mapper.readTree(new ClassPathResource("demo/" + task + ".json").getInputStream());
        } catch (Exception e) {
            throw new IllegalStateException("Cannot read the demo file for " + task, e);
        }
    }

    private JsonNode parse(String json) {
        try {
            return mapper.readTree(json);
        } catch (Exception e) {
            throw new IllegalStateException("The answer is not valid JSON: " + json, e);
        }
    }
}
