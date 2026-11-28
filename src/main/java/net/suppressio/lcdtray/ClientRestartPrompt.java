package net.suppressio.lcdtray;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;

import java.io.IOException;

/**
 * Shared "restart the lcdproc client to apply changes?" prompt, shown after
 * saving configuration the client only reads once, at startup.
 */
final class ClientRestartPrompt {

    private ClientRestartPrompt() {
    }

    static void offer(Shell shell) {
        if (LcdProcClientService.queryState() == LcdProcClientService.State.STOPPED) {
            return;
        }
        MessageBox box = new MessageBox(shell, SWT.ICON_QUESTION | SWT.YES | SWT.NO);
        box.setText(Messages.get("client.restartPrompt.title"));
        box.setMessage(Messages.get("client.restartPrompt.message"));
        if (box.open() == SWT.YES) {
            try {
                if (LcdProcClientService.queryState().controlledByUnit()) {
                    LcdProcClientService.restart();
                } else {
                    LcdProcClientService.start();
                }
            } catch (IOException | InterruptedException ex) {
                MessageBox err = new MessageBox(shell, SWT.ICON_ERROR | SWT.OK);
                err.setText(Messages.get("error.title"));
                err.setMessage(Messages.get("client.restartError", ex.getMessage()));
                err.open();
            }
        }
    }
}
