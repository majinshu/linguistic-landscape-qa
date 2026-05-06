package com.llqa.model;

public class TranslationCache {
    private Long id;
    private String sourceHash;
    private String sourceText;
    private String targetLang;
    private String translatedText;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSourceHash() { return sourceHash; }
    public void setSourceHash(String sourceHash) { this.sourceHash = sourceHash; }
    public String getSourceText() { return sourceText; }
    public void setSourceText(String sourceText) { this.sourceText = sourceText; }
    public String getTargetLang() { return targetLang; }
    public void setTargetLang(String targetLang) { this.targetLang = targetLang; }
    public String getTranslatedText() { return translatedText; }
    public void setTranslatedText(String translatedText) { this.translatedText = translatedText; }
}
