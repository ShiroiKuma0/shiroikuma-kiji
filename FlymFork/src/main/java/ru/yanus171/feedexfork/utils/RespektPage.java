package ru.yanus171.feedexfork.utils;

import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

/**
 * 白い熊: respekt.cz — the article alone, out of a page that is mostly something else.
 *
 * <p>The site's class names are codes that change with its releases ("llIqwG_root"; before that
 * "Ad-module-scss-module__…"), and the rules that named them stopped working without a sign. So the
 * article is found by the way the page is built, and what is not the article is left behind: the line
 * with section, date and reading time, the authors, the audio player, the e-mail form, adverts, cards of
 * other articles, the subscription offer and the grids below the text.</p>
 */
public final class RespektPage {
    /** Marks the element that holds the article; the extractor takes it without weighing anything. */
    public static final String ROOT_CLASS = "sk-article-root";

    private RespektPage() {}

    public static boolean isRespekt(String url) {
        return url != null && url.matches("(?i)https?://([^/]+\\.)?respekt\\.cz([/:?#].*)?");
    }

    /** Puts the article in the place of the whole page; a page without running text is left as it is. */
    public static boolean keepArticle(Element doc) {
        final Element body = doc.selectFirst("body");
        if (body == null)
            return false;
        // The long articles; the short news ("informacni-servis") are built in another way.
        final Element page = doc.selectFirst("article#content-main");
        Element text = page == null ? null : findText(page);
        final boolean isLong = text != null;
        if (text == null)
            text = findText(body);
        if (text == null)
            return false;

        final Element result = new Element("div").addClass(ROOT_CLASS);
        final Element header = isLong ? page.selectFirst("header") : null;
        if (header != null) {
            final Element cover = header.selectFirst("img");
            if (cover != null)
                result.appendElement("p").appendChild(cover.clone());
            final Element lead = header.selectFirst("p");
            if (lead != null)
                result.appendElement("p").addClass("lead").html(lead.html());
        }
        boolean isBegun = false;
        for (Element block : text.children()) {
            if (isBegun && isEnd(block))
                break;
            if (isForeign(block) || !isBegun && !isParagraph(block) && block.selectFirst(isLong ? "img, figure" : "figure") == null)
                continue;
            isBegun |= isParagraph(block);
            result.appendChild(tidied(block));
        }
        // The agency and the initials may stand in a box of their own right below the text.
        final Element next = text.nextElementSibling();
        if (next != null && isSignature(next.text()))
            result.appendElement("p").text(next.text().trim());
        body.empty();
        body.appendChild(result);
        return true;
    }

    /** The element with the most running text in its own paragraphs, bare or each in plain wrappers. */
    private static Element findText(Element page) {
        Element best = null;
        int bestLength = 200; // less is a note or a card
        for (Element el : page.select("div, article, section, main, body")) {
            if (el.closest("aside, nav, footer, header, li, form") != null)
                continue;
            int length = 0;
            for (Element child : el.children())
                if (isParagraph(child) && !isForeign(child))
                    length += child.text().length() - child.select("a").text().length();
            if (length > bestLength) {
                bestLength = length;
                best = el;
            }
        }
        return best;
    }

    private static boolean isParagraph(Element block) {
        final String tag = innermost(block).tagName();
        return tag.equals("p") || tag.equals("h2");
    }

    /** What follows the article: the share button, the lists of other news and articles. */
    private static boolean isEnd(Element block) {
        final String text = block.text().trim();
        return text.equals("Sdílet") || text.startsWith("Informační servis") || text.startsWith("Nejnovější články");
    }

    /** "čtk, tb" */
    private static boolean isSignature(String text) {
        return text.trim().matches("\\p{Ll}{2,8}([ ,/]+\\p{Ll}{2,8}){0,4}");
    }

    private static Element innermost(Element block) {
        Element el = block;
        while (el.tagName().equals("div") && el.children().size() == 1 && el.ownText().trim().isEmpty())
            el = el.child(0);
        return el;
    }

    private static boolean isForeign(Element block) {
        if (block.is("aside, nav, footer, header, h1, time")
                || block.selectFirst("aside, nav, article, form, input, audio, h1") != null)
            return true;
        // A list of nothing but links is a menu.
        if (block.selectFirst("li") != null && block.text().trim().equals(block.select("a").text().trim()))
            return true;
        if (block.text().trim().startsWith("↓ INZERCE"))
            return true;
        for (Element link : block.select("a, button")) {
            final String label = link.text().trim();
            if (label.startsWith("Koupit předplatné") || label.startsWith("Mám předplatné"))
                return true;
        }
        return false;
    }

    private static Element tidied(Element block) {
        // A picture stands in a button that enlarges it, together with a second copy for printing.
        for (Element button : block.select("button")) {
            final Elements pictures = button.select("img");
            if (pictures.isEmpty())
                button.remove();
            else
                button.replaceWith(pictures.first().clone());
        }
        return isParagraph(block) ? innermost(block).clone() : block.clone();
    }
}
