package net.suppressio.lcdtray;

import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

import java.io.IOException;
import java.nio.file.Path;

public class LCDtray_Main {

	public static void main(String Args[]) {

		// One instance per user: a second launch shows the first window and exits.
		Path instanceDir = SingleInstance.defaultDir();
		SingleInstance instance = null;
		try {
			instance = SingleInstance.tryAcquire(instanceDir);
			if (instance == null) {
				SingleInstance.requestShow(instanceDir);
				return;
			}
		} catch (IOException e) {
			// Cannot check: start anyway rather than not at all.
		}

		Display display = new Display();
	    final Shell shell = new Shell(display);

	    shell.setLayout(new FillLayout());
	    shell.setText("LCDtray");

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
	    display.dispose();
	}

}
