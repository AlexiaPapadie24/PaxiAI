package ro.uaic.paxiai.controller;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ro.uaic.paxiai.model.Agreement;
import ro.uaic.paxiai.model.Analysis;
import ro.uaic.paxiai.model.Monitor;
import ro.uaic.paxiai.service.MonitoringService;
import ro.uaic.paxiai.util.AirspaceFinder;
import ro.uaic.paxiai.util.Highlighter;
import ro.uaic.paxiai.service.AnalysisService;
import ro.uaic.paxiai.service.LlmService;
import ro.uaic.paxiai.service.PdfService;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**prima pagina si pagina acordului */
@Controller
public class AgreementController {

    private final AnalysisService analysisService;
    private final PdfService pdfService;
    private final LlmService llm;
    private final MonitoringService monitoring;

    public AgreementController(AnalysisService analysisService, PdfService pdfService, LlmService llm,
                               MonitoringService monitoring) {
        this.analysisService = analysisService;
        this.pdfService = pdfService;
        this.llm = llm;
        this.monitoring = monitoring;
    }

    @GetMapping("/")
    public String home(Model model) {
        List<Agreement> all = analysisService.findAll();
        model.addAttribute("agreements", all);
        model.addAttribute("total", all.size());
        model.addAttribute("demo", llm.isDemo());

        // media scorurilor si ultima analiza terminata
        int sum = 0;
        int finished = 0;
        Agreement latest = null;
        for (Agreement a : all) {
            if (!a.isDone()) continue;
            sum += a.getClarityScore();
            finished++;
            if (latest == null) latest = a;
        }
        model.addAttribute("average", finished == 0 ? 0 : Math.round((float) sum / finished));

        // cardul din mijloc arata ultima analiza
        if (latest != null) {
            Analysis analysis = analysisService.readAnalysis(latest);
            model.addAttribute("latest", latest);
            model.addAttribute("latestAnalysis", analysis);

            // prima ambiguitate, daca nu, prima problema
            Analysis.Issue topIssue = null;
            if (!analysis.ambiguousIssues().isEmpty()) topIssue = analysis.ambiguousIssues().get(0);
            else if (!analysis.issues().isEmpty()) topIssue = analysis.issues().get(0);
            model.addAttribute("latestIssue", topIssue);

            model.addAttribute("latestNoDate", analysis.obligations().size() - analysis.timeline().size());
        }
        return "index";
    }

    @PostMapping("/agreements")
    public String upload(@RequestParam("file") MultipartFile file,
                         @RequestParam(value = "title", required = false) String title,
                         RedirectAttributes redirect) {
        String fileName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        if (file.isEmpty() || !fileName.toLowerCase().endsWith(".pdf")) {
            redirect.addFlashAttribute("error", "Please choose a PDF file.");
            return "redirect:/";
        }

        try {
            String text = pdfService.extractText(file);
            if (text.isBlank()) {
                redirect.addFlashAttribute("error",
                        "No text was found in this PDF. It may be a scan; scanned PDFs are not supported yet.");
                return "redirect:/";
            }
            String name = (title == null || title.isBlank())
                    ? fileName.substring(0, fileName.length() - 4)
                    : title.strip();
            Agreement agreement = analysisService.createAndAnalyze(name, fileName, text);
            return "redirect:/agreements/" + agreement.getId();
        } catch (IOException e) {
            redirect.addFlashAttribute("error", "The PDF file could not be read.");
            return "redirect:/";
        }
    }

    @GetMapping("/agreements/{id}")
    public String show(@PathVariable Long id, Model model) {
        Agreement agreement = findOr404(id);
        model.addAttribute("agreement", agreement);
        Analysis analysis = analysisService.readAnalysis(agreement);
        model.addAttribute("analysis", analysis);
        if (analysis != null) {
            // frazele care se coloreaza in document
            List<String> quotes = new ArrayList<>();
            for (Analysis.Issue i : analysis.ambiguousIssues()) quotes.add(i.quote());
            model.addAttribute("documentHtml", Highlighter.toHtml(agreement.getText(), quotes));
            model.addAttribute("monitor", Monitor.build(analysis, agreement.getStartDate(),
                    monitoring.statuses(id), LocalDate.now()));
            model.addAttribute("airspace", AirspaceFinder.find(agreement.getText()));
        }
        model.addAttribute("accusations", analysisService.findAccusations(id));
        model.addAttribute("demo", llm.isDemo());
        return "agreement";
    }

    @PostMapping("/agreements/{id}/accusations")
    public String accuse(@PathVariable Long id, @RequestParam("text") String text) {
        Agreement agreement = findOr404(id);
        if (!text.isBlank()) {
            analysisService.checkAccusation(agreement, text.strip());
        }
        return "redirect:/agreements/" + id + "#accusations";
    }

    @PostMapping("/agreements/{id}/start-date")
    public String startDate(@PathVariable Long id, @RequestParam("date") String date) {
        findOr404(id);
        monitoring.setStartDate(id, date);
        return "redirect:/agreements/" + id + "#monitoring";
    }

    @PostMapping("/agreements/{id}/obligations/{index}/status")
    public String obligationStatus(@PathVariable Long id, @PathVariable int index,
                                   @RequestParam("status") String status) {
        findOr404(id);
        monitoring.setStatus(id, index, status);
        return "redirect:/agreements/" + id + "#monitoring";
    }

    @PostMapping("/agreements/{id}/delete")
    public String delete(@PathVariable Long id) {
        analysisService.delete(id);
        return "redirect:/";
    }

    private Agreement findOr404(Long id) {
        return analysisService.find(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agreement not found"));
    }
}
