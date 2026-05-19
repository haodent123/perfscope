package com.perfscope.server.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class JavaSourceParser {

    private static final Logger logger = LoggerFactory.getLogger(JavaSourceParser.class);

    private final SourcePreprocessor preprocessor = new SourcePreprocessor();
    private final StaticChecks staticChecks = new StaticChecks();

    private static final Pattern PACKAGE_PATTERN = Pattern.compile("^\\s*package\\s+([\\w.]+)\\s*;", Pattern.MULTILINE);
    private static final Pattern IMPORT_PATTERN = Pattern.compile("^\\s*import\\s+(?:static\\s+)?([\\w.*]+)\\s*;", Pattern.MULTILINE);
    private static final Pattern CLASS_DECL_PATTERN = Pattern.compile(
        "(?:^|\\n|;)\\s*(?:(@\\w+(?:\\([^)]*\\))?\\s+)*?)" +
        "((?:public|protected|private)\\s+)?" +
        "(?:(abstract|final|static)\\s+)*?" +
        "\\b(class|interface|enum|@interface)\\b\\s+" +
        "(\\w+)(?:<[^>]*>)?" +
        "(?:\\s+extends\\s+([\\w.<>,\\s]+?))?" +
        "(?:\\s+implements\\s+([\\w.<>,\\s]+?))?" +
        "\\s*\\{"
    );
    private static final Pattern SIMPLE_METHOD_PATTERN = Pattern.compile(
        "^\\s*(?:(public|protected|private)\\s+)?(?:static\\s+)?(?:final\\s+)?(?:abstract\\s+)?(?:synchronized\\s+)?(?:native\\s+)?(?:<(?:[^<>]|<[^<>]*>)*>\\s+)?([\\w<>,?\\[\\]]+)\\s+(\\w+)\\s*\\(([^)]*)\\)"
    );
    private static final Pattern CONSTRUCTOR_PATTERN = Pattern.compile(
        "^\\s*(?:(public|protected|private)\\s+)?([\\w<>,?\\[\\]]+)\\s*\\(([^)]*)\\)"
    );
    private static final Pattern FIELD_PATTERN = Pattern.compile(
        "^\\s*(private|protected|public)(?:\\s+static)?(?:\\s+final)?(?:\\s+volatile)?(?:\\s+transient)?\\s+([\\w<>,?\\[\\]]+)\\s+(\\w+)\\s*[;=]"
    );
    private static final Pattern ANNOTATION_SIMPLE_PATTERN = Pattern.compile("^@(\\w+)");
    private static final Pattern SQL_ANNOTATION_PATTERN = Pattern.compile("@Sql\\s*\\(\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern SELECT_ANNOTATION_PATTERN = Pattern.compile("@Select\\s*\\(\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern INSERT_ANNOTATION_PATTERN = Pattern.compile("@Insert\\s*\\(\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern UPDATE_ANNOTATION_PATTERN = Pattern.compile("@Update\\s*\\(\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern DELETE_ANNOTATION_PATTERN = Pattern.compile("@Delete\\s*\\(\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern QUERY_ANNOTATION_PATTERN = Pattern.compile("@Query\\s*\\(\\s*(?:value\\s*=\\s*)?\"([^\"]+)\"\\s*\\)");
    private static final Pattern STRING_LITERAL_PATTERN = Pattern.compile("\"([^\"]{10,})\"");
    private static final Pattern SQL_EXEC_METHOD_PATTERN = Pattern.compile(
        "(?:findForJdbc|findBySql|findHql|executeSql|getCountForJdbc|findListbySql|createQuery|queryForList|queryForMap|queryForObject|queryForInt|execute|update|batchUpdate|executeQuery|executeUpdate|prepareStatement)\\s*\\("
    );
    private static final Pattern GENERIC_CONSTANT_PATTERN = Pattern.compile(
        "^\\s*(?:private|protected|public)?\\s*(?:static\\s+)?(?:final\\s+)?String\\s+\\w+\\s*=\\s*\"(SELECT|INSERT|UPDATE|DELETE|FROM|WHERE|JOIN|AND|OR|VALUES|SET)\\s*[\";]",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern COMPLEXITY_PATTERN_IF = Pattern.compile("\\bif\\b");
    private static final Pattern COMPLEXITY_PATTERN_ELSE_IF = Pattern.compile("\\belse\\s+if\\b");
    private static final Pattern COMPLEXITY_PATTERN_FOR = Pattern.compile("\\bfor\\b");
    private static final Pattern COMPLEXITY_PATTERN_WHILE = Pattern.compile("\\bwhile\\b");
    private static final Pattern COMPLEXITY_PATTERN_CASE = Pattern.compile("\\bcase\\b");
    private static final Pattern COMPLEXITY_PATTERN_CATCH = Pattern.compile("\\bcatch\\b");
    private static final Pattern COMPLEXITY_PATTERN_THROW = Pattern.compile("\\bthrow\\b");
    private static final Pattern COMPLEXITY_PATTERN_AND = Pattern.compile("&&");
    private static final Pattern COMPLEXITY_PATTERN_OR = Pattern.compile("\\|\\|");
    private static final Pattern COMPLEXITY_PATTERN_TERNARY = Pattern.compile("\\?(?!=)");
    private static final Pattern FROM_JOIN_TABLE_PATTERN = Pattern.compile("(?:FROM|JOIN)\\s+(\\w+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern INSERT_TABLE_PATTERN = Pattern.compile("INSERT\\s+INTO\\s+(\\w+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern UPDATE_TABLE_PATTERN = Pattern.compile("UPDATE\\s+(\\w+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern DELETE_TABLE_PATTERN = Pattern.compile("DELETE\\s+FROM\\s+(\\w+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ANNOTATION_KV_PATTERN = Pattern.compile("(\\w+)\\s*=\\s*(?:\"([^\"]*?)\"|'([^']*?)'|(\\{[^}]*\\})|([^\\s,)]+))");
    private static final Set<String> EXCLUDE_TYPES = Set.of(
        "class", "interface", "enum", "new", "return", "if", "for", "while", "switch", "catch", "else", "import", "package"
    );
    private static final Set<String> SQL_KEYWORDS = Set.of(
        "SELECT", "INSERT", "UPDATE", "DELETE", "FROM", "WHERE", "JOIN"
    );
    private static final Set<String> SQL_RESERVED_WORDS = Set.of(
        "SELECT", "WHERE", "AND", "OR", "SET", "VALUES", "INTO", "AS", "ON",
        "LEFT", "RIGHT", "INNER", "OUTER", "CROSS"
    );

    public CodeStructure parse(String sourceCode) {
        if (sourceCode == null || sourceCode.isBlank()) {
            return null;
        }

        try {
            String normalized = sourceCode.replace("\r\n", "\n").replace('\r', '\n');
            int totalLines = countLines(normalized);

            if (normalized.length() > ParserConfig.MAX_FILE_SIZE) {
                return parseDegraded(normalized, totalLines);
            }

            CodeStructure structure = new CodeStructure();
            structure.setTotalLines(totalLines);

            String preprocessed = preprocessor.preprocess(normalized);

            // Package
            structure.setPackageName(extractPackage(normalized));

            // Imports
            structure.setImports(extractImports(normalized));

            // Class declaration
            ClassDeclInfo classDecl = extractClassDecl(preprocessed, normalized);
            if (classDecl == null) {
                return null;
            }
            structure.setClassName(classDecl.name);
            structure.setClassType(classDecl.type);
            structure.setSuperclass(classDecl.superclass);
            structure.setInterfaces(classDecl.interfaces);
            structure.setAnnotations(classDecl.annotations);

            // Layer
            structure.setLayer(inferLayer(structure.getPackageName(), structure.getClassName()));

            // Methods
            structure.setMethods(extractMethods(preprocessed, normalized, structure.getClassName()));

            // Fields
            structure.setFields(extractFields(preprocessed, normalized));

            // SQL (raw source)
            structure.setSqlStatements(extractSqlStatements(normalized, structure.getMethods(),
                structure.getClassName(), structure.getPackageName()));

            // Static checks
            staticChecks.runChecks(structure);

            return structure;
        } catch (Exception e) {
            logger.warn("Java source parsing failed: {}", e.getMessage());
            return null;
        }
    }

    private CodeStructure parseDegraded(String content, int totalLines) {
        CodeStructure structure = new CodeStructure();
        structure.setDegraded(true);
        structure.setTotalLines(totalLines);
        structure.setPackageName(extractPackage(content));
        structure.setImports(extractImports(content));

        ClassDeclInfo classDecl = extractClassDecl(content, content);
        if (classDecl != null) {
            structure.setClassName(classDecl.name);
            structure.setClassType(classDecl.type);
            structure.setSuperclass(classDecl.superclass);
            structure.setInterfaces(classDecl.interfaces);
            structure.setAnnotations(classDecl.annotations);
        }

        structure.setLayer(inferLayer(structure.getPackageName(), structure.getClassName()));
        return structure;
    }

    private String extractPackage(String content) {
        Matcher m = PACKAGE_PATTERN.matcher(content);
        return m.find() ? m.group(1) : "";
    }

    private List<String> extractImports(String content) {
        List<String> imports = new ArrayList<>();
        Matcher m = IMPORT_PATTERN.matcher(content);
        while (m.find()) {
            imports.add(m.group(1));
        }
        return imports;
    }

    private ClassDeclInfo extractClassDecl(String cleanContent, String originalContent) {
        Matcher m = CLASS_DECL_PATTERN.matcher(cleanContent);
        if (m.find()) {
            ClassDeclInfo info = new ClassDeclInfo();
            info.name = m.group(5);
            info.type = m.group(4);
            String superclassRaw = m.group(6);
            if (superclassRaw != null) {
                info.superclass = superclassRaw.trim().split("<")[0].trim();
            }
            String implementsStr = m.group(7);
            if (implementsStr != null) {
                for (String iface : implementsStr.split(",")) {
                    String trimmed = iface.trim().split("<")[0].trim();
                    if (!trimmed.isEmpty()) {
                        info.interfaces.add(trimmed);
                    }
                }
            }
            // Extract annotations from lines before the class declaration
            int declLine = findClassDeclLine(originalContent, info.type, info.name);
            info.annotations = extractClassAnnotations(originalContent, declLine);
            return info;
        }
        return null;
    }

    private int findClassDeclLine(String content, String type, String name) {
        String[] lines = content.split("\n", -1);
        Pattern p = Pattern.compile("\\b" + type + "\\s+" + name + "\\b");
        for (int i = 0; i < lines.length; i++) {
            if (p.matcher(lines[i]).find()) {
                return i;
            }
        }
        return 0;
    }

    private int lineNumberAt(String content, int charIndex) {
        int line = 0;
        for (int i = 0; i < charIndex && i < content.length(); i++) {
            if (content.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private List<AnnotationInfo> extractClassAnnotations(String content, int declLine) {
        List<AnnotationInfo> annotations = new ArrayList<>();
        String[] lines = content.split("\n", -1);
        List<String> annotationLines = new ArrayList<>();

        for (int i = declLine - 1; i >= 0; i--) {
            if (i >= lines.length) continue;
            String trimmed = lines[i].trim();
            if (trimmed.startsWith("@")) {
                annotationLines.add(0, trimmed);
            } else if (trimmed.isEmpty() || trimmed.startsWith("*") || trimmed.startsWith("//")
                    || trimmed.startsWith("/*") || trimmed.endsWith("*/")) {
                continue;
            } else if (trimmed.startsWith("import") || trimmed.startsWith("package")) {
                break;
            } else {
                break;
            }
        }

        for (String line : annotationLines) {
            AnnotationInfo parsed = parseAnnotationLine(line);
            if (parsed != null) {
                annotations.add(parsed);
            }
        }

        return annotations;
    }

    private AnnotationInfo parseAnnotationLine(String line) {
        String trimmed = line.trim();
        Matcher simpleMatch = ANNOTATION_SIMPLE_PATTERN.matcher(trimmed);
        if (!simpleMatch.find()) {
            return null;
        }

        String name = simpleMatch.group(1);
        Map<String, String> params = new HashMap<>();

        int parenStart = trimmed.indexOf('(');
        if (parenStart != -1) {
            int parenEnd = trimmed.lastIndexOf(')');
            if (parenEnd > parenStart) {
                params = parseAnnotationParams(trimmed.substring(parenStart + 1, parenEnd));
            }
        }

        return new AnnotationInfo(name, params, trimmed);
    }

    private Map<String, String> parseAnnotationParams(String paramsStr) {
        Map<String, String> params = new HashMap<>();
        String trimmed = paramsStr.trim();
        if (trimmed.isEmpty()) {
            return params;
        }

        if (trimmed.startsWith("\"") || trimmed.startsWith("'")) {
            params.put("value", trimmed.replaceAll("^[\"']|[\"']$", ""));
            return params;
        }

        if (!trimmed.contains("=")) {
            params.put("value", trimmed.replaceAll("^[\"']|[\"']$", ""));
            return params;
        }

        Matcher m = ANNOTATION_KV_PATTERN.matcher(trimmed);
        while (m.find()) {
            String key = m.group(1);
            String val = m.group(2);
            if (val == null) val = m.group(3);
            if (val == null) val = m.group(4);
            if (val == null) val = m.group(5);
            if (val == null) val = "";
            params.put(key, val);
        }

        return params;
    }

    private List<MethodInfo> extractMethods(String cleanContent, String originalContent, String className) {
        List<MethodInfo> methods = new ArrayList<>();
        String[] cleanLines = cleanContent.split("\n", -1);

        for (int i = 0; i < cleanLines.length; i++) {
            String trimmed = cleanLines[i].trim();
            if (!trimmed.contains("(") || trimmed.startsWith("@") || trimmed.startsWith("//") || trimmed.startsWith("*")) {
                continue;
            }

            String accessMod = null;
            String returnType = null;
            String methodName = null;
            String paramsStr = null;
            Matcher m = SIMPLE_METHOD_PATTERN.matcher(trimmed);
            boolean matched = m.find();

            if (matched) {
                accessMod = m.group(1);
                returnType = m.group(2);
                methodName = m.group(3);
                paramsStr = m.group(4);
                if (EXCLUDE_TYPES.contains(returnType) || EXCLUDE_TYPES.contains(methodName)) {
                    continue;
                }
            } else {
                // Try constructor pattern
                Matcher cm = CONSTRUCTOR_PATTERN.matcher(trimmed);
                if (cm.find() && className != null && className.equals(cm.group(2))) {
                    accessMod = cm.group(1);
                    returnType = cm.group(2);
                    methodName = cm.group(2);
                    paramsStr = cm.group(3);
                    m = cm;
                } else {
                    continue;
                }
            }

            List<ParamInfo> parameters = parseParameters(paramsStr);
            List<AnnotationInfo> annotations = extractMethodAnnotations(originalContent, lineOffset(cleanLines, i));
            if (annotations == null) {
                annotations = new ArrayList<>();
            }

            int lineCount = 1;
            int complexity = 1;
            int endLine = i + 1;

            // Find method body start (opening brace)
            int braceLineIdx = i;
            int searchStart = matched ? m.end() : 0;
            int braceCharIdx = cleanLines[i].indexOf('{', searchStart);
            if (braceCharIdx == -1 && i + 1 < cleanLines.length) {
                braceLineIdx = i + 1;
                braceCharIdx = cleanLines[braceLineIdx].indexOf('{');
            }

            if (braceCharIdx != -1 && braceLineIdx < cleanLines.length) {
                int depth = 0;
                int bodyEnd = braceLineIdx;
                for (int j = braceLineIdx; j < cleanLines.length; j++) {
                    String line = cleanLines[j];
                    for (char c : line.toCharArray()) {
                        if (c == '{') {
                            depth++;
                        } else if (c == '}') {
                            depth--;
                            if (depth == 0) {
                                bodyEnd = j;
                                break;
                            }
                        }
                    }
                    if (depth == 0 && bodyEnd >= braceLineIdx) {
                        break;
                    }
                    // Safety limit
                    if (j - braceLineIdx > ParserConfig.MAX_METHOD_LINES) {
                        bodyEnd = j;
                        break;
                    }
                }
                lineCount = bodyEnd - braceLineIdx + 1;
                endLine = bodyEnd + 1;

                StringBuilder bodyBuilder = new StringBuilder();
                for (int j = braceLineIdx; j <= bodyEnd && j < cleanLines.length; j++) {
                    bodyBuilder.append(cleanLines[j]).append('\n');
                }
                complexity = calculateComplexity(bodyBuilder.toString());
            }

            List<String> modifiers = new ArrayList<>();
            if (accessMod != null) modifiers.add(accessMod);
            if (trimmed.contains(" static ")) modifiers.add("static");
            if (trimmed.contains(" synchronized ")) modifiers.add("synchronized");

            boolean isConstructor = methodName.equals(className);

            MethodInfo method = new MethodInfo();
            method.setName(methodName);
            method.setReturnType(isConstructor ? "" : returnType);
            method.setParameters(parameters);
            method.setModifiers(modifiers);
            method.setAnnotations(annotations);
            method.setStartLine(i + 1);
            method.setEndLine(endLine);
            method.setLineCount(lineCount);
            method.setComplexity(complexity);
            method.setConstructor(isConstructor);
            methods.add(method);
        }

        return methods;
    }

    private List<FieldInfo> extractFields(String cleanContent, String originalContent) {
        List<FieldInfo> fields = new ArrayList<>();
        String[] cleanLines = cleanContent.split("\n", -1);

        for (int i = 0; i < cleanLines.length; i++) {
            String trimmed = cleanLines[i].trim();
            if (trimmed.isEmpty() || trimmed.startsWith("@") || trimmed.startsWith("//") || trimmed.startsWith("*")) {
                continue;
            }
            if (!trimmed.matches(".*(?:private|protected|public).*")) {
                continue;
            }
            if (trimmed.contains("(")) {
                continue;
            }

            Matcher m = FIELD_PATTERN.matcher(trimmed);
            if (!m.find()) {
                continue;
            }

            String fieldType = m.group(2);
            String fieldName = m.group(3);

            if (EXCLUDE_TYPES.contains(fieldType)) {
                continue;
            }

            List<AnnotationInfo> annotations = extractMethodAnnotations(originalContent, lineOffset(cleanLines, i));

            FieldInfo field = new FieldInfo();
            field.setName(fieldName);
            field.setType(fieldType);
            field.setModifiers(List.of(m.group(1)));
            field.setAnnotations(annotations);
            fields.add(field);
        }

        return fields;
    }

    private List<ParamInfo> parseParameters(String paramsStr) {
        List<ParamInfo> params = new ArrayList<>();
        if (paramsStr == null || paramsStr.trim().isEmpty()) {
            return params;
        }

        int depth = 0;
        StringBuilder current = new StringBuilder();
        List<String> parts = new ArrayList<>();

        for (char c : paramsStr.toCharArray()) {
            if (c == '<') {
                depth++;
                current.append(c);
            } else if (c == '>') {
                depth--;
                current.append(c);
            } else if (c == ',' && depth == 0) {
                parts.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0) {
            parts.add(current.toString().trim());
        }

        for (String part : parts) {
            String withoutAnnotations = part.replaceAll("@\\w+(?:\\([^)]*\\))?\\s*", "").trim();
            String[] tokens = withoutAnnotations.split("\\s+");
            if (tokens.length >= 2) {
                String name = tokens[tokens.length - 1];
                String type = String.join(" ", Arrays.copyOf(tokens, tokens.length - 1));
                params.add(new ParamInfo(name, type));
            }
        }

        return params;
    }

    private List<AnnotationInfo> extractMethodAnnotations(String content, int beforeOffset) {
        List<AnnotationInfo> annotations = new ArrayList<>();
        String before = content.substring(0, beforeOffset);
        String[] lines = before.split("\n", -1);

        for (int i = lines.length - 1; i >= Math.max(0, lines.length - 10); i--) {
            String trimmed = lines[i].trim();
            if (trimmed.startsWith("@")) {
                AnnotationInfo parsed = parseAnnotationLine(trimmed);
                if (parsed != null) {
                    annotations.add(0, parsed);
                }
            } else if (trimmed.isEmpty() || trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.endsWith("*/")) {
                continue;
            } else {
                break;
            }
        }

        return annotations;
    }

    private int lineOffset(String[] lines, int lineIndex) {
        int offset = 0;
        for (int i = 0; i < lineIndex && i < lines.length; i++) {
            offset += lines[i].length() + 1; // +1 for newline
        }
        return offset;
    }

    private int calculateComplexity(String body) {
        int complexity = 1;
        complexity += countMatches(COMPLEXITY_PATTERN_IF, body);
        complexity += countMatches(COMPLEXITY_PATTERN_ELSE_IF, body);
        complexity += countMatches(COMPLEXITY_PATTERN_FOR, body);
        complexity += countMatches(COMPLEXITY_PATTERN_WHILE, body);
        complexity += countMatches(COMPLEXITY_PATTERN_CASE, body);
        complexity += countMatches(COMPLEXITY_PATTERN_CATCH, body);
        complexity += countMatches(COMPLEXITY_PATTERN_THROW, body);
        complexity += countMatches(COMPLEXITY_PATTERN_AND, body);
        complexity += countMatches(COMPLEXITY_PATTERN_OR, body);
        complexity += countMatches(COMPLEXITY_PATTERN_TERNARY, body);
        return complexity;
    }

    private int countMatches(Pattern pattern, String text) {
        int count = 0;
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            count++;
        }
        return count;
    }

    private List<SqlInfo> extractSqlStatements(String content, List<MethodInfo> methods, String className, String packageName) {
        List<SqlInfo> sqls = new ArrayList<>();
        if (className == null) className = "";
        if (packageName == null) packageName = "";

        // Skip util classes
        boolean isUtilClass = className.toLowerCase().endsWith("util")
            || className.toLowerCase().endsWith("utils")
            || packageName.toLowerCase().contains(".util.");
        if (isUtilClass) {
            return sqls;
        }

        String[] lines = content.split("\n", -1);

        // 1. @Sql annotation
        extractAnnotationSql(content, SQL_ANNOTATION_PATTERN, "minidao-annotation", sqls);
        extractAnnotationSql(content, SELECT_ANNOTATION_PATTERN, "minidao-annotation", sqls);
        extractAnnotationSql(content, INSERT_ANNOTATION_PATTERN, "minidao-annotation", sqls);
        extractAnnotationSql(content, UPDATE_ANNOTATION_PATTERN, "minidao-annotation", sqls);
        extractAnnotationSql(content, DELETE_ANNOTATION_PATTERN, "minidao-annotation", sqls);
        extractAnnotationSql(content, QUERY_ANNOTATION_PATTERN, "minidao-annotation", sqls);

        // 2. String literals and concatenations
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmed = line.trim();

            if (trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("/*")) {
                continue;
            }
            if (GENERIC_CONSTANT_PATTERN.matcher(trimmed).find()) {
                continue;
            }

            boolean isStart = false;
            String sqlSource = "common-service";
            boolean isHQL = false;
            boolean isStringBuilder = false;
            String sbVarName = "";

            if (trimmed.matches(".*(?:String\\s+)?\\w+\\s*\\+?=\\s*\".*") && !trimmed.startsWith("import ")) {
                isStart = true;
            }

            if (SQL_EXEC_METHOD_PATTERN.matcher(trimmed).find()) {
                isStart = true;
                isHQL = trimmed.matches(".*(?:findHql|createQuery).*");
                if (isHQL) {
                    sqlSource = "hibernate-hql";
                } else if (trimmed.matches(".*(?:findForJdbc|findBySql|executeSql|getCountForJdbc|findListbySql).*")) {
                    sqlSource = "common-service";
                } else {
                    sqlSource = "jdbc-raw";
                }
            }

            Matcher sbMatch = Pattern.compile("StringBuilder\\s+(\\w+)").matcher(trimmed);
            if (sbMatch.find()) {
                sbVarName = sbMatch.group(1);
                isStringBuilder = true;
                isStart = true;
                sqlSource = "jdbc-raw";
            }
            if (Pattern.compile("\\.append\\s*\\(\\s*\"").matcher(trimmed).find()) {
                isStringBuilder = true;
                isStart = true;
                sqlSource = "jdbc-raw";
            }

            if (!isStart) {
                continue;
            }

            List<String> segments = new ArrayList<>();
            List<String> rawLines = new ArrayList<>();
            boolean hasVariable = false;
            int endLine = i;

            for (int j = i; j < Math.min(i + 50, lines.length); j++) {
                String cur = lines[j];
                String curTrimmed = cur.trim();

                if (isStringBuilder && !sbVarName.isEmpty()) {
                    Matcher appendMatcher = Pattern.compile(
                        Pattern.quote(sbVarName) + "\\.append\\s*\\(\\s*\"([^\"]*)\""
                    ).matcher(cur);
                    while (appendMatcher.find()) {
                        segments.add(appendMatcher.group(1));
                    }
                    if (cur.matches(".*\\.append\\s*\\(\\s*\\w+.*")) {
                        hasVariable = true;
                    }
                    if (cur.matches(".*\\.toString\\s*\\(\\s*\\).*")
                            || cur.matches(".*(?:findForJdbc|executeSql|queryForList).*")) {
                        endLine = j;
                        rawLines.add(cur);
                        break;
                    }
                } else {
                    Matcher strMatcher = STRING_LITERAL_PATTERN.matcher(cur);
                    while (strMatcher.find()) {
                        segments.add(strMatcher.group(1));
                    }
                    if (cur.matches(".*\"\\s*\\+\\s*\\w+.*") || cur.matches(".*\\w+\\s*\\+\\s*\".*")) {
                        hasVariable = true;
                    }
                }

                endLine = j;
                rawLines.add(cur);

                if (!isStringBuilder) {
                    if (curTrimmed.endsWith(";") || curTrimmed.endsWith(");") || curTrimmed.endsWith("),")) {
                        break;
                    }
                    if (!curTrimmed.endsWith("+") && !curTrimmed.endsWith("\"")) {
                        if (j + 1 < lines.length) {
                            String nextTrimmed = lines[j + 1].trim();
                            if (!nextTrimmed.startsWith("+") && !nextTrimmed.startsWith("\"")) {
                                break;
                            }
                        } else {
                            break;
                        }
                    }
                }
            }

            if (segments.isEmpty()) {
                continue;
            }

            String fullSQL = String.join(" ", segments)
                .replace("\\n", " ")
                .replace("\\t", " ")
                .replaceAll("\\s+", " ")
                .trim();

            if (fullSQL.length() < 10 || !looksLikeSQL(fullSQL)) {
                continue;
            }

            int charOffset = 0;
            for (int k = 0; k < i; k++) {
                charOffset += lines[k].length() + 1;
            }

            SqlInfo sql = createSqlMetadata(fullSQL, sqlSource, charOffset);
            sql.setLineNumber(i + 1);
            sql.setParameterized(sql.isParameterized() || hasVariable);

            if (isHQL || hasVariable || isStringBuilder) {
                String cleanedRawCode = String.join("\n", rawLines)
                    .replace("\t", "  ")
                    .trim();
                sql.setRawJavaCode(cleanedRawCode);
            }

            sqls.add(sql);
            i = endLine;
        }

        // Deduplicate
        Set<String> seen = new LinkedHashSet<>();
        List<SqlInfo> deduped = new ArrayList<>();
        for (SqlInfo sql : sqls) {
            String key = sql.getLineNumber() + ":" + sql.getSqlText().substring(0, Math.min(sql.getSqlText().length(), 50));
            if (seen.add(key)) {
                deduped.add(sql);
            }
        }
        return deduped;
    }

    private void extractAnnotationSql(String content, Pattern pattern, String source, List<SqlInfo> sqls) {
        Matcher m = pattern.matcher(content);
        while (m.find()) {
            String sql = m.group(1);
            SqlInfo info = createSqlMetadata(sql, source, m.start());
            sqls.add(info);
        }
    }

    private SqlInfo createSqlMetadata(String sql, String source, int matchIndex) {
        String upper = sql.toUpperCase().trim();
        String type = "other";
        if (upper.startsWith("SELECT") || upper.startsWith("FROM")) type = "select";
        else if (upper.startsWith("INSERT")) type = "insert";
        else if (upper.startsWith("UPDATE")) type = "update";
        else if (upper.startsWith("DELETE")) type = "delete";
        else if (upper.matches("^(CREATE|ALTER|DROP).*")) type = "ddl";

        List<String> tables = extractTablesFromSQL(sql);
        boolean hasWhere = upper.matches(".*\\bWHERE\\b.*");
        boolean hasLimit = upper.matches(".*\\bLIMIT\\b.*");
        int joinCount = countOccurrences(upper, "JOIN");
        boolean parameterized = sql.matches(".*(?:[?:]|#\\{|:\\w+).*");

        SqlInfo info = new SqlInfo();
        info.setSqlText(sql);
        info.setSqlType(type);
        info.setSource(source);
        info.setTableNames(tables);
        info.setHasWhere(hasWhere);
        info.setHasLimit(hasLimit);
        info.setJoinCount(joinCount);
        info.setParameterized(parameterized);
        return info;
    }

    private List<String> extractTablesFromSQL(String sql) {
        Set<String> tables = new LinkedHashSet<>();

        Matcher m = FROM_JOIN_TABLE_PATTERN.matcher(sql);
        while (m.find()) {
            String table = m.group(1);
            if (!SQL_RESERVED_WORDS.contains(table.toUpperCase())) {
                tables.add(table);
            }
        }

        m = INSERT_TABLE_PATTERN.matcher(sql);
        while (m.find()) {
            tables.add(m.group(1));
        }

        m = UPDATE_TABLE_PATTERN.matcher(sql);
        while (m.find()) {
            tables.add(m.group(1));
        }

        m = DELETE_TABLE_PATTERN.matcher(sql);
        while (m.find()) {
            tables.add(m.group(1));
        }

        return new ArrayList<>(tables);
    }

    private boolean looksLikeSQL(String str) {
        String upper = str.toUpperCase().trim();
        return upper.matches("^(SELECT|INSERT|UPDATE|DELETE|FROM|CREATE|ALTER|DROP|TRUNCATE)\\b.*")
            || upper.matches(".*\\bSELECT\\b.*")
            || upper.matches(".*\\bFROM\\b.*")
            || upper.matches(".*\\bWHERE\\b.*")
            || upper.matches(".*\\bINSERT\\s+INTO\\b.*");
    }

    private int countOccurrences(String text, String substr) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(substr, idx)) != -1) {
            count++;
            idx += substr.length();
        }
        return count;
    }

    private String inferLayer(String packageName, String className) {
        if (packageName == null) packageName = "";
        if (className == null) className = "";

        String lowerPackage = packageName.toLowerCase();
        String lowerClass = className.toLowerCase();

        if (lowerPackage.contains(".controller") || lowerPackage.contains(".controllers") || lowerPackage.contains(".web.controller")) {
            return "controller";
        }
        if (lowerPackage.contains(".service.impl") || lowerPackage.contains(".services.impl")) {
            return "service-impl";
        }
        if (lowerPackage.contains(".service") || lowerPackage.contains(".services") || lowerPackage.contains(".svc")) {
            return "service";
        }
        if (lowerPackage.contains(".dao") || lowerPackage.contains(".repository") || lowerPackage.contains(".mapper")) {
            return "dao";
        }
        if (lowerPackage.contains(".entity") || lowerPackage.contains(".domain") || lowerPackage.contains(".model") || lowerPackage.contains(".pojo")) {
            return "entity";
        }
        if (lowerPackage.contains(".dto") || lowerPackage.contains(".vo") || lowerPackage.contains(".response") || lowerPackage.contains(".request")) {
            return "dto";
        }
        if (lowerPackage.contains(".util") || lowerPackage.contains(".utils") || lowerPackage.contains(".helper") || lowerPackage.contains(".helpers")) {
            return "util";
        }
        if (lowerPackage.contains(".config") || lowerPackage.contains(".configuration") || lowerPackage.contains(".cfg")) {
            return "config";
        }
        if (lowerPackage.contains(".filter") || lowerPackage.contains(".interceptor") || lowerPackage.contains(".aspect")) {
            return "filter";
        }
        if (lowerPackage.contains(".handler")) {
            return "handler";
        }
        if (lowerPackage.contains(".facade") || lowerPackage.contains(".manager")) {
            return "facade";
        }
        if (lowerPackage.contains(".page") || lowerPackage.contains(".pages")) {
            return "page";
        }
        if (lowerPackage.contains(".converter")) {
            return "converter";
        }

        if (lowerClass.endsWith("controller") || lowerClass.endsWith("controllers")) {
            return "controller";
        }
        if (lowerClass.endsWith("serviceimpl")) {
            return "service-impl";
        }
        if (lowerClass.endsWith("service") || lowerClass.endsWith("services") || lowerClass.endsWith("servicei")) {
            return "service";
        }
        if (lowerClass.endsWith("dao") || lowerClass.endsWith("repository") || lowerClass.endsWith("mapper")) {
            return "dao";
        }
        if (lowerClass.endsWith("entity") || lowerClass.endsWith("model") || lowerClass.endsWith("domain") || lowerClass.endsWith("po") || lowerClass.endsWith("pojo")) {
            return "entity";
        }
        if (lowerClass.endsWith("dto") || lowerClass.endsWith("vo") || lowerClass.endsWith("response") || lowerClass.endsWith("request")) {
            return "dto";
        }
        if (lowerClass.endsWith("util") || lowerClass.endsWith("utils") || lowerClass.endsWith("helper") || lowerClass.endsWith("helpers")) {
            return "util";
        }
        if (lowerClass.endsWith("config") || lowerClass.endsWith("configuration")) {
            return "config";
        }
        if (lowerClass.endsWith("filter") || lowerClass.endsWith("interceptor") || lowerClass.endsWith("aspect")) {
            return "filter";
        }
        if (lowerClass.endsWith("handler")) {
            return "handler";
        }
        if (lowerClass.endsWith("facade") || lowerClass.endsWith("manager")) {
            return "facade";
        }

        return "other";
    }

    private int countLines(String text) {
        int count = 1;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') count++;
        }
        return count;
    }

    private static class ClassDeclInfo {
        String name;
        String type;
        String superclass;
        List<String> interfaces = new ArrayList<>();
        List<AnnotationInfo> annotations = new ArrayList<>();
    }
}
