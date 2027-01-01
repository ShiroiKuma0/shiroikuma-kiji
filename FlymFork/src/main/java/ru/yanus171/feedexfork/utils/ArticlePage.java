package ru.yanus171.feedexfork.utils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Entities;

import java.util.ArrayList;

/**
 * 白い熊: a saved article as one HTML page — the title, date, author and source, the text and its pictures, a
 * link to the original, and nothing else: no script, no button, no advert, nothing loaded from anywhere.
 * The pictures are inside the file. The same page is what the PDF is printed from. No Android class here.
 */
public final class ArticlePage {
    public interface Pictures {
        /** The picture as a data: address, or null when it cannot be had. */
        String data(String address);
    }

    public String title = "", link = "", date = "", author = "", source = "", body = "";
    public String original = "", noPicture = "";   // the two words of the page's own
    public String language = "";
    public boolean rtl = false;
    public String text = "#FFFF00", ground = "#000000", links = "#FFFF00", dim = "#C8C800", quote = "#B3B300", picture = "";
    /** For the PDF: the reading font as data: addresses, empty for none. */
    public String font = "", headingFont = "";
    public int weight = 0;
    public boolean forPdf = false;
    /** Out: the pictures that could not be had. */
    public int missing = 0;

    private static final String DROP = "script, style, link, meta, base, template, noscript, button, input, select, textarea, "
            + "object, embed, canvas, .button-section, .bottom-page, .sk-pill, .toc-button";

    public String make(Pictures pictures) {
        missing = 0;
        final Document doc = Jsoup.parse("<!DOCTYPE html><html><head></head><body></body></html>");
        doc.outputSettings().prettyPrint(false).charset("UTF-8").escapeMode(Entities.EscapeMode.base);
        if (!language.isEmpty())
            doc.selectFirst("html").attr("lang", language);
        final Element head = doc.head();
        head.appendElement("meta").attr("charset", "UTF-8");
        head.appendElement("meta").attr("name", "viewport").attr("content", "width=device-width, initial-scale=1");
        head.appendElement("meta").attr("name", "color-scheme").attr("content", "dark");
        head.appendElement("title").text(title);
        if (!author.isEmpty())
            head.appendElement("meta").attr("name", "author").attr("content", author);
        if (isWeb(link))
            head.appendElement("link").attr("rel", "canonical").attr("href", link);
        head.appendElement("style").appendChild(new org.jsoup.nodes.DataNode(css()));

        Element to = doc.body();
        if (rtl)
            to.attr("dir", "rtl");
        if (forPdf) {
            // The head and the foot of a table are repeated on every page: they are the empty edge of the
            // sheet, in the ground's colour. A page margin would stay white.
            final Element table = to.appendElement("table").addClass("sheet");
            table.appendElement("thead").appendElement("tr").appendElement("td");
            final Element cell = table.appendElement("tbody").appendElement("tr").appendElement("td");
            table.appendElement("tfoot").appendElement("tr").appendElement("td");
            to = cell;
        }
        final Element article = to.appendElement("article");
        final Element h1 = article.appendElement("h1");
        if (isWeb(link))
            h1.appendElement("a").attr("href", link).text(title);
        else
            h1.text(title);
        final StringBuilder by = new StringBuilder(date);
        if (!author.isEmpty())
            by.append(by.length() > 0 ? " — " : "").append(author);
        if (by.length() > 0)
            article.appendElement("p").addClass("by").text(by.toString());
        if (!source.isEmpty())
            article.appendElement("p").addClass("by").text(source);

        final Document content = Jsoup.parseBodyFragment(body, link);
        tidy(content.body(), pictures);
        while (content.body().childNodeSize() > 0)
            article.appendChild(content.body().childNode(0));
        if (isWeb(link))
            article.appendElement("p").addClass("original").appendElement("a").attr("href", link).text(original);
        return doc.outerHtml();
    }

    private void tidy(Element body, Pictures pictures) {
        body.select(DROP).remove();
        // What plays in the app cannot play in a file: its address stays, as a link.
        for (Element media : body.select("iframe, video, audio")) {
            final Element inner = media.selectFirst("source[src]");
            String address = media.absUrl("src");
            if (address.isEmpty() && inner != null)
                address = inner.absUrl("src");
            if (isWeb(address))
                media.replaceWith(new Element("p").appendChild(new Element("a").attr("href", address).text(address)));
            else
                media.remove();
        }
        for (Element img : body.select("img")) {
            final String address = img.attr("src");
            final String alt = img.attr("alt");
            final String data = address.startsWith("data:") ? address : pictures.data(address);
            if (data != null) {
                img.attr("src", data);
                continue;
            }
            missing++;
            final String full = img.absUrl("src");
            final Element note = new Element("span").addClass("none").text(alt.isEmpty() ? noPicture : noPicture + ": " + alt);
            if (isWeb(full) && img.closest("a") == null)
                img.replaceWith(new Element("a").attr("href", full).appendChild(note));
            else
                img.replaceWith(note);
        }
        for (Element e : body.select("*")) {
            if (e == body)
                continue;
            if (e.normalName().equals("a") && e.hasAttr("href") && !e.attr("href").startsWith("#")) {
                final String full = e.absUrl("href");
                if (full.startsWith("http") || full.startsWith("mailto:") || full.startsWith("tel:"))
                    e.attr("href", full);
                else
                    e.removeAttr("href");
            }
            for (Attribute a : new ArrayList<>(e.attributes().asList())) {
                final String key = a.getKey();
                final boolean keep = key.equals("href") || key.equals("src") || key.equals("alt") || key.equals("id")
                        || key.equals("colspan") || key.equals("rowspan") || key.equals("dir") || key.equals("lang") || key.equals("start")
                        || key.equals("class") && e.hasClass("none");
                if (!keep)
                    e.removeAttr(key);
            }
        }
        // Blocks that held only what was taken out.
        for (boolean again = true; again; ) {
            again = false;
            for (Element e : body.select("p, div, section, figure, figcaption, span, a, ul, ol, li, h2, h3, h4, h5, h6"))
                if (e.parent() != null && !e.hasAttr("id") && e.text().trim().isEmpty() && e.selectFirst("img, svg, br, hr, table, math") == null) {
                    e.remove();
                    again = true;
                }
        }
    }

    private static boolean isWeb(String address) {
        return address != null && (address.startsWith("http://") || address.startsWith("https://"));
    }

    private String css() {
        // Named one by one: a system whose own choice is a Japanese font draws Czech letters badly.
        final String family = "Roboto,\"Noto Sans\",\"Segoe UI\",\"Helvetica Neue\",Arial,\"DejaVu Sans\",sans-serif";
        final String start = rtl ? "right" : "left";
        return (font.isEmpty() ? "" : "@font-face{font-family:Reading;src:url(" + font + ")}\n")
                + (headingFont.isEmpty() ? "" : "@font-face{font-family:Heading;src:url(" + headingFont + ")}\n")
                + (forPdf ? "@page{size:A5 portrait;margin:0}\n" : "")
                + "html{background:" + ground + ";-webkit-text-size-adjust:100%}\n"
                + "*{-webkit-print-color-adjust:exact;print-color-adjust:exact}\n"
                + "body{margin:0;background:" + ground + ";color:" + text + ";font-family:" + (font.isEmpty() ? "" : "Reading,") + family
                + ";font-size:" + (forPdf ? "9pt" : "1.15rem") + (weight > 0 ? ";font-weight:" + weight : "") + ";line-height:.9;overflow-wrap:break-word}\n"
                + (forPdf ? "table.sheet{width:100%;table-layout:fixed;border-collapse:collapse;border:0}\n"
                        + "table.sheet>*>tr>td{padding:0;border:0}\ntable.sheet>thead>tr>td,table.sheet>tfoot>tr>td{height:3mm}\n"
                        + "p,li{orphans:2;widows:2}\nh1,h2,h3,h4,h5,h6{break-after:avoid}\nimg,figure{break-inside:avoid}\n"
                        : "article{max-width:46rem;margin:0 auto;padding:1rem}\n")
                + "h1,h2{" + (headingFont.isEmpty() ? "" : "font-family:Heading,Reading," + family + ";") + "text-align:center;line-height:.9}\n"
                + "h1{font-size:1.5em;margin:.3em 0 .35em}\nh2{font-size:1.25em}\nh3,h4,h5,h6{font-size:1.1em}\n"
                + "h2,h3,h4,h5,h6{margin:.8em 0 .2em}\n"
                + "p{margin:.45em 0;text-align:" + start + "}\n"
                + "a{color:" + links + "}\nh1 a{color:inherit;text-decoration:none}\n"
                + ".by{text-align:center;color:" + dim + ";margin:.15em 0}\n"
                + ".original{border-top:1px solid " + quote + ";padding-top:.8em;margin-top:2em;text-align:center}\n"
                + "img{display:block;max-width:100%;height:auto;margin:.45em auto" + (forPdf ? ";max-height:170mm" : "") + (picture.isEmpty() ? "" : ";background:" + picture) + "}\n"
                + "figure{margin:.5em 0}\nfigcaption,.none{color:" + dim + ";font-size:.85em}\n"
                + "blockquote{margin:.45em 0;padding:.2em .8em;border-" + start + ":3px solid " + quote + "}\n"
                + "pre{white-space:pre-wrap}\nul,ol{padding-" + start + ":1.4em;margin:.45em 0}\nli{margin:.2em 0}\n"
                + "article table{border-collapse:collapse;max-width:100%}\narticle td,article th{border:1px solid " + quote + ";padding:.25em .5em}\n"
                + "hr{border:0;border-top:1px solid " + quote + "}\n";
    }
}
