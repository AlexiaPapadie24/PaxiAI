package ro.uaic.paxiai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.uaic.paxiai.model.Accusation;
import ro.uaic.paxiai.model.AccusationResult;
import ro.uaic.paxiai.model.AccusationView;
import ro.uaic.paxiai.model.Agreement;
import ro.uaic.paxiai.model.Analysis;
import ro.uaic.paxiai.repository.AccusationRepository;
import ro.uaic.paxiai.repository.AgreementRepository;
import ro.uaic.paxiai.repository.ObligationCheckRepository;
import ro.uaic.paxiai.util.ClauseSplitter;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**analizeaza acordul si verifica acuzatiile */
@Service
public class AnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AnalysisService.class);

    private final LlmService llm;
    private final ChromaService chroma;
    private final AgreementRepository agreements;
    private final AccusationRepository accusations;
    private final ObligationCheckRepository checks;
    private final ObjectMapper mapper;
    private final int maxChars;

    public AnalysisService(LlmService llm, ChromaService chroma,
                           AgreementRepository agreements, AccusationRepository accusations,
                           ObligationCheckRepository checks,
                           ObjectMapper mapper, @Value("${paxiai.llm.max-chars}") int maxChars) {
        this.llm = llm;
        this.chroma = chroma;
        this.agreements = agreements;
        this.accusations = accusations;
        this.checks = checks;
        this.mapper = mapper;
        this.maxChars = maxChars;
    }

    //acorduri 

    public List<Agreement> findAll() {
        return agreements.findAllByOrderByUploadedAtDesc();
    }

    public Optional<Agreement> find(Long id) {
        return agreements.findById(id);
    }

    @Transactional
    public void delete(Long id) {
        accusations.deleteByAgreementId(id);
        checks.deleteByAgreementId(id);
        agreements.deleteById(id);
        chroma.delete(id);
    }

    /**salveaza acordul, il analizeaza si pune clauzele in ChromaDB */
    public Agreement createAndAnalyze(String title, String fileName, String text) {
        Agreement agreement = new Agreement();
        agreement.setTitle(title);
        agreement.setFileName(fileName);
        agreement.setText(text);

        try {
            Analysis analysis = analyze(text);
            agreement.setAnalysisJson(toJson(analysis));
            agreement.setClarityScore(analysis.clarityScore());
            agreement.setStatus("DONE");
        } catch (Exception e) {
            log.error("Analysis failed", e);
            agreement.setStatus("FAILED");
            agreement.setErrorMessage(e.getMessage());
        }

        agreement = agreements.save(agreement);
        if (agreement.isDone()) {
            indexClauses(agreement);
        }
        return agreement;
    }

    /** citeste analiza salvata, null daca a esuat */
    public Analysis readAnalysis(Agreement agreement) {
        if (!agreement.isDone()) {
            return null;
        }
        try {
            return mapper.readValue(agreement.getAnalysisJson(), Analysis.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Saved analysis is not valid", e);
        }
    }

    //extragere, probleme, scor
    private Analysis analyze(String fullText) {
        String text = fullText.length() > maxChars ? fullText.substring(0, maxChars) : fullText;
        String user = "AGREEMENT TEXT:\n" + text;

        JsonNode extraction = llm.askJson("extraction", Prompts.EXTRACTION, user);
        JsonNode issues = llm.askJson("issues", Prompts.ISSUES, user);
        JsonNode score = llm.askJson("score", Prompts.SCORE, user);

        // scorurile raman intre 0 si 100
        List<Analysis.Criterion> criteria = new ArrayList<>();
        int sum = 0;
        for (Analysis.Criterion c : readList(score.path("criteria"), new TypeReference<List<Analysis.Criterion>>() { })) {
            int value = Math.max(0, Math.min(100, c.score()));
            criteria.add(new Analysis.Criterion(c.name(), value, c.comment()));
            sum += value;
        }

        // scorul final e media criteriilor
        int clarity = criteria.isEmpty() ? 0 : (int) Math.round((double) sum / criteria.size());

        return new Analysis(
                readList(extraction.path("obligations"), new TypeReference<List<Analysis.Obligation>>() { }),
                readList(extraction.path("exceptions"), new TypeReference<List<Analysis.ExceptionItem>>() { }),
                readList(extraction.path("verification"), new TypeReference<List<Analysis.VerificationItem>>() { }),
                readList(issues.path("issues"), new TypeReference<List<Analysis.Issue>>() { }),
                criteria,
                score.path("summary").asText(""),
                clarity);
    }

    // imparte acordul in clauze si le pune in ChromaDB
    private void indexClauses(Agreement agreement) {
        try {
            List<String> clauses = ClauseSplitter.split(agreement.getText());
            chroma.index(agreement.getId(), clauses, llm.embed(clauses));
        } catch (Exception e) {
            log.warn("Could not store the clauses in ChromaDB: {}", e.getMessage());
        }
    }

    //acuzatii

    public List<AccusationView> findAccusations(Long agreementId) {
        List<AccusationView> views = new ArrayList<>();
        for (Accusation a : accusations.findByAgreementIdOrderByCreatedAtDesc(agreementId)) {
            views.add(new AccusationView(a.getText(), a.getCreatedAtText(), readResult(a.getResultJson())));
        }
        return views;
    }

    /**gasim clauzele apropiate de acuzatie, apoi intrebam modelul */
    public void checkAccusation(Agreement agreement, String claim) {
        List<String> clauses = findClauses(agreement, claim);

        StringBuilder user = new StringBuilder("ACCUSATION:\n").append(claim).append("\n\nCLAUSES:\n");
        for (int i = 0; i < clauses.size(); i++) {
            user.append('[').append(i + 1).append("] ").append(clauses.get(i)).append("\n\n");
        }

        JsonNode answer = llm.askJson("accusation", Prompts.ACCUSATION, user.toString());
        AccusationResult result = mapper.convertValue(answer, AccusationResult.class);

        if (llm.isDemo()) {
            // in demo verdictul e doar exemplu, clauzele sunt reale
            List<String> shown = new ArrayList<>();
            for (int i = 0; i < clauses.size() && i < 2; i++) {
                String c = clauses.get(i);
                shown.add(c.length() > 300 ? c.substring(0, 300) + "..." : c);
            }
            result = new AccusationResult(result.verdict(), result.reasoning(), shown, result.missingEvidence());
        }

        Accusation accusation = new Accusation();
        accusation.setAgreementId(agreement.getId());
        accusation.setText(claim);
        accusation.setResultJson(toJson(result));
        accusations.save(accusation);
    }

    // intai ChromaDB, daca nu ruleaza cautam dupa cuvinte
    private List<String> findClauses(Agreement agreement, String claim) {
        try {
            double[] query = llm.embed(List.of(claim)).get(0);
            List<String> found = chroma.search(agreement.getId(), query, 4);
            if (!found.isEmpty()) {
                return found;
            }
        } catch (Exception e) {
            log.warn("ChromaDB search failed, using keyword search: {}", e.getMessage());
        }
        return ClauseSplitter.topByKeywords(ClauseSplitter.split(agreement.getText()), claim, 4);
    }

    //ajutatoare 

    private AccusationResult readResult(String json) {
        try {
            return mapper.readValue(json, AccusationResult.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Saved result is not valid", e);
        }
    }

    private <T> List<T> readList(JsonNode node, TypeReference<List<T>> type) {
        if (node == null || !node.isArray()) {
            return List.of();
        }
        return mapper.convertValue(node, type);
    }

    private String toJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
