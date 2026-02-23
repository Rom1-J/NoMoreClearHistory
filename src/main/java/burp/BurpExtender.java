package burp;

import java.awt.AWTEvent;
import java.awt.Component;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.io.PrintWriter;
import java.util.Locale;
import javax.swing.JMenuItem;
import javax.swing.MenuElement;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;

public class BurpExtender implements IBurpExtender, IExtensionStateListener {

    private static final String CLEAR_HISTORY_LABEL = "Clear history";

    private IBurpExtenderCallbacks callbacks;
    private PrintWriter stdout;
    private AWTEventListener menuGuard;
    private volatile boolean unloaded;
    private volatile int blockedEvents;

    @Override
    public void registerExtenderCallbacks(IBurpExtenderCallbacks callbacks) {
        this.callbacks = callbacks;
        this.stdout = new PrintWriter(callbacks.getStdout(), true);

        callbacks.setExtensionName("Disable Proxy HTTP History Clear");
        callbacks.registerExtensionStateListener(this);

        this.menuGuard = this::handleAwtEvent;
        Toolkit.getDefaultToolkit().addAWTEventListener(
            menuGuard,
            AWTEvent.MOUSE_EVENT_MASK | AWTEvent.ACTION_EVENT_MASK
        );

        stdout.println("[+] Extension loaded: disabling 'Clear history' context-menu actions");
    }

    @Override
    public void extensionUnloaded() {
        unloaded = true;
        if (menuGuard != null) {
            Toolkit.getDefaultToolkit().removeAWTEventListener(menuGuard);
        }
        if (stdout != null) {
            stdout.println("[+] Extension unloaded");
        }
    }

    private void handleAwtEvent(AWTEvent awtEvent) {
        if (unloaded) {
            return;
        }

        if (awtEvent instanceof MouseEvent) {
            MouseEvent event = (MouseEvent) awtEvent;
            if (event.isPopupTrigger() || event.getID() == MouseEvent.MOUSE_PRESSED || event.getID() == MouseEvent.MOUSE_RELEASED) {
                SwingUtilities.invokeLater(this::disableClearHistoryFromMenuSelection);
            }
        }

        if (awtEvent instanceof ActionEvent) {
            ActionEvent event = (ActionEvent) awtEvent;
            Object source = event.getSource();
            if (source instanceof JMenuItem) {
                JMenuItem item = (JMenuItem) source;
                if (isClearHistoryItem(item)) {
                    neutralizeMenuItem(item);
                }
            }
        }
    }

    private void disableClearHistoryFromMenuSelection() {
        MenuElement[] path = MenuSelectionManager.defaultManager().getSelectedPath();
        if (path == null || path.length == 0) {
            return;
        }
        for (MenuElement element : path) {
            neutralizeRecursively(element);
        }
    }

    private void neutralizeRecursively(MenuElement element) {
        if (element == null) {
            return;
        }

        Component component = element.getComponent();
        if (component instanceof JMenuItem) {
            JMenuItem item = (JMenuItem) component;
            if (isClearHistoryItem(item)) {
                neutralizeMenuItem(item);
            }
        }

        for (MenuElement child : element.getSubElements()) {
            neutralizeRecursively(child);
        }
    }

    private boolean isClearHistoryItem(JMenuItem item) {
        String text = item.getText();
        if (text == null) {
            return false;
        }
        String normalized = text.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("clear history") || normalized.startsWith("clear history ");
    }

    private void neutralizeMenuItem(JMenuItem item) {
        item.setEnabled(false);
        item.setArmed(false);
        item.setSelected(false);

        for (ActionListener listener : item.getActionListeners()) {
            item.removeActionListener(listener);
        }

        blockedEvents++;
        if (blockedEvents % 10 == 1) {
            stdout.println("[+] Neutralized '" + CLEAR_HISTORY_LABEL + "' menu item");
        }
    }
}
