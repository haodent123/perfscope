package com.perfscope.server.parser;

/**
 * Character-level state machine that preprocesses Java source code by replacing
 * comments and string literal contents with spaces, preserving newlines and
 * overall character positions.
 *
 * <p>States: NORMAL, LINE_COMMENT, BLOCK_COMMENT, STRING, CHAR, TEXT_BLOCK</p>
 */
public class SourcePreprocessor {

    private enum State {
        NORMAL, LINE_COMMENT, BLOCK_COMMENT, STRING, CHAR, TEXT_BLOCK
    }

    public String preprocess(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }

        StringBuilder result = new StringBuilder(content.length());
        State state = State.NORMAL;
        int i = 0;
        final int len = content.length();

        while (i < len) {
            char c = content.charAt(i);
            char next = (i + 1 < len) ? content.charAt(i + 1) : '\0';

            switch (state) {
                case LINE_COMMENT:
                    if (c == '\n') {
                        state = State.NORMAL;
                        result.append('\n');
                    } else {
                        result.append(' ');
                    }
                    i++;
                    break;

                case BLOCK_COMMENT:
                    if (c == '*' && next == '/') {
                        state = State.NORMAL;
                        result.append("  ");
                        i += 2;
                    } else {
                        result.append(c == '\n' ? '\n' : ' ');
                        i++;
                    }
                    break;

                case STRING:
                    if (c == '\\') {
                        // Escape sequence: skip current char and next char
                        int skip = Math.min(2, len - i);
                        for (int k = 0; k < skip; k++) {
                            result.append(' ');
                        }
                        i += skip;
                    } else if (c == '"') {
                        state = State.NORMAL;
                        result.append(' ');
                        i++;
                    } else {
                        result.append(c == '\n' ? '\n' : ' ');
                        i++;
                    }
                    break;

                case CHAR:
                    if (c == '\\') {
                        int skip = Math.min(2, len - i);
                        for (int k = 0; k < skip; k++) {
                            result.append(' ');
                        }
                        i += skip;
                    } else if (c == '\'') {
                        state = State.NORMAL;
                        result.append(' ');
                        i++;
                    } else {
                        result.append(c == '\n' ? '\n' : ' ');
                        i++;
                    }
                    break;

                case TEXT_BLOCK:
                    if (c == '\\') {
                        int skip = Math.min(2, len - i);
                        for (int k = 0; k < skip; k++) {
                            result.append(' ');
                        }
                        i += skip;
                    } else if (c == '"' && i + 2 < len
                            && content.charAt(i + 1) == '"'
                            && content.charAt(i + 2) == '"') {
                        state = State.NORMAL;
                        result.append("   ");
                        i += 3;
                    } else {
                        result.append(c == '\n' ? '\n' : ' ');
                        i++;
                    }
                    break;

                case NORMAL:
                default:
                    if (c == '/' && next == '/') {
                        state = State.LINE_COMMENT;
                        result.append("  ");
                        i += 2;
                    } else if (c == '/' && next == '*') {
                        state = State.BLOCK_COMMENT;
                        result.append("  ");
                        i += 2;
                    } else if (c == '"' && i + 2 < len
                            && content.charAt(i + 1) == '"'
                            && content.charAt(i + 2) == '"') {
                        state = State.TEXT_BLOCK;
                        result.append("   ");
                        i += 3;
                    } else if (c == '"') {
                        state = State.STRING;
                        result.append(' ');
                        i++;
                    } else if (c == '\'') {
                        state = State.CHAR;
                        result.append(' ');
                        i++;
                    } else {
                        result.append(c);
                        i++;
                    }
                    break;
            }
        }

        return result.toString();
    }
}
