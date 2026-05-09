package com.abs.service;

import com.abs.model.Participant;
import com.abs.model.Template;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Iterator;
import java.util.Map;

public class ImageGenerator implements DocumentGenerator {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void generate(Template template, Participant p, String outputPath) throws Exception {
        BufferedImage img = ImageIO.read(new File(template.filePath()));
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.BLACK);

        // Читаем метаданные: {"fio": {"x": 10, "y": 20, "size": 30}, "date": {...}}
        JsonNode config = mapper.readTree(template.metadataJson());

        // Проходим по всем полям, описанным в конфиге шаблона
        Iterator<Map.Entry<String, JsonNode>> fields = config.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            String key = entry.getKey(); // Например, "fio"
            JsonNode settings = entry.getValue();

            String textToWrite = p.get(key);
            if (!textToWrite.isEmpty()) {
                int fontSize = settings.has("size") ? settings.get("size").asInt() : 25;
                g.setFont(new Font("Arial", Font.PLAIN, fontSize));

                g.drawString(textToWrite,
                        settings.get("x").asInt(),
                        settings.get("y").asInt());
            }
        }

        g.dispose();
        ImageIO.write(img, template.extension(), new File(outputPath));
    }
}
