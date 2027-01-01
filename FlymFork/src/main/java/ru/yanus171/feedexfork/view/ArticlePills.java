package ru.yanus171.feedexfork.view;

import java.util.Locale;

import ru.yanus171.feedexfork.sk.SkRole;
import ru.yanus171.feedexfork.sk.SkRoles;

/**
 * 白い熊: the buttons inside the article's page — outlined pills with a colour icon at the left, as every
 * action of the app (black-yellow-theme skill). The icon says what the button does, in the menus' colours.
 */
public final class ArticlePills {
    /** The drawables of the same names; a page cannot show a vector drawable. */
    public enum Icon {
        FULL_TEXT(SkRole.MENU_CONNECT, "M19,9h-4V3H9v6H5l7,7 7,-7zM5,18v2h14v-2H5z"),
        ORIGINAL(SkRole.MENU_VIEW, "M18,17L6,17v-2h12v2zM18,13L6,13v-2h12v2zM18,9L6,9L6,7h12v2zM3,22l1.5,-1.5L6,22l1.5,-1.5L9,22l1.5,-1.5L12,22l1.5,-1.5L15,22l1.5,-1.5L18,22l1.5,-1.5L21,22L21,2l-1.5,1.5L18,2l-1.5,1.5L15,2l-1.5,1.5L12,2l-1.5,1.5L9,2 7.5,3.5 6,2 4.5,3.5 3,2v20z"),
        RELOAD(SkRole.MENU_CONNECT, "M12,4L12,1L8,5l4,4L12,6c3.31,0 6,2.69 6,6 0,1.01 -0.25,1.97 -0.7,2.8l1.46,1.46C19.54,15.03 20,13.57 20,12c0,-4.42 -3.58,-8 -8,-8zM12,18c-3.31,0 -6,-2.69 -6,-6 0,-1.01 0.25,-1.97 0.7,-2.8L5.24,7.74C4.46,8.97 4,10.43 4,12c0,4.42 3.58,8 8,8v3l4,-4 -4,-4v3z"),
        LEAVE(SkRole.MENU_BLOCK, "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z");

        final SkRole role;
        final String path;

        Icon(SkRole role, String path) {
            this.role = role;
            this.path = path;
        }
    }

    private ArticlePills() {}

    public static String html(Icon icon, String caption, String onClick) {
        return "<button type=\"button\" class=\"sk-pill\" onclick=\"" + onClick + "\">"
                + "<svg viewBox=\"0 0 24 24\"><path fill=\"" + css(icon.role) + "\" d=\"" + icon.path + "\"/></svg>"
                + "<span>" + caption + "</span></button>";
    }

    static String style(String fontSize) {
        return ".sk-pill {font-family: \"MainFont\"; font-size: " + fontSize + "; font-weight: normal; font-style: normal; line-height: 1.3; "
                + "color: " + css(SkRole.BTN_TEXT) + "; background-color: transparent; -webkit-appearance: none; "
                + "border: 1.25px solid " + css(SkRole.BTN_FRAME) + "; border-radius: 100px; padding: 0.15em 0.9em 0.15em 0.7em; margin: 0.2cm; "
                + "display: inline-flex; align-items: center; max-width: 100%}\n "
                + ".sk-pill svg {width: 1.25em; height: 1.25em; margin-right: 0.4em; flex: none}\n ";
    }

    private static String css(SkRole role) {
        return String.format(Locale.US, "#%06X", SkRoles.get(role) & 0xFFFFFF);
    }
}
