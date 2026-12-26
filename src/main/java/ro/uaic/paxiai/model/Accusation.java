package ro.uaic.paxiai.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**o acuzatie scrisa de utilizator + rezultatul */
@Entity
public class Accusation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long agreementId;

    @Column(columnDefinition = "TEXT")
    private String text;

    @Column(columnDefinition = "TEXT")
    private String resultJson;          // rezultatul, salvat ca JSON

    private LocalDateTime createdAt = LocalDateTime.now();

    public String getCreatedAtText() {
        return createdAt.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm"));
    }

    public Long getId() { return id; }
    public Long getAgreementId() { return agreementId; }
    public void setAgreementId(Long agreementId) { this.agreementId = agreementId; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getResultJson() { return resultJson; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
