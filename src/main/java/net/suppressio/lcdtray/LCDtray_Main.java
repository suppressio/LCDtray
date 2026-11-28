package net.suppressio.lcdtray;

import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

public class LCDtray_Main {

	public static void main(String Args[]) {

		Display display = new Display();
	    final Shell shell = new Shell(display);

	    shell.setLayout(new FillLayout());
	    shell.setText("LCDtray");

	    new LCDtray(shell, 1);
	    new TrayIconManager(shell);

	    shell.pack();
	    shell.open();
	    while (!shell.isDisposed()) {
	    	if (!display.readAndDispatch()) display.sleep();
       }
	    display.dispose();
	}

}
