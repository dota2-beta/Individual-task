package com.abs.service;

import com.abs.model.Participant;
import com.abs.model.Template;

public interface DocumentGenerator {
    void generate(Template template, Participant p, String outputPath) throws Exception;
}