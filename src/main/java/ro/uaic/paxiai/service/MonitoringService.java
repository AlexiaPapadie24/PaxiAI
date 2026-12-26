package ro.uaic.paxiai.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.uaic.paxiai.model.Agreement;
import ro.uaic.paxiai.model.ObligationCheck;
import ro.uaic.paxiai.repository.AgreementRepository;
import ro.uaic.paxiai.repository.ObligationCheckRepository;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**salveaza ce alege utilizatorul: data de start si statusul obligatiilor */
@Service
public class MonitoringService {

    private static final List<String> STATUSES = List.of("DONE", "PENDING", "VIOLATED");

    private final AgreementRepository agreements;
    private final ObligationCheckRepository checks;

    public MonitoringService(AgreementRepository agreements, ObligationCheckRepository checks) {
        this.agreements = agreements;
        this.checks = checks;
    }

    /**data vine ca text, de ex 2020-11-10. Daca e goala, se sterge */
    public void setStartDate(Long agreementId, String date) {
        Agreement agreement = agreements.findById(agreementId).orElseThrow();
        try {
            agreement.setStartDate(date == null || date.isBlank() ? null : LocalDate.parse(date));
        } catch (DateTimeParseException e) {
            return;                     // data gresita, nu schimbam nimic
        }
        agreements.save(agreement);
    }

    public void setStatus(Long agreementId, int obligationIndex, String status) {
        if (!STATUSES.contains(status)) return;
        ObligationCheck check = checks.findByAgreementIdAndObligationIndex(agreementId, obligationIndex)
                .orElseGet(() -> new ObligationCheck(agreementId, obligationIndex));
        check.setStatus(status);
        checks.save(check);
    }

    /**statusul fiecarei obligatii. Cele fara status sunt PENDING */
    public Map<Integer, String> statuses(Long agreementId) {
        Map<Integer, String> result = new HashMap<>();
        for (ObligationCheck c : checks.findByAgreementId(agreementId)) {
            result.put(c.getObligationIndex(), c.getStatus());
        }
        return result;
    }

    @Transactional
    public void deleteAll(Long agreementId) {
        checks.deleteByAgreementId(agreementId);
    }
}
