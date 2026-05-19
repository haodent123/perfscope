package com.perfscope.server.parser;

import java.util.ArrayList;
import java.util.List;

public class SqlInfo {

    private String sqlText;
    private String sqlType;
    private List<String> tableNames;
    private String source;
    private int lineNumber;
    private boolean hasWhere;
    private boolean hasLimit;
    private int joinCount;
    private boolean parameterized;
    private String rawJavaCode;

    public SqlInfo() {
        this.tableNames = new ArrayList<>();
    }

    public String getSqlText() {
        return sqlText;
    }

    public void setSqlText(String sqlText) {
        this.sqlText = sqlText;
    }

    public String getSqlType() {
        return sqlType;
    }

    public void setSqlType(String sqlType) {
        this.sqlType = sqlType;
    }

    public List<String> getTableNames() {
        return tableNames;
    }

    public void setTableNames(List<String> tableNames) {
        this.tableNames = tableNames != null ? tableNames : new ArrayList<>();
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(int lineNumber) {
        this.lineNumber = lineNumber;
    }

    public boolean isHasWhere() {
        return hasWhere;
    }

    public void setHasWhere(boolean hasWhere) {
        this.hasWhere = hasWhere;
    }

    public boolean isHasLimit() {
        return hasLimit;
    }

    public void setHasLimit(boolean hasLimit) {
        this.hasLimit = hasLimit;
    }

    public int getJoinCount() {
        return joinCount;
    }

    public void setJoinCount(int joinCount) {
        this.joinCount = joinCount;
    }

    public boolean isParameterized() {
        return parameterized;
    }

    public void setParameterized(boolean parameterized) {
        this.parameterized = parameterized;
    }

    public String getRawJavaCode() {
        return rawJavaCode;
    }

    public void setRawJavaCode(String rawJavaCode) {
        this.rawJavaCode = rawJavaCode;
    }
}
