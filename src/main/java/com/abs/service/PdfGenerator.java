package com.abs.service;

import com.abs.model.Participant;
import com.abs.model.Template;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.form.PDAcroForm;
import org.apache.pdfbox.pdmodel.interactive.form.PDField;

import java.io.File;

public class PdfGenerator implements DocumentGenerator {
    @Override
    public void generate(Template template, Participant p, String outputPath) throws Exception {
        try (PDDocument pdf = Loader.loadPDF(new File(template.filePath()))) {
            PDAcroForm acroForm = pdf.getDocumentCatalog().getAcroForm();

            if (acroForm != null) {
                acroForm.setNeedAppearances(true);

                for (PDField field : acroForm.getFields()) {
                    String fieldName = field.getPartialName();
                    String value = p.get(fieldName);

                    if (value != null && !value.isEmpty()) {
                        field.getCOSObject().setString(COSName.V, value);
                        field.setReadOnly(true);
                    }
                }
            }

            pdf.save(outputPath);
        }
    }
}