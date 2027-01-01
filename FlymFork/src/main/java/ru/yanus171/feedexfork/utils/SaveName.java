package ru.yanus171.feedexfork.utils;

import java.nio.charset.StandardCharsets;
import java.text.BreakIterator;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 白い熊: the file name of a saved article, made from a template (UI page, "Saving articles").
 *
 * <pre>
 * {field}            title author source site date saved time
 * {a?b?c}            the first one that is not empty
 * {a+b}              both, "; " between them ("+" binds closer than "?")
 * {date:yyyy-MM}     a date in its own format
 * {field|change|…}   cut:n fit fixcaps new upper lower replace:a:b or:text
 * &lt; … &gt;              left out when every field inside is empty
 * \x                 the character x itself
 * </pre>
 *
 * "fit" gives a field the room the rest of the name leaves: a name on the phone's storage has at most
 * 255 BYTES. No Android class is used here, so the whole of it can be tested on a PC.
 */
public final class SaveName {
    private SaveName() {}

    public static final String DEFAULT = "{date?saved} {title|fixcaps|fit}< ({author?source?site|new})> -- [06][76]";
    public static final int MAX_BYTES = 255;
    private static final String ELLIPSIS = "…";
    private static final char FIT = '\uE000';

    public static final class Article {
        public String title = "", author = "", source = "", site = "";
        public long date = 0, saved = 0;
    }

    public enum Problem { OPEN_FIELD, OPEN_PART, STRAY, FIELD, CHANGE, NUMBER, FORMAT, REPLACE, EMPTY }

    public static final class Mistake extends Exception {
        public final Problem problem;
        public final String what;
        Mistake(Problem problem, String what) {
            super(problem + " " + what);
            this.problem = problem;
            this.what = what;
        }
    }

    // --- The template taken apart ---------------------------------------------------------------

    private static class Node { }
    private static final class Text extends Node {
        final StringBuilder text = new StringBuilder();
    }
    private static final class Part extends Node {
        final List<Node> nodes = new ArrayList<>();
    }
    private static final class Source {
        String name, format;
    }
    private static final class Change {
        String name, a, b;
        int number;
    }
    private static final class Field extends Node {
        final List<List<Source>> choices = new ArrayList<>();
        final List<Change> changes = new ArrayList<>();
        boolean has(String change) {
            for (Change c : changes)
                if (c.name.equals(change))
                    return true;
            return false;
        }
    }

    private static final class Reader {
        final String s;
        int at = 0;
        Reader(String s) { this.s = s; }

        Part part(boolean inner) throws Mistake {
            final int start = at;
            final Part part = new Part();
            Text text = null;
            while (at < s.length()) {
                final char c = s.charAt(at);
                if (c == '{') {
                    part.nodes.add(field());
                    text = null;
                } else if (c == '<') {
                    at++;
                    part.nodes.add(part(true));
                    text = null;
                } else if (c == '>' && inner) {
                    at++;
                    return part;
                } else if (c == '>' || c == '}') {
                    throw new Mistake(Problem.STRAY, String.valueOf(c));
                } else {
                    if (c == '\\' && at + 1 < s.length())
                        at++;
                    if (text == null)
                        part.nodes.add(text = new Text());
                    text.text.append(s.charAt(at++));
                }
            }
            if (inner)
                throw new Mistake(Problem.OPEN_PART, s.substring(Math.max(0, start - 1)));
            return part;
        }

        Field field() throws Mistake {
            final int start = at++;
            final List<String> pieces = new ArrayList<>();
            final StringBuilder piece = new StringBuilder();
            while (true) {
                if (at >= s.length())
                    throw new Mistake(Problem.OPEN_FIELD, s.substring(start));
                final char c = s.charAt(at++);
                if (c == '\\' && at < s.length())
                    piece.append(c).append(s.charAt(at++));
                else if (c == '|' || c == '}') {
                    pieces.add(piece.toString());
                    piece.setLength(0);
                    if (c == '}')
                        break;
                } else
                    piece.append(c);
            }
            final Field field = new Field();
            for (String choice : split(pieces.get(0), '?', 0)) {
                final List<Source> joined = new ArrayList<>();
                for (String one : split(choice, '+', 0))
                    joined.add(source(one));
                field.choices.add(joined);
            }
            for (int i = 1; i < pieces.size(); i++)
                field.changes.add(change(pieces.get(i)));
            return field;
        }
    }

    // Splits at a separator that is not escaped; at most `limit` pieces when it is not 0.
    private static List<String> split(String s, char separator, int limit) {
        final List<String> out = new ArrayList<>();
        final StringBuilder piece = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            final char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length())
                piece.append(c).append(s.charAt(++i));
            else if (c == separator && (limit == 0 || out.size() < limit - 1)) {
                out.add(piece.toString());
                piece.setLength(0);
            } else
                piece.append(c);
        }
        out.add(piece.toString());
        return out;
    }

    private static String plain(String s) {
        final StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '\\' && i + 1 < s.length())
                i++;
            out.append(s.charAt(i));
        }
        return out.toString();
    }

    private static Source source(String text) throws Mistake {
        final List<String> pieces = split(text, ':', 2);
        final Source source = new Source();
        source.name = pieces.get(0).trim().toLowerCase(Locale.ROOT);
        final boolean isDate = source.name.equals("date") || source.name.equals("saved") || source.name.equals("time");
        if (!isDate && !source.name.equals("title") && !source.name.equals("author") && !source.name.equals("source") && !source.name.equals("site"))
            throw new Mistake(Problem.FIELD, source.name);
        if (pieces.size() > 1) {
            source.format = plain(pieces.get(1));
            if (!isDate || source.format.trim().isEmpty())
                throw new Mistake(Problem.FORMAT, text.trim());
            try {
                new SimpleDateFormat(source.format, Locale.ROOT);
            } catch (IllegalArgumentException e) {
                throw new Mistake(Problem.FORMAT, source.format);
            }
        }
        return source;
    }

    private static Change change(String text) throws Mistake {
        final Change change = new Change();
        final List<String> name = split(text, ':', 2);
        change.name = name.get(0).trim().toLowerCase(Locale.ROOT);
        final String rest = name.size() > 1 ? name.get(1) : null;
        switch (change.name) {
            case "fit": case "fixcaps": case "new": case "upper": case "lower":
                if (rest != null)
                    throw new Mistake(Problem.CHANGE, text.trim());
                break;
            case "cut":
                try {
                    change.number = Integer.parseInt(rest == null ? "" : rest.trim());
                } catch (NumberFormatException e) {
                    throw new Mistake(Problem.NUMBER, text.trim());
                }
                if (change.number < 1)
                    throw new Mistake(Problem.NUMBER, text.trim());
                break;
            case "or":
                change.a = rest == null ? "" : plain(rest);
                break;
            case "replace":
                final List<String> two = split(rest == null ? "" : rest, ':', 0);
                if (two.size() != 2 || two.get(0).isEmpty())
                    throw new Mistake(Problem.REPLACE, text.trim());
                change.a = plain(two.get(0));
                change.b = plain(two.get(1));
                break;
            default:
                throw new Mistake(Problem.CHANGE, change.name);
        }
        return change;
    }

    // --- The name put together ------------------------------------------------------------------

    /** The full file name, extension included. Throws when the template has a mistake. */
    public static String make(String template, Article article, String extension) throws Mistake {
        final Part root = new Reader(template == null ? "" : template).part(false);
        final Writer writer = new Writer(article);
        final StringBuilder out = new StringBuilder();
        writer.write(root, out);
        final String ending = "." + extension;
        String stem = out.toString();
        // The fields that take the room that is left, one after the other.
        for (String value : writer.fitting) {
            final int place = stem.indexOf(FIT);
            final String before = stem.substring(0, place), after = stem.substring(place + 1);
            final int rest = bytes(clean((before + "x" + after).replace(String.valueOf(FIT), ""))) - 1 + bytes(ending);
            stem = before + cutToBytes(clean(value), Math.max(0, MAX_BYTES - rest)) + after;
        }
        stem = clean(stem);
        if (stem.isEmpty())
            throw new Mistake(Problem.EMPTY, "");
        return cutToBytes(stem, MAX_BYTES - bytes(ending)) + ending;
    }

    private static final class Writer {
        final Article article;
        final List<String> fitting = new ArrayList<>();
        Writer(Article article) { this.article = article; }

        // true: a field inside gave something, or there is no field inside
        boolean write(Part part, StringBuilder out) {
            boolean hasField = false, hasValue = false;
            for (Node node : part.nodes) {
                if (node instanceof Text)
                    out.append(((Text) node).text);
                else if (node instanceof Field) {
                    hasField = true;
                    final Field field = (Field) node;
                    final String value = value(field);
                    if (value.isEmpty())
                        continue;
                    hasValue = true;
                    if (field.has("fit")) {
                        fitting.add(value);
                        out.append(FIT);
                    } else
                        out.append(value);
                } else {
                    final StringBuilder inner = new StringBuilder();
                    final int fits = fitting.size();
                    if (write((Part) node, inner))
                        out.append(inner);
                    else
                        while (fitting.size() > fits)
                            fitting.remove(fitting.size() - 1);
                }
            }
            return hasValue || !hasField;
        }

        String value(Field field) {
            String value = "";
            for (List<Source> choice : field.choices) {
                boolean any = false;
                final StringBuilder joined = new StringBuilder();
                for (Source source : choice) {
                    final String one = read(source);
                    if (one.isEmpty())
                        continue;
                    any = true;
                    if (field.has("new") && fold(article.title).contains(fold(one)))
                        continue;
                    joined.append(joined.length() > 0 ? "; " : "").append(one);
                }
                value = joined.toString();
                if (any)
                    break;
            }
            for (Change change : field.changes)
                value = apply(change, value);
            return value;
        }

        String read(Source source) {
            switch (source.name) {
                case "title": return tidy(article.title);
                case "author": return tidy(article.author);
                case "source": return tidy(article.source);
                case "site": return tidy(article.site);
                case "saved": return date(article.saved, source.format, "yyyy-MM-dd");
                case "time": return date(article.date, source.format, "HH-mm");
                default: return date(article.date, source.format, "yyyy-MM-dd");
            }
        }

        String apply(Change change, String value) {
            switch (change.name) {
                case "or": return value.isEmpty() ? change.a : value;
                case "upper": return value.toUpperCase(Locale.ROOT);
                case "lower": return value.toLowerCase(Locale.ROOT);
                case "replace": return value.replace(change.a, change.b);
                case "cut": return cutToLength(value, change.number);
                case "fixcaps": return fixCaps(value);
                default: return value;      // new, fit: done elsewhere
            }
        }
    }

    private static String date(long time, String format, String standard) {
        return time <= 0 ? "" : new SimpleDateFormat(format == null ? standard : format, Locale.getDefault()).format(new Date(time));
    }

    private static String tidy(String s) {
        return s == null ? "" : Normalizer.normalize(s, Normalizer.Form.NFC)
                .replace(String.valueOf(FIT), "").replaceAll("[\\s\\u00A0\\u2007\\u202F]+", " ").trim();
    }

    private static String fold(String s) { return tidy(s).toLowerCase(Locale.ROOT); }

    // A title of several words written all in capitals: small letters, a capital after each full stop.
    static String fixCaps(String s) {
        if (!s.contains(" ") || !s.equals(s.toUpperCase(Locale.ROOT)) || s.equals(s.toLowerCase(Locale.ROOT)))
            return s;
        final StringBuilder out = new StringBuilder(s.toLowerCase(Locale.ROOT));
        boolean start = true;
        for (int i = 0; i < out.length(); i++) {
            final char c = out.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                if (start)
                    out.setCharAt(i, Character.toUpperCase(c));
                start = false;
            } else if (c == '.' || c == '!' || c == '?')
                start = true;
        }
        return out.toString();
    }

    // What no file name on the phone may carry becomes its full-width sister.
    public static String clean(String s) {
        final StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            final char c = s.charAt(i);
            final int bad = "/\\:*?\"<>|".indexOf(c);
            if (bad >= 0)
                out.append("／＼：＊？＂＜＞｜".charAt(bad));
            else if (c == FIT)
                out.append(c);
            else if (Character.isISOControl(c))
                out.append(' ');
            else if (Character.getType(c) != Character.FORMAT || c == '\u200D' || c == '\u200C')
                out.append(c);
        }
        return out.toString().replaceAll(" {2,}", " ").replaceAll("^[ .]+", "").trim();
    }

    public static int bytes(String s) { return s.getBytes(StandardCharsets.UTF_8).length; }

    private static String ended(String s) { return s.replaceAll("[\\s,.;:–—-]+$", "") + ELLIPSIS; }

    private static String cutToLength(String s, int length) {
        if (s.codePointCount(0, s.length()) <= length)
            return s;
        return ended(s.substring(0, boundary(s, s.offsetByCodePoints(0, length - 1))));
    }

    private static String cutToBytes(String s, int room) {
        if (bytes(s) <= room)
            return s;
        if (room < bytes(ELLIPSIS))
            return "";
        int end = 0, used = bytes(ELLIPSIS);
        while (end < s.length()) {
            final int next = s.offsetByCodePoints(end, 1);
            used += bytes(s.substring(end, next));
            if (used > room)
                break;
            end = next;
        }
        return ended(s.substring(0, boundary(s, end)));
    }

    // Never inside a character that is made of several.
    private static int boundary(String s, int at) {
        final BreakIterator it = BreakIterator.getCharacterInstance(Locale.ROOT);
        it.setText(s);
        return at >= s.length() || it.isBoundary(at) ? at : Math.max(0, it.preceding(at));
    }
}
