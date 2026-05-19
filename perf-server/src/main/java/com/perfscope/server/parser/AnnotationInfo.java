package com.perfscope.server.parser;

import java.util.HashMap;
import java.util.Map;

public class AnnotationInfo {

    private String name;
    private Map<String, String> parameters;
    private String rawText;

    public AnnotationInfo() {
        this.parameters = new HashMap<>();
    }

    public AnnotationInfo(String name, Map<String, String> parameters, String rawText) {
        this.name = name;
        this.parameters = parameters != null ? parameters : new HashMap<>();
        this.rawText = rawText;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Map<String, String> getParameters() {
        return parameters;
    }

    public void setParameters(Map<String, String> parameters) {
        this.parameters = parameters != null ? parameters : new HashMap<>();
    }

    public String getRawText() {
        return rawText;
    }

    public void setRawText(String rawText) {
        this.rawText = rawText;
    }
}
