package ru.yanus171.feedexfork.utils;

import org.jsoup.nodes.Element;

/**
 * 白い熊: the extractor weighs the elements of a page in no fixed order and stops at the first one that is heavy
 * enough — which may be a box set into the article (Deník N: "wp-block-nn-box"), and then the box was shown as
 * the whole article. When the article runs on around the chosen element, the element around it is the article.
 */
final class ArticleRoot {
    private static final int MIN_PARAGRAPHS = 3;

    private ArticleRoot() {}

    static Element outOfInset(Element chosen) {
        if (chosen == null)
            return null;
        final int length = chosen.text().length();
        for (Element around = chosen.parent(); around != null && !around.tagName().equals("body"); around = around.parent()) {
            int count = 0, running = 0;
            for (Element child : around.children())
                if (child.tagName().equals("p") && child != chosen) {
                    final int own = child.text().length() - child.select("a").text().length();
                    if (own > 0) {
                        count++;
                        running += own;
                    }
                }
            if (count >= MIN_PARAGRAPHS && running > length)
                return around;
        }
        return chosen;
    }
}
