import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Main desktop control panel window.
 *
 * Layout:
 *  - Top bar: title, port info
 *  - Left: log area
 *  - Right: tabbed pane, one tab per connected device
 *
 * Style: dark background (#1A1A2E), monospace font, neon accents (#E94560, #0F3460).
 */
public class MainFrame extends JFrame {

    private final LegionRatDesktop server;
    private final JTabbedPane deviceTabs;
    private final JTextArea logArea;

    public MainFrame(LegionRatDesktop server, int port) {
        super("LegionRat Control Panel");
        this.server = server;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 750);
        setLocationRelativeTo(null);

        // Dark theme defaults
        UIManager.put("Panel.background", new Color(0x1A1A2E));
        UIManager.put("TabbedPane.background", new Color(0x16213E));
        UIManager.put("TabbedPane.foreground", new Color(0xE94560));
        UIManager.put("TabbedPane.selected", new Color(0x0F3460));
        UIManager.put("Button.background", new Color(0x0F3460));
        UIManager.put("Button.foreground", Color.WHITE);
        UIManager.put("Label.foreground", new Color(0xCCCCCC));
        UIManager.put("TextField.background", new Color(0x16213E));
        UIManager.put("TextField.foreground", Color.WHITE);
        UIManager.put("TextArea.background", new Color(0x0F0F1A));
        UIManager.put("TextArea.foreground", new Color(0x00FF41));
        UIManager.put("Table.background", new Color(0x16213E));
        UIManager.put("Table.foreground", new Color(0xCCCCCC));
        UIManager.put("TableHeader.background", new Color(0x0F3460));
        UIManager.put("TableHeader.foreground", Color.WHITE);
        UIManager.put("ScrollPane.background", new Color(0x1A1A2E));
        UIManager.put("TitledBorder.titleColor", new Color(0xE94560));
        SwingUtilities.updateComponentTreeUI(this);

        Font mono = new Font(Font.MONOSPACED, Font.PLAIN, 13);
        Font monoBold = new Font(Font.MONOSPACED, Font.BOLD, 14);

        /* ---- Top bar ---- */
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topBar.setBackground(new Color(0x16213E));
        JLabel title = new JLabel("  LEGI0NRAT  ");
        title.setFont(new Font(Font.MONOSPACED, Font.BOLD, 22));
        title.setForeground(new Color(0xE94560));
        topBar.add(title);
        JLabel subtitle = new JLabel("Control Panel — Port " + port);
        subtitle.setFont(mono);
        subtitle.setForeground(new Color(0x8B8B8B));
        topBar.add(subtitle);

        /* ---- Split pane: left = log, right = device tabs ---- */
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setDividerLocation(350);
        split.setBackground(new Color(0x1A1A2E));

        // Log area
        logArea = new JTextArea();
        logArea.setFont(mono);
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBorder(new EmptyBorder(8, 8, 8, 8));
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(0x0F3460)),
                "  LOG  ", TitledBorder.LEFT, TitledBorder.TOP, monoBold, new Color(0xE94560)));

        // Device tabs
        deviceTabs = new JTabbedPane();
        deviceTabs.setFont(monoBold);

        split.setLeftComponent(logScroll);
        split.setRightComponent(deviceTabs);

        /* ---- Layout ---- */
        getContentPane().setBackground(new Color(0x1A1A2E));
        add(topBar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

        appendLog("LegionRat control panel started");
        appendLog("Waiting for phone connections on port " + port + " …");
    }

    /* ------ Device tab management ------ */

    void addDeviceTab(DeviceConnection dc) {
        DeviceTab tab = new DeviceTab(dc, server);
        dc.setTab(tab);
        deviceTabs.addTab(dc.getDeviceLabel(), tab);
        deviceTabs.setSelectedComponent(tab);
        appendLog("Tab added for " + dc.getDeviceLabel());
    }

    void removeDeviceTab(DeviceConnection dc) {
        for (int i = 0; i < deviceTabs.getTabCount(); i++) {
            Component c = deviceTabs.getComponentAt(i);
            if (c instanceof DeviceTab && ((DeviceTab) c).getDeviceConnection() == dc) {
                deviceTabs.remove(i);
                break;
            }
        }
        appendLog("Tab removed for " + dc.getDeviceLabel());
    }

    /* ------ Log ------ */

    void appendLog(String msg) {
        String ts = new SimpleDateFormat("HH:mm:ss").format(new Date());
        logArea.append("[" + ts + "] " + msg + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }
}
