package com.perfscope.server.parser;

import java.util.ArrayList;
import java.util.List;

public class FieldInfo {

    private String name;
    private String type;
    private List<String> modifiers;
    private List<AnnotationInfo> annotations;

    public FieldInfo() {
        this.modifiers = new ArrayList<>();
        this.annotations = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public List<String> getModifiers() {
        return modifiers;
    }

    public void setModifiers(List<String> modifiers) {
        this.modifiers = modifiers != null ? modifiers : new ArrayList<>();
    }

    public List<AnnotationInfo> getAnnotations() {
        return annotations;
    }

    public void setAnnotations(List<AnnotationInfo> annotations) {
        this.annotations = annotations != null ? annotations : new ArrayList<>();
    }
}
