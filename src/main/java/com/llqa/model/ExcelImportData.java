package com.llqa.model;

public class ExcelImportData {
    private Long id;
    private String imageName;
    private String content;
    private String placement;
    private String symbolCombinationFunction;
    private String engravingDetail;
    private Boolean hasFont;
    private Boolean containsTaoistCulture;
    private Boolean containsRedCulture;
    private String imagePath;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getImageName() { return imageName; }
    public void setImageName(String v) { this.imageName = v; }
    public String getContent() { return content; }
    public void setContent(String v) { this.content = v; }
    public String getPlacement() { return placement; }
    public void setPlacement(String v) { this.placement = v; }
    public String getSymbolCombinationFunction() { return symbolCombinationFunction; }
    public void setSymbolCombinationFunction(String v) { this.symbolCombinationFunction = v; }
    public String getEngravingDetail() { return engravingDetail; }
    public void setEngravingDetail(String v) { this.engravingDetail = v; }
    public Boolean getHasFont() { return hasFont; }
    public void setHasFont(Boolean v) { this.hasFont = v; }
    public Boolean getContainsTaoistCulture() { return containsTaoistCulture; }
    public void setContainsTaoistCulture(Boolean v) { this.containsTaoistCulture = v; }
    public Boolean getContainsRedCulture() { return containsRedCulture; }
    public void setContainsRedCulture(Boolean v) { this.containsRedCulture = v; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String v) { this.imagePath = v; }
}
