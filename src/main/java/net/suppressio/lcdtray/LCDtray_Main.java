package net.suppressio.lcdtray;

import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import java.io.IOException;
import java.nio.file.Path;

public class LCDtray_Main {

	/**
	 * Held for the whole run: if nothing referenced it, the GC could close its
	 * FileChannel and release the lock, letting a second instance start.
	 */
	private static SingleInstance instance;

	public static void main(String Args[]) {

		// One instance per user: a second launch shows the first window and exits.
		Path instanceDir = SingleInstance.defaultDir();
		boolean heldByAnother = false;
		try {
			instance = SingleInstance.tryAcquire(instanceDir);
			heldByAnother = instance == null;
		} catch (IOException e) {
			// Cannot check: start anyway rather than not at all.
		}
		if (heldByAnother) {
			// Another instance holds the lock: ask it to show itself and exit,
			// even if the request fails (never start a duplicate).
			try {
				SingleInstance.requestShow(instanceDir);
			} catch (IOException e) {
				// nothing else to do
			}
			return;
		}

		Display display = new Display();
	    final Shell shell = new Shell(display);

	    shell.setLayout(new FillLayout());
	    shell.setText("LCDtray");
	    Image[] appIcons = AppIcons.loadAppImages(display);
	    shell.setImages(appIcons);

	    new LCDtray(shell, 1);
	    new TrayIconManager(shell);

	    if (instance != null) {
	    	try {
	    		instance.onShowRequest(() -> display.asyncExec(() -> {
	    			if (!shell.isDisposed()) {
	    				TrayIconManager.restore(shell);
	    			}
	    		}));
	    	} catch (IOException e) {
	    		// Show requests will not work; the lock still prevents a second instance.
	    	}
	    }

	    shell.pack();
	    shell.open();
	    while (!shell.isDisposed()) {
	    	if (!display.readAndDispatch()) display.sleep();
       }
	    for (Image image : appIcons) {
	    	image.dispose();
	    }
	    display.dispose();
	}

}
