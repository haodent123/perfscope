package com.perfscope.server.parser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SourcePreprocessorTest {

    private final SourcePreprocessor preprocessor = new SourcePreprocessor();

    @Test
    void testEmptySource() {
        assertNull(preprocessor.preprocess(null));
        assertEquals("", preprocessor.preprocess(""));
    }

    @Test
    void testCommentWithClosingBrace() {
        String source = "class A { // }\n}";
        String result = preprocessor.preprocess(source);
        // The comment containing } should be replaced with spaces
        assertEquals(source.length(), result.length());
        // Brace count should be unchanged after preprocessing
        long openBraces = result.chars().filter(c -> c == '{').count();
        long closeBraces = result.chars().filter(c -> c == '}').count();
        assertEquals(1, openBraces);
        assertEquals(1, closeBraces);
        // The region between braces should be spaces/newlines only (comment replaced)
        String betweenBraces = result.substring(result.indexOf('{') + 1, result.lastIndexOf('}'));
        assertTrue(betweenBraces.matches("[ \\n]+"));
    }

    @Test
    void testStringWithOpeningBrace() {
        String source = "String s = \"{\";";
        String result = preprocessor.preprocess(source);
        assertEquals(source.length(), result.length());
        // Verify the { inside the string is replaced with space
        assertFalse(result.contains("\"{"));
        long openBraces = result.chars().filter(c -> c == '{').count();
        assertEquals(0, openBraces);
    }

    @Test
    void testBlockComment() {
        String source = "/* block \n comment */ int x;";
        String result = preprocessor.preprocess(source);
        assertEquals(source.length(), result.length());
        assertFalse(result.contains("block"));
        assertFalse(result.contains("comment"));
        assertTrue(result.contains("int x;"));
        // Newline should be preserved
        assertTrue(result.contains("\n"));
    }

    @Test
    void testEscapeSequencesInString() {
        String source = "String s = \"escaped \\\" quote\";";
        String result = preprocessor.preprocess(source);
        assertEquals(source.length(), result.length());
        assertFalse(result.contains("escaped"));
        assertFalse(result.contains("quote"));
        // The semicolon should still be present
        assertTrue(result.endsWith(";"));
    }

    @Test
    void testMixedCommentAndString() {
        String source = "// comment with \"quotes\"\nString s = \"hello\";";
        String result = preprocessor.preprocess(source);
        assertEquals(source.length(), result.length());
        assertFalse(result.contains("comment"));
        assertFalse(result.contains("hello"));
        assertTrue(result.contains("String s ="));
    }

    @Test
    void testCharLiteral() {
        String source = "char c = '{';";
        String result = preprocessor.preprocess(source);
        assertEquals(source.length(), result.length());
        long openBraces = result.chars().filter(c -> c == '{').count();
        assertEquals(0, openBraces);
    }

    @Test
    void testTextBlock() {
        String source = "String sql = \"\"\"\n" +
                        "SELECT * FROM users\n" +
                        "\"\"\";";
        String result = preprocessor.preprocess(source);
        assertEquals(source.length(), result.length());
        assertFalse(result.contains("SELECT"));
        assertFalse(result.contains("FROM"));
        // Newlines should be preserved
        assertEquals(2, result.chars().filter(c -> c == '\n').count());
    }

    @Test
    void testSameLengthPreserved() {
        String source = "class A { // comment\n  int x;\n}";
        String result = preprocessor.preprocess(source);
        assertEquals(source.length(), result.length());
    }

    @Test
    void testLineCommentOnly() {
        String source = "// just a comment\n";
        String result = preprocessor.preprocess(source);
        assertEquals(source.length(), result.length());
        assertFalse(result.contains("comment"));
        assertTrue(result.endsWith("\n"));
    }

    @Test
    void testStringOnly() {
        String source = "\"hello world\"";
        String result = preprocessor.preprocess(source);
        assertEquals(source.length(), result.length());
        assertFalse(result.contains("hello"));
    }
}
