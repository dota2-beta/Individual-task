package com.abs.service;

import com.abs.model.Participant;
import com.abs.model.Template;
import org.apache.poi.xwpf.usermodel.*;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Map;

public class DocxGenerator implements DocumentGenerator {
    @Override
    public void generate(Template template, Participant p, String outputPath) throws Exception {
        try (InputStream is = new FileInputStream(template.filePath());
             XWPFDocument doc = new XWPFDocument(is)) {

            for (XWPFParagraph pr : doc.getParagraphs()) {
                replaceInParagraph(pr, p);
            }
            for (XWPFTable table : doc.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        for (XWPFParagraph pr : cell.getParagraphs()) {
                            replaceInParagraph(pr, p);
                        }
                    }
                }
            }

            try (FileOutputStream out = new FileOutputStream(outputPath)) {
                doc.write(out);
            }
        }
    }

    private void replaceInParagraph(XWPFParagraph pr, Participant p) {
        for (XWPFRun run : pr.getRuns()) {
            String text = run.getText(0);
            if (text != null && text.contains("{{")) {
                for (Map.Entry<String, String> entry : p.toMap().entrySet()) {
                    String placeholder = "{{" + entry.getKey() + "}}";
                    if (text.contains(placeholder)) {
                        text = text.replace(placeholder, entry.getValue());
                    }
                }
                run.setText(text, 0);
            }
        }
    }
}
