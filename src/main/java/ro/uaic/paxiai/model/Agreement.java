package ro.uaic.paxiai.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**un acord incarcat si rezultatul analizei lui */
@Entity
public class Agreement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String fileName;

    @Column(columnDefinition = "TEXT")
    private String text;                // textul din PDF

    @Column(columnDefinition = "TEXT")
    private String analysisJson;        // analiza, salvata ca JSON

    private Integer clarityScore;       // scorul de la 0 la 100
    private String status;              // DONE sau FAILED

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    private LocalDate startDate;       // data de start, aleasa de utilizator

    private LocalDateTime uploadedAt = LocalDateTime.now();

    public String getUploadedAtText() {
        return uploadedAt.format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm"));
    }

    /**clasa CSS pentru scor */
    public String getScoreClass() {
        if (clarityScore == null) return "low";
        if (clarityScore >= 75) return "good";
        if (clarityScore >= 50) return "mid";
        return "low";
    }

    public boolean isDone() {
        return "DONE".equals(status);
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getAnalysisJson() { return analysisJson; }
    public void setAnalysisJson(String analysisJson) { this.analysisJson = analysisJson; }
    public Integer getClarityScore() { return clarityScore; }
    public void setClarityScore(Integer clarityScore) { this.clarityScore = clarityScore; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    /**data ca text pentru formular, goala daca nu e aleasa*/
    public String getStartDateText() { return startDate == null ? "" : startDate.toString(); }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
}
