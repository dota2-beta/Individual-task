package com.abs.model;

public record Template(int id, String title, String filePath, String extension, String metadataJson) {
    @Override
    public String toString() {
        return title + " (." + extension + ")";
    }
}