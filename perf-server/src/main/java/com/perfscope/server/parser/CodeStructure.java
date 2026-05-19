package com.perfscope.server.parser;

import java.util.ArrayList;
import java.util.List;

public class CodeStructure {

    private String packageName;
    private String className;
    private String classType;
    private String superclass;
    private List<String> interfaces;
    private String layer;
    private int totalLines;
    private List<MethodInfo> methods;
    private List<FieldInfo> fields;
    private List<AnnotationInfo> annotations;
    private List<SqlInfo> sqlStatements;
    private List<String> imports;
    private boolean degraded;
    private String parseError;
    private List<String> staticCheckWarnings;

    public CodeStructure() {
        this.interfaces = new ArrayList<>();
        this.methods = new ArrayList<>();
        this.fields = new ArrayList<>();
        this.annotations = new ArrayList<>();
        this.sqlStatements = new ArrayList<>();
        this.imports = new ArrayList<>();
        this.staticCheckWarnings = new ArrayList<>();
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getClassType() {
        return classType;
    }

    public void setClassType(String classType) {
        this.classType = classType;
    }

    public String getSuperclass() {
        return superclass;
    }

    public void setSuperclass(String superclass) {
        this.superclass = superclass;
    }

    public List<String> getInterfaces() {
        return interfaces;
    }

    public void setInterfaces(List<String> interfaces) {
        this.interfaces = interfaces != null ? interfaces : new ArrayList<>();
    }

    public String getLayer() {
        return layer;
    }

    public void setLayer(String layer) {
        this.layer = layer;
    }

    public int getTotalLines() {
        return totalLines;
    }

    public void setTotalLines(int totalLines) {
        this.totalLines = totalLines;
    }

    public List<MethodInfo> getMethods() {
        return methods;
    }

    public void setMethods(List<MethodInfo> methods) {
        this.methods = methods != null ? methods : new ArrayList<>();
    }

    public List<FieldInfo> getFields() {
        return fields;
    }

    public void setFields(List<FieldInfo> fields) {
        this.fields = fields != null ? fields : new ArrayList<>();
    }

    public List<AnnotationInfo> getAnnotations() {
        return annotations;
    }

    public void setAnnotations(List<AnnotationInfo> annotations) {
        this.annotations = annotations != null ? annotations : new ArrayList<>();
    }

    public List<SqlInfo> getSqlStatements() {
        return sqlStatements;
    }

    public void setSqlStatements(List<SqlInfo> sqlStatements) {
        this.sqlStatements = sqlStatements != null ? sqlStatements : new ArrayList<>();
    }

    public List<String> getImports() {
        return imports;
    }

    public void setImports(List<String> imports) {
        this.imports = imports != null ? imports : new ArrayList<>();
    }

    public boolean isDegraded() {
        return degraded;
    }

    public void setDegraded(boolean degraded) {
        this.degraded = degraded;
    }

    public String getParseError() {
        return parseError;
    }

    public void setParseError(String parseError) {
        this.parseError = parseError;
    }

    public List<String> getStaticCheckWarnings() {
        return staticCheckWarnings;
    }

    public void setStaticCheckWarnings(List<String> staticCheckWarnings) {
        this.staticCheckWarnings = staticCheckWarnings != null ? staticCheckWarnings : new ArrayList<>();
    }
}
