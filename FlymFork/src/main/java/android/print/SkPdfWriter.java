package android.print;

import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;

import androidx.annotation.RequiresApi;

/**
 * 白い熊: writes what a print adapter prints into a file, without the system's print dialog. It lives in this
 * package because the constructors of the two callbacks are visible only here.
 */
@RequiresApi(21)
public final class SkPdfWriter {
    public interface Done { void done(String error); }

    private SkPdfWriter() {}

    public static void write(final PrintDocumentAdapter adapter, PrintAttributes attributes, final ParcelFileDescriptor to, final Done done) {
        adapter.onStart();
        adapter.onLayout(null, attributes, new CancellationSignal(), new PrintDocumentAdapter.LayoutResultCallback() {
            @Override public void onLayoutFinished(PrintDocumentInfo info, boolean changed) {
                adapter.onWrite(new PageRange[]{ PageRange.ALL_PAGES }, to, new CancellationSignal(), new PrintDocumentAdapter.WriteResultCallback() {
                    @Override public void onWriteFinished(PageRange[] pages) {
                        adapter.onFinish();
                        done.done(pages == null || pages.length == 0 ? "no pages" : null);
                    }
                    @Override public void onWriteFailed(CharSequence error) { done.done("write: " + error); }
                    @Override public void onWriteCancelled() { done.done("write cancelled"); }
                });
            }
            @Override public void onLayoutFailed(CharSequence error) { done.done("layout: " + error); }
            @Override public void onLayoutCancelled() { done.done("layout cancelled"); }
        }, new Bundle());
    }
}
