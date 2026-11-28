package net.suppressio.lcdtray;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.MessageBox;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * A form built from a module's [Setting …] sections: a checkbox for bool, a
 * text field for string and int. Saving writes the settings file and restarts
 * the module if it runs, since a module reads its settings only at start.
 */
final class ModuleSettingsDialog {

    private ModuleSettingsDialog() {
    }

    static void open(Shell parent, ModuleService service) {
        Map<String, String> current;
        try {
            current = service.readSettings();
        } catch (IOException ex) {
            showError(parent, Messages.get("modules.settings.error.read", service.manifest.name), ex);
            return;
        }

        Shell shell = new Shell(parent, SWT.DIALOG_TRIM | SWT.APPLICATION_MODAL | SWT.RESIZE);
        shell.setText(Messages.get("modules.settings.title", service.manifest.name));
        shell.setLayout(new GridLayout(2, false));

        Map<String, Control> fields = new LinkedHashMap<>();
        for (ModuleManifest.Setting s : service.manifest.settings) {
            String value = current.getOrDefault(s.key, s.defaultValue);
            if (s.type == ModuleManifest.Type.BOOL) {
                new Label(shell, SWT.NONE);
                Button check = new Button(shell, SWT.CHECK);
                check.setText(s.label);
                check.setSelection(isTrue(value));
                fields.put(s.key, check);
            } else {
                new Label(shell, SWT.NONE).setText(s.label);
                Text text = new Text(shell, SWT.BORDER);
                text.setText(value);
                GridData gd = new GridData(SWT.FILL, SWT.CENTER, true, false);
                gd.widthHint = 220;
                text.setLayoutData(gd);
                fields.put(s.key, text);
            }
        }

        Composite buttons = new Composite(shell, SWT.NONE);
        buttons.setLayout(new GridLayout(2, true));
        buttons.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, true, false, 2, 1));
        Button save = new Button(buttons, SWT.PUSH);
        save.setText(Messages.get("modules.settings.save"));
        save.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        Button cancel = new Button(buttons, SWT.PUSH);
        cancel.setText(Messages.get("modules.settings.cancel"));
        cancel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        cancel.addListener(SWT.Selection, e -> shell.close());
        save.addListener(SWT.Selection, e -> {
            if (save(shell, service, readFields(fields))) {
                shell.close();
            }
        });
        shell.setDefaultButton(save);

        shell.pack();
        org.eclipse.swt.graphics.Rectangle p = parent.getBounds();
        org.eclipse.swt.graphics.Point size = shell.getSize();
        shell.setLocation(p.x + (p.width - size.x) / 2, p.y + (p.height - size.y) / 2);
        shell.open();
    }

    private static Map<String, String> readFields(Map<String, Control> fields) {
        Map<String, String> values = new LinkedHashMap<>();
        for (Map.Entry<String, Control> e : fields.entrySet()) {
            Control c = e.getValue();
            values.put(e.getKey(), c instanceof Text
                    ? ((Text) c).getText().trim()
                    : String.valueOf(((Button) c).getSelection()));
        }
        return values;
    }

    /** Writes the values and restarts a running module; false keeps the dialog open. */
    private static boolean save(Shell shell, ModuleService service, Map<String, String> values) {
        List<String> invalid = invalidLabels(service.manifest, values);
        if (!invalid.isEmpty()) {
            MessageBox box = new MessageBox(shell, SWT.ICON_WARNING | SWT.OK);
            box.setText(Messages.get("error.title"));
            box.setMessage(Messages.get("modules.settings.invalidInt", String.join(", ", invalid)));
            box.open();
            return false;
        }
        try {
            service.writeSettings(values);
        } catch (IOException | IllegalArgumentException ex) {
            showError(shell, Messages.get("modules.settings.error.save", service.manifest.name), ex);
            return false;
        }
        if (service.queryState().controlledByUnit()) {
            try {
                service.restart();
            } catch (IOException | InterruptedException ex) {
                showError(shell, Messages.get("modules.error.restart", service.manifest.name), ex);
            }
        }
        return true;
    }

    /** Labels of int settings whose value is not a whole number. Package-private: pure logic. */
    static List<String> invalidLabels(ModuleManifest manifest, Map<String, String> values) {
        List<String> invalid = new ArrayList<>();
        for (ModuleManifest.Setting s : manifest.settings) {
            String value = values.get(s.key);
            if (s.type == ModuleManifest.Type.INT && value != null) {
                try {
                    Long.parseLong(value.trim());
                } catch (NumberFormatException e) {
                    invalid.add(s.label);
                }
            }
        }
        return invalid;
    }

    /** A bool setting is on only when it says "true" (any case), as written by LCDtray. */
    static boolean isTrue(String value) {
        return value != null && value.trim().toLowerCase(Locale.ROOT).equals("true");
    }

    static void showError(Shell shell, String message, Exception ex) {
        MessageBox box = new MessageBox(shell, SWT.ICON_ERROR | SWT.OK);
        box.setText(Messages.get("error.title"));
        box.setMessage(Messages.get("error.detail", message, ex.getMessage()));
        box.open();
    }
}
