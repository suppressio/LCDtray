package net.suppressio.lcdtray;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * The "Custom Client" tab: the modules LCDtray found (see docs/MODULES.md),
 * with their state and start, stop, at-login and settings controls.
 */
final class ModulesTab extends Composite {

    private final Table table;
    private final Label emptyLabel;
    private final Button btnToggle;
    private final Button btnAtLogin;
    private final Button btnSettings;

    ModulesTab(Composite parent, int style) {
        super(parent, style);
        setLayout(new GridLayout(1, false));

        emptyLabel = new Label(this, SWT.WRAP);
        GridData emptyData = new GridData(SWT.FILL, SWT.TOP, true, false);
        emptyData.widthHint = 400;
        emptyLabel.setLayoutData(emptyData);
        List<Path> roots = Modules.roots(System.getenv(), System.getProperty("user.home"));
        emptyLabel.setText(Messages.get("modules.empty", roots.get(0), roots.get(roots.size() - 1)));

        table = new Table(this, SWT.BORDER | SWT.SINGLE | SWT.FULL_SELECTION);
        table.setHeaderVisible(true);
        table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        for (String key : new String[] {"modules.column.name", "modules.column.state", "modules.column.atLogin"}) {
            TableColumn column = new TableColumn(table, SWT.NONE);
            column.setText(Messages.get(key));
        }
        table.addListener(SWT.Selection, e -> updateButtons());
        table.addListener(SWT.DefaultSelection, e -> openSettings());

        Composite buttons = new Composite(this, SWT.NONE);
        buttons.setLayout(new GridLayout(4, false));
        buttons.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        btnToggle = new Button(buttons, SWT.PUSH);
        btnToggle.setText(Messages.get("status.button.start"));
        btnToggle.addListener(SWT.Selection, e -> toggleSelected());

        btnSettings = new Button(buttons, SWT.PUSH);
        btnSettings.setText(Messages.get("modules.button.settings"));
        btnSettings.addListener(SWT.Selection, e -> openSettings());

        Button btnReload = new Button(buttons, SWT.PUSH);
        btnReload.setText(Messages.get("modules.button.reload"));
        btnReload.addListener(SWT.Selection, e -> reload());

        btnAtLogin = new Button(buttons, SWT.CHECK);
        btnAtLogin.setText(Messages.get("modules.atLogin"));
        btnAtLogin.addListener(SWT.Selection, e -> toggleSelectedAtLogin());

        reload();
        schedulePoll();
    }

    /** Finds the modules again: one copied in or removed while LCDtray runs. */
    private void reload() {
        String selectedId = selected() == null ? null : selected().manifest.id;
        table.removeAll();
        for (ModuleManifest manifest : Modules.discover()) {
            TableItem item = new TableItem(table, SWT.NONE);
            item.setData(Modules.service(manifest));
            if (manifest.id.equals(selectedId)) {
                table.setSelection(item);
            }
        }
        boolean showEmpty = showEmptyMessage(table.getItemCount());
        emptyLabel.setVisible(showEmpty);
        ((GridData) emptyLabel.getLayoutData()).exclude = !showEmpty;
        if (!showEmpty && table.getSelectionCount() == 0) {
            table.setSelection(0);
        }
        refresh();
        layout(true, true);
    }

    /** The "no modules found" hint, with where to put one. Package-private: tested directly. */
    static boolean showEmptyMessage(int moduleCount) {
        return moduleCount == 0;
    }

    private void refresh() {
        if (isDisposed()) {
            return;
        }
        for (TableItem item : table.getItems()) {
            ModuleService service = (ModuleService) item.getData();
            item.setText(0, service.manifest.name);
            item.setText(1, stateText(service.queryState()));
            item.setText(2, Messages.get(service.isEnabled() ? "status.value.yes" : "status.value.no"));
        }
        for (TableColumn column : table.getColumns()) {
            column.pack();
        }
        updateButtons();
    }

    private void updateButtons() {
        ModuleService service = selected();
        btnToggle.setEnabled(service != null);
        btnAtLogin.setEnabled(service != null);
        btnSettings.setEnabled(service != null && !service.manifest.settings.isEmpty());
        if (service == null) {
            btnAtLogin.setSelection(false);
            return;
        }
        boolean running = service.queryState().controlledByUnit();
        btnToggle.setText(Messages.get(running ? "status.button.stop" : "status.button.start"));
        btnAtLogin.setSelection(service.isEnabled());
        btnToggle.getParent().layout();
    }

    private static String stateText(LcdProcClientService.State state) {
        switch (state) {
            case ACTIVE:
                return Messages.get("status.client.running");
            case WAITING:
                return Messages.get("status.client.waiting");
            default:
                return Messages.get("status.client.stopped");
        }
    }

    private ModuleService selected() {
        TableItem[] items = table.getSelection();
        return items.length == 0 ? null : (ModuleService) items[0].getData();
    }

    private void toggleSelected() {
        ModuleService service = selected();
        if (service == null) {
            return;
        }
        try {
            if (service.queryState().controlledByUnit()) {
                service.stop();
            } else {
                service.start();
            }
        } catch (IOException | InterruptedException ex) {
            ModuleSettingsDialog.showError(getShell(), Messages.get("modules.error.toggle", service.manifest.name), ex);
        }
        refresh();
    }

    private void toggleSelectedAtLogin() {
        ModuleService service = selected();
        if (service == null) {
            return;
        }
        try {
            service.setEnabled(btnAtLogin.getSelection());
        } catch (IOException | InterruptedException ex) {
            ModuleSettingsDialog.showError(getShell(), Messages.get("modules.error.atLogin", service.manifest.name), ex);
        }
        refresh();
    }

    private void openSettings() {
        ModuleService service = selected();
        if (service != null && !service.manifest.settings.isEmpty()) {
            ModuleSettingsDialog.open(getShell(), service);
        }
    }

    private void schedulePoll() {
        Display display = getDisplay();
        display.timerExec(4000, new Runnable() {
            @Override
            public void run() {
                if (isDisposed()) {
                    return;
                }
                refresh();
                display.timerExec(4000, this);
            }
        });
    }

    @Override
    protected void checkSubclass() {
        // Disable the check that prevents subclassing of SWT components
    }
}
