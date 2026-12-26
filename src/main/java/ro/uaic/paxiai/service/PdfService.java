package ro.uaic.paxiai.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import ro.uaic.paxiai.util.TextCleaner;

import java.io.IOException;

/**citeste textul din PDF cu PDFBox */
@Service
public class PdfService {

    public String extractText(MultipartFile file) throws IOException {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            String raw = new PDFTextStripper().getText(document);
            return TextCleaner.clean(raw);
        }
    }
}
