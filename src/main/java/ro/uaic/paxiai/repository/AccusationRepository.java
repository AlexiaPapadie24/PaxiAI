package ro.uaic.paxiai.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.uaic.paxiai.model.Accusation;

import java.util.List;

public interface AccusationRepository extends JpaRepository<Accusation, Long> {

    List<Accusation> findByAgreementIdOrderByCreatedAtDesc(Long agreementId);

    void deleteByAgreementId(Long agreementId);
}
