package eu.keystoneqa.guard.code;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * A Java source file split into tokens, enough for the source-based checks: comments, string literals, identifiers
 * and symbols, each with its line. Not a parser: it does not build a syntax tree and accepts any input.
 *
 * @param path path below the source root with {@code /} separators, for example {@code com/example/LoginSteps.java};
 *     prefixes the reported locations
 * @param packageName declared package, empty for the default package
 * @param tokens tokens in source order
 */
public record JavaSource(String path, String packageName, List<Token> tokens) {

    /** Kinds of tokens. */
    public enum Kind {
        /** Identifier or keyword. */
        IDENTIFIER,
        /** String literal or text block; the text is the content between the quotes, escapes kept. */
        STRING,
        /** Character literal. */
        CHAR,
        /** Numeric literal. */
        NUMBER,
        /** Operator or separator; {@code == != <= >= -> :: && || += -= *= /= ++ --} are single tokens. */
        SYMBOL,
        /** One line of a comment, without the comment markers. */
        COMMENT
    }

    /**
     * One token.
     *
     * @param kind kind of the token
     * @param text text of the token
     * @param line line the token starts on
     */
    public record Token(Kind kind, String text, int line) {

        /**
         * Tells whether this token is a given symbol or identifier.
         *
         * @param value text to compare
         * @return {@code true} for a symbol or identifier with that text
         */
        public boolean is(String value) {
            return (kind == Kind.SYMBOL || kind == Kind.IDENTIFIER) && text.equals(value);
        }
    }

    private static final Set<String> TWO_CHAR_SYMBOLS =
            Set.of("==", "!=", "<=", ">=", "->", "::", "&&", "||", "+=", "-=", "*=", "/=", "++", "--");
    private static final Set<String> CONTROL_KEYWORDS = Set.of("if", "for", "while", "do", "switch", "try");

    /**
     * Returns a location in this file.
     *
     * @param line line number
     * @return {@code <path>:<line>}, for example {@code com/example/LoginSteps.java:12}
     */
    public String at(int line) {
        return path + ":" + line;
    }

    /**
     * Returns the file name, for example {@code LoginSteps.java}.
     *
     * @return the last path segment
     */
    public String fileName() {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    /**
     * Reads every {@code .java} file below a source root.
     *
     * @param root source root, for example {@code src/test/java}
     * @return the sources in path order; empty when the root does not exist
     * @throws UncheckedIOException when a file cannot be read
     */
    public static List<JavaSource> readAll(Path root) {
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(p -> p.toString().endsWith(".java"))
                    .sorted()
                    .map(p -> read(root, p))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot list the Java sources under " + root.toAbsolutePath(), e);
        }
    }

    /**
     * Reads one Java source file.
     *
     * @param root source root the reported path is relative to
     * @param file the file
     * @return the tokenised source
     * @throws UncheckedIOException when the file cannot be read
     */
    public static JavaSource read(Path root, Path file) {
        try {
            return parse(
                    root.relativize(file).toString().replace('\\', '/'),
                    Files.readString(file, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file.toAbsolutePath(), e);
        }
    }

    /**
     * Tokenises Java source text.
     *
     * @param path reported path of the file
     * @param text source text
     * @return the tokenised source
     */
    public static JavaSource parse(String path, String text) {
        List<Token> tokens = new Lexer(text).tokens();
        return new JavaSource(path, packageOf(tokens), List.copyOf(tokens));
    }

    /**
     * Counts the statements of a method body: semicolons outside parentheses plus control structures
     * ({@code if}, {@code for}, {@code while}, {@code do}, {@code switch}, {@code try}).
     *
     * @param methodName name of the method
     * @param parameterCount number of parameters, to tell overloads apart
     * @return the count of the first matching method declaration; empty when there is none
     */
    public Optional<Integer> statementCount(String methodName, int parameterCount) {
        List<Token> code = tokens.stream().filter(t -> t.kind() != Kind.COMMENT).toList();
        for (int i = 0; i + 1 < code.size(); i++) {
            if (code.get(i).kind() != Kind.IDENTIFIER
                    || !code.get(i).text().equals(methodName)
                    || !code.get(i + 1).is("(")) {
                continue;
            }
            int close = closing(code, i + 1, "(", ")");
            if (close < 0 || parameters(code, i + 2, close) != parameterCount) {
                continue;
            }
            int body = close + 1;
            if (body < code.size() && code.get(body).is("throws")) {
                while (body < code.size()
                        && !code.get(body).is("{")
                        && !code.get(body).is(";")) {
                    body++;
                }
            }
            if (body >= code.size()
                    || !code.get(body).is("{")
                    || (i > 0 && code.get(i - 1).is("new"))) {
                continue;
            }
            int end = closing(code, body, "{", "}");
            if (end < 0) {
                return Optional.empty();
            }
            int count = 0;
            int parens = 0;
            for (int t = body + 1; t < end; t++) {
                Token token = code.get(t);
                if (token.is("(")) {
                    parens++;
                } else if (token.is(")")) {
                    parens--;
                } else if (token.is(";") && parens == 0) {
                    count++;
                } else if (token.kind() == Kind.IDENTIFIER && CONTROL_KEYWORDS.contains(token.text())) {
                    count++;
                }
            }
            return Optional.of(count);
        }
        return Optional.empty();
    }

    private static int closing(List<Token> code, int open, String opening, String closing) {
        int depth = 0;
        for (int i = open; i < code.size(); i++) {
            if (code.get(i).is(opening)) {
                depth++;
            } else if (code.get(i).is(closing) && --depth == 0) {
                return i;
            }
        }
        return -1;
    }

    // Parameters between two parentheses: commas outside nested parentheses and generics, plus one.
    private static int parameters(List<Token> code, int from, int to) {
        if (from >= to) {
            return 0;
        }
        int count = 1;
        int depth = 0;
        for (int i = from; i < to; i++) {
            Token token = code.get(i);
            if (token.is("(") || token.is("<")) {
                depth++;
            } else if (token.is(")") || token.is(">")) {
                depth--;
            } else if (token.is(",") && depth == 0) {
                count++;
            }
        }
        return count;
    }

    private static String packageOf(List<Token> tokens) {
        StringBuilder name = new StringBuilder();
        boolean inPackage = false;
        for (Token token : tokens) {
            if (token.kind() == Kind.COMMENT) {
                continue;
            }
            if (!inPackage) {
                if (token.is("package")) {
                    inPackage = true;
                    continue;
                }
                if (token.is("@")
                        || token.kind() == Kind.IDENTIFIER && token.text().equals("import")) {
                    return "";
                }
                continue;
            }
            if (token.is(";")) {
                return name.toString();
            }
            name.append(token.text());
        }
        return "";
    }

    private static final class Lexer {

        private final String text;
        private final List<Token> tokens = new ArrayList<>();
        private int pos;
        private int line = 1;

        Lexer(String text) {
            this.text = text;
        }

        List<Token> tokens() {
            while (pos < text.length()) {
                char c = text.charAt(pos);
                if (c == '\n') {
                    line++;
                    pos++;
                } else if (Character.isWhitespace(c)) {
                    pos++;
                } else if (text.startsWith("//", pos)) {
                    int end = text.indexOf('\n', pos);
                    end = end < 0 ? text.length() : end;
                    tokens.add(
                            new Token(Kind.COMMENT, text.substring(pos + 2, end).strip(), line));
                    pos = end;
                } else if (text.startsWith("/*", pos)) {
                    blockComment();
                } else if (text.startsWith("\"\"\"", pos)) {
                    textBlock();
                } else if (c == '"' || c == '\'') {
                    quoted(c);
                } else if (Character.isDigit(c)) {
                    int start = pos;
                    while (pos < text.length()
                            && (Character.isLetterOrDigit(text.charAt(pos))
                                    || text.charAt(pos) == '_'
                                    || text.charAt(pos) == '.')) {
                        pos++;
                    }
                    tokens.add(new Token(Kind.NUMBER, text.substring(start, pos), line));
                } else if (Character.isJavaIdentifierStart(c)) {
                    int start = pos;
                    while (pos < text.length() && Character.isJavaIdentifierPart(text.charAt(pos))) {
                        pos++;
                    }
                    tokens.add(new Token(Kind.IDENTIFIER, text.substring(start, pos), line));
                } else {
                    String two = pos + 1 < text.length() ? text.substring(pos, pos + 2) : "";
                    String symbol = TWO_CHAR_SYMBOLS.contains(two) ? two : String.valueOf(c);
                    tokens.add(new Token(Kind.SYMBOL, symbol, line));
                    pos += symbol.length();
                }
            }
            return tokens;
        }

        // One COMMENT token per line, so that line-based checks (TODO) see the line they are on.
        private void blockComment() {
            int end = text.indexOf("*/", pos + 2);
            end = end < 0 ? text.length() : end;
            String[] lines = text.substring(pos + 2, end).split("\n", -1);
            for (String commentLine : lines) {
                String content =
                        commentLine.strip().replaceFirst("^\\*+\\s?", "").strip();
                if (!content.isEmpty()) {
                    tokens.add(new Token(Kind.COMMENT, content, line));
                }
                line++;
            }
            line--;
            pos = Math.min(text.length(), end + 2);
        }

        private void textBlock() {
            int start = pos + 3;
            int startLine = line;
            int i = start;
            while (i < text.length() && !text.startsWith("\"\"\"", i)) {
                if (text.charAt(i) == '\\') {
                    i++;
                }
                if (i < text.length() && text.charAt(i) == '\n') {
                    line++;
                }
                i++;
            }
            int end = Math.min(i, text.length());
            tokens.add(new Token(Kind.STRING, text.substring(start, end), startLine));
            pos = Math.min(text.length(), end + 3);
        }

        private void quoted(char quote) {
            int start = pos + 1;
            int i = start;
            while (i < text.length() && text.charAt(i) != quote && text.charAt(i) != '\n') {
                if (text.charAt(i) == '\\') {
                    i++;
                }
                i++;
            }
            int end = Math.min(i, text.length());
            tokens.add(new Token(quote == '"' ? Kind.STRING : Kind.CHAR, text.substring(start, end), line));
            pos = Math.min(text.length(), end + 1);
        }
    }
}
