package ro.uaic.paxiai.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.uaic.paxiai.model.ObligationCheck;

import java.util.List;
import java.util.Optional;

public interface ObligationCheckRepository extends JpaRepository<ObligationCheck, Long> {

    List<ObligationCheck> findByAgreementId(Long agreementId);

    Optional<ObligationCheck> findByAgreementIdAndObligationIndex(Long agreementId, int obligationIndex);

    void deleteByAgreementId(Long agreementId);
}
