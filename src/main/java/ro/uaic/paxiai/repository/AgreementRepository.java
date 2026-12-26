package ro.uaic.paxiai.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.uaic.paxiai.model.Agreement;

import java.util.List;

public interface AgreementRepository extends JpaRepository<Agreement, Long> {

    List<Agreement> findAllByOrderByUploadedAtDesc();
}
