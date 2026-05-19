package com.perfscope.server.parser;

import java.util.ArrayList;
import java.util.List;

public class MethodInfo {

    private String name;
    private String returnType;
    private List<ParamInfo> parameters;
    private List<String> modifiers;
    private List<AnnotationInfo> annotations;
    private int startLine;
    private int endLine;
    private int lineCount;
    private int complexity;
    private boolean isConstructor;

    public MethodInfo() {
        this.parameters = new ArrayList<>();
        this.modifiers = new ArrayList<>();
        this.annotations = new ArrayList<>();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getReturnType() {
        return returnType;
    }

    public void setReturnType(String returnType) {
        this.returnType = returnType;
    }

    public List<ParamInfo> getParameters() {
        return parameters;
    }

    public void setParameters(List<ParamInfo> parameters) {
        this.parameters = parameters != null ? parameters : new ArrayList<>();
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

    public int getStartLine() {
        return startLine;
    }

    public void setStartLine(int startLine) {
        this.startLine = startLine;
    }

    public int getEndLine() {
        return endLine;
    }

    public void setEndLine(int endLine) {
        this.endLine = endLine;
    }

    public int getLineCount() {
        return lineCount;
    }

    public void setLineCount(int lineCount) {
        this.lineCount = lineCount;
    }

    public int getComplexity() {
        return complexity;
    }

    public void setComplexity(int complexity) {
        this.complexity = complexity;
    }

    public boolean isConstructor() {
        return isConstructor;
    }

    public void setConstructor(boolean constructor) {
        isConstructor = constructor;
    }
}
