package ro.uaic.paxiai.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/**statusul unei obligatii: DONE, PENDING sau VIOLATED. */
@Entity
public class ObligationCheck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long agreementId;
    private int obligationIndex;        // pozitia obligatiei in lista
    private String status;

    protected ObligationCheck() { }

    public ObligationCheck(Long agreementId, int obligationIndex) {
        this.agreementId = agreementId;
        this.obligationIndex = obligationIndex;
        this.status = "PENDING";
    }

    public int getObligationIndex() { return obligationIndex; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
