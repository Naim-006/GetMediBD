package com.getmedbd.portals.customer.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;

/**
 * Main Customer Portal Swing UI for GetMediBD.
 * Supports responsive Desktop and Mobile layouts when resized.
 */
public class CustomerMainFrame extends JFrame {

    private static final int MOBILE_BREAKPOINT = 860;

    private JPanel navLinksPanel;
    private JButton mobileMenuButton;
    private JButton navCtaButton;

    private JPanel heroGridPanel;
    private JPanel leftHeroPanel;
    private JPanel rightPreviewPanel;

    private JLabel headlineLine1;
    private JLabel headlineLine2;
    private JLabel headlineLine3;

    private boolean isMobileLayout = false;

    public CustomerMainFrame() {
        setTitle("GetMediBD - Customer Portal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 740);
        setMinimumSize(new Dimension(390, 660));
        setLocationRelativeTo(null);

        initUI();
        setupResponsiveListener();
    }

    private void initUI() {
        JPanel rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(ThemeColors.PAGE_BG);

        rootPanel.add(createNavbar(), BorderLayout.NORTH);

        JPanel contentWrapper = new JPanel(new GridBagLayout());
        contentWrapper.setBackground(ThemeColors.PAGE_BG);
        contentWrapper.setBorder(new EmptyBorder(24, 32, 32, 32));

        heroGridPanel = new JPanel(new GridBagLayout());
        heroGridPanel.setOpaque(false);

        leftHeroPanel = createLeftHeroPanel();
        rightPreviewPanel = createRightPreviewPanel();

        GridBagConstraints wrapperGbc = new GridBagConstraints();
        wrapperGbc.gridx = 0;
        wrapperGbc.gridy = 0;
        wrapperGbc.weightx = 1.0;
        wrapperGbc.weighty = 1.0;
        wrapperGbc.fill = GridBagConstraints.HORIZONTAL;
        wrapperGbc.anchor = GridBagConstraints.NORTH;
        contentWrapper.add(heroGridPanel, wrapperGbc);

        JScrollPane scrollPane = new JScrollPane(contentWrapper);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        rootPanel.add(scrollPane, BorderLayout.CENTER);
        setContentPane(rootPanel);

        applyResponsiveLayout(getWidth());
    }

    private JPanel createNavbar() {
        JPanel navbar = new JPanel(new BorderLayout());
        navbar.setBackground(Color.WHITE);
        navbar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeColors.BORDER_LIGHT),
                new EmptyBorder(14, 28, 14, 28)
        ));

        // Left: Brand Logo + Name
        JPanel brandPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandPanel.setOpaque(false);

        RoundedPanel logoBox = new RoundedPanel(10, ThemeColors.PRIMARY_GREEN);
        logoBox.setPreferredSize(new Dimension(32, 32));
        logoBox.setLayout(new BorderLayout());
        JLabel plusIcon = new JLabel("+", JLabel.CENTER);
        plusIcon.setForeground(Color.WHITE);
        plusIcon.setFont(new Font("SansSerif", Font.BOLD, 20));
        logoBox.add(plusIcon, BorderLayout.CENTER);

        JLabel brandName = new JLabel("GetMediBD");
        brandName.setFont(ThemeColors.FONT_BRAND);
        brandName.setForeground(ThemeColors.TEXT_DARK);

        brandPanel.add(logoBox);
        brandPanel.add(brandName);

        // Center: Navigation Links (Desktop)
        navLinksPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 24, 6));
        navLinksPanel.setOpaque(false);
        String[] navItems = {"What We're Building", "Prescriptions", "Trust", "Bangladesh"};
        for (String item : navItems) {
            JLabel link = new JLabel(item);
            link.setFont(ThemeColors.FONT_NAV);
            link.setForeground(ThemeColors.TEXT_GRAY);
            link.setCursor(new Cursor(Cursor.HAND_CURSOR));
            navLinksPanel.add(link);
        }

        // Right: Stay Connected Button + Mobile Menu Button
        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);

        navCtaButton = new RoundedButton(
                "Stay Connected",
                20,
                ThemeColors.PRIMARY_GREEN,
                Color.WHITE,
                null
        );
        navCtaButton.setPreferredSize(new Dimension(145, 38));
        navCtaButton.addActionListener(e ->
                JOptionPane.showMessageDialog(this, "Welcome to GetMediBD Customer Portal!")
        );

        mobileMenuButton = new RoundedButton(
                "☰",
                10,
                Color.WHITE,
                ThemeColors.TEXT_DARK,
                ThemeColors.BORDER_LIGHT
        );
        mobileMenuButton.setPreferredSize(new Dimension(42, 38));
        mobileMenuButton.setVisible(false);
        mobileMenuButton.addActionListener(e -> showMobileMenu());

        rightActions.add(navCtaButton);
        rightActions.add(mobileMenuButton);

        navbar.add(brandPanel, BorderLayout.WEST);
        navbar.add(navLinksPanel, BorderLayout.CENTER);
        navbar.add(rightActions, BorderLayout.EAST);

        return navbar;
    }

    private void showMobileMenu() {
        JPopupMenu popup = new JPopupMenu();
        String[] items = {"What We're Building", "Prescriptions", "Trust", "Bangladesh", "Stay Connected"};
        for (String text : items) {
            JMenuItem menuItem = new JMenuItem(text);
            menuItem.setFont(ThemeColors.FONT_NAV);
            menuItem.addActionListener(e ->
                    JOptionPane.showMessageDialog(this, "Selected: " + text)
            );
            popup.add(menuItem);
        }
        popup.show(mobileMenuButton, 0, mobileMenuButton.getHeight());
    }

    private JPanel createLeftHeroPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(16, 8, 16, 16));

        // Status Pill
        RoundedPanel statusPill = new RoundedPanel(18, Color.WHITE, ThemeColors.BORDER_LIGHT);
        statusPill.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 5));
        statusPill.setMaximumSize(new Dimension(220, 32));
        statusPill.setAlignmentX(LEFT_ALIGNMENT);

        JLabel dot = new JLabel("●");
        dot.setForeground(ThemeColors.PRIMARY_GREEN);
        dot.setFont(new Font("SansSerif", Font.PLAIN, 10));

        JLabel statusText = new JLabel("Currently in Development");
        statusText.setFont(ThemeColors.FONT_SMALL);
        statusText.setForeground(ThemeColors.TEXT_DARK);

        statusPill.add(dot);
        statusPill.add(statusText);

        // Headline
        headlineLine1 = new JLabel("Healthcare,");
        headlineLine1.setFont(ThemeColors.FONT_HERO_DESKTOP);
        headlineLine1.setForeground(ThemeColors.TEXT_DARK);
        headlineLine1.setAlignmentX(LEFT_ALIGNMENT);

        headlineLine2 = new JLabel("Reimagined");
        headlineLine2.setFont(ThemeColors.FONT_HERO_DESKTOP);
        headlineLine2.setForeground(ThemeColors.PRIMARY_GREEN);
        headlineLine2.setAlignmentX(LEFT_ALIGNMENT);

        headlineLine3 = new JLabel("for Bangladesh.");
        headlineLine3.setFont(ThemeColors.FONT_HERO_DESKTOP);
        headlineLine3.setForeground(ThemeColors.TEXT_DARK);
        headlineLine3.setAlignmentX(LEFT_ALIGNMENT);

        // Subtitle
        JLabel subtitle = new JLabel(
                "<html><body style='width:380px'>"
                + "GetMediBD is building a smarter way to discover medicines and "
                + "connect customers with verified pharmacies — all from one platform."
                + "</body></html>"
        );
        subtitle.setFont(ThemeColors.FONT_BODY);
        subtitle.setForeground(ThemeColors.TEXT_GRAY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        // Action Buttons
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        buttonRow.setOpaque(false);
        buttonRow.setAlignmentX(LEFT_ALIGNMENT);

        RoundedButton primaryBtn = new RoundedButton(
                "Stay Connected  →",
                24,
                ThemeColors.PRIMARY_GREEN,
                Color.WHITE,
                null
        );
        primaryBtn.setPreferredSize(new Dimension(170, 44));

        RoundedButton secondaryBtn = new RoundedButton(
                "Explore What We're Building",
                24,
                Color.WHITE,
                ThemeColors.TEXT_DARK,
                ThemeColors.BORDER_LIGHT
        );
        secondaryBtn.setPreferredSize(new Dimension(225, 44));

        buttonRow.add(primaryBtn);
        buttonRow.add(secondaryBtn);

        // Trust Footer Row
        JPanel trustRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 6));
        trustRow.setOpaque(false);
        trustRow.setAlignmentX(LEFT_ALIGNMENT);
        trustRow.add(createTrustLabel("✓ Verified pharmacies"));
        trustRow.add(createTrustLabel("⌂ Multi-vendor marketplace"));
        trustRow.add(createTrustLabel("⌖ Built for Bangladesh"));

        panel.add(statusPill);
        panel.add(Box.createVerticalStrut(18));
        panel.add(headlineLine1);
        panel.add(headlineLine2);
        panel.add(headlineLine3);
        panel.add(Box.createVerticalStrut(16));
        panel.add(subtitle);
        panel.add(Box.createVerticalStrut(24));
        panel.add(buttonRow);
        panel.add(Box.createVerticalStrut(28));
        panel.add(trustRow);

        return panel;
    }

    private JLabel createTrustLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(ThemeColors.FONT_SMALL);
        label.setForeground(ThemeColors.TEXT_GRAY);
        return label;
    }

    private JPanel createRightPreviewPanel() {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setOpaque(false);
        container.setBorder(new EmptyBorder(8, 8, 8, 8));

        // Top floating badges row
        JPanel topBadges = new JPanel(new GridLayout(1, 2, 12, 0));
        topBadges.setOpaque(false);
        topBadges.setMaximumSize(new Dimension(480, 58));
        topBadges.add(createMiniFeatureCard("✓", "Verified Pharmacy", "Checked & approved"));
        topBadges.add(createMiniFeatureCard("⌖", "Nearby Pharmacy", "Find what's close"));

        // Main Medicine Availability Card
        RoundedPanel mainCard = new RoundedPanel(20, Color.WHITE, ThemeColors.BORDER_LIGHT);
        mainCard.setLayout(new BoxLayout(mainCard, BoxLayout.Y_AXIS));
        mainCard.setBorder(new EmptyBorder(18, 18, 18, 18));
        mainCard.setMaximumSize(new Dimension(480, 320));

        // Card Header
        JPanel cardHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        cardHeader.setOpaque(false);
        cardHeader.setAlignmentX(LEFT_ALIGNMENT);

        RoundedPanel cardIcon = new RoundedPanel(10, ThemeColors.PRIMARY_GREEN);
        cardIcon.setPreferredSize(new Dimension(34, 34));
        cardIcon.setLayout(new BorderLayout());
        JLabel pillEmoji = new JLabel("+", JLabel.CENTER);
        pillEmoji.setForeground(Color.WHITE);
        pillEmoji.setFont(new Font("SansSerif", Font.BOLD, 18));
        cardIcon.add(pillEmoji, BorderLayout.CENTER);

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);
        JLabel cardTitle = new JLabel("GetMediBD");
        cardTitle.setFont(ThemeColors.FONT_BOLD_SMALL);
        cardTitle.setForeground(ThemeColors.TEXT_DARK);
        JLabel cardSub = new JLabel("Medicine availability");
        cardSub.setFont(ThemeColors.FONT_SMALL);
        cardSub.setForeground(ThemeColors.TEXT_GRAY);
        titleStack.add(cardTitle);
        titleStack.add(cardSub);

        cardHeader.add(cardIcon);
        cardHeader.add(titleStack);

        // Search Box
        RoundedPanel searchBox = new RoundedPanel(12, ThemeColors.MINT_BG, null);
        searchBox.setLayout(new BorderLayout(8, 0));
        searchBox.setBorder(new EmptyBorder(8, 12, 8, 12));
        searchBox.setMaximumSize(new Dimension(440, 40));
        searchBox.setAlignmentX(LEFT_ALIGNMENT);

        JLabel searchIcon = new JLabel("🔍");
        searchIcon.setForeground(ThemeColors.TEXT_GRAY);
        JTextField searchField = new JTextField("Search medicines...");
        searchField.setBorder(null);
        searchField.setOpaque(false);
        searchField.setFont(ThemeColors.FONT_SMALL);
        searchField.setForeground(ThemeColors.TEXT_GRAY);

        searchBox.add(searchIcon, BorderLayout.WEST);
        searchBox.add(searchField, BorderLayout.CENTER);

        // Pharmacy Availability Rows
        mainCard.add(cardHeader);
        mainCard.add(Box.createVerticalStrut(14));
        mainCard.add(searchBox);
        mainCard.add(Box.createVerticalStrut(14));
        mainCard.add(createPharmacyRow("Verified Pharmacy", "Nearby · Dhaka", "In stock", true));
        mainCard.add(Box.createVerticalStrut(10));
        mainCard.add(createPharmacyRow("Verified Pharmacy", "Nearby · Dhaka", "Limited", false));
        mainCard.add(Box.createVerticalStrut(10));
        mainCard.add(createPharmacyRow("Verified Pharmacy", "Nearby · Dhaka", "In stock", true));

        // Bottom floating badges row
        JPanel bottomBadges = new JPanel(new GridLayout(1, 2, 12, 0));
        bottomBadges.setOpaque(false);
        bottomBadges.setMaximumSize(new Dimension(480, 64));
        bottomBadges.add(createMiniFeatureCard("📄", "Prescription", "Upload & match"));
        bottomBadges.add(createOrderStatusCard());

        container.add(topBadges);
        container.add(Box.createVerticalStrut(12));
        container.add(mainCard);
        container.add(Box.createVerticalStrut(12));
        container.add(bottomBadges);

        return container;
    }

    private JPanel createMiniFeatureCard(String icon, String title, String subtitle) {
        RoundedPanel card = new RoundedPanel(14, Color.WHITE, ThemeColors.BORDER_LIGHT);
        card.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 10));

        RoundedPanel iconBox = new RoundedPanel(8, ThemeColors.MINT_BG);
        iconBox.setPreferredSize(new Dimension(32, 32));
        iconBox.setLayout(new BorderLayout());
        JLabel iconLabel = new JLabel(icon, JLabel.CENTER);
        iconLabel.setForeground(ThemeColors.PRIMARY_GREEN);
        iconBox.add(iconLabel, BorderLayout.CENTER);

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(ThemeColors.FONT_BOLD_SMALL);
        t.setForeground(ThemeColors.TEXT_DARK);
        JLabel s = new JLabel(subtitle);
        s.setFont(new Font("SansSerif", Font.PLAIN, 11));
        s.setForeground(ThemeColors.TEXT_GRAY);
        textPanel.add(t);
        textPanel.add(s);

        card.add(iconBox);
        card.add(textPanel);
        return card;
    }

    private JPanel createOrderStatusCard() {
        RoundedPanel card = new RoundedPanel(14, Color.WHITE, ThemeColors.BORDER_LIGHT);
        card.setLayout(new BorderLayout(8, 4));
        card.setBorder(new EmptyBorder(8, 10, 8, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);

        RoundedPanel iconBox = new RoundedPanel(8, ThemeColors.MINT_BG);
        iconBox.setPreferredSize(new Dimension(28, 28));
        iconBox.setLayout(new BorderLayout());
        JLabel icon = new JLabel("🚚", JLabel.CENTER);
        iconBox.add(icon, BorderLayout.CENTER);

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);
        JLabel t = new JLabel("Order Status");
        t.setFont(ThemeColors.FONT_BOLD_SMALL);
        t.setForeground(ThemeColors.TEXT_DARK);
        JLabel s = new JLabel("Track every step");
        s.setFont(new Font("SansSerif", Font.PLAIN, 11));
        s.setForeground(ThemeColors.TEXT_GRAY);
        textPanel.add(t);
        textPanel.add(s);

        top.add(iconBox);
        top.add(textPanel);

        // Simple green progress bar
        JPanel barTrack = new JPanel(new BorderLayout());
        barTrack.setBackground(ThemeColors.BORDER_LIGHT);
        barTrack.setPreferredSize(new Dimension(100, 4));
        JPanel barFill = new JPanel();
        barFill.setBackground(ThemeColors.PRIMARY_GREEN);
        barFill.setPreferredSize(new Dimension(65, 4));
        barTrack.add(barFill, BorderLayout.WEST);

        card.add(top, BorderLayout.CENTER);
        card.add(barTrack, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createPharmacyRow(String name, String location, String badgeText, boolean inStock) {
        RoundedPanel row = new RoundedPanel(12, Color.WHITE, ThemeColors.BORDER_LIGHT);
        row.setLayout(new BorderLayout(10, 0));
        row.setBorder(new EmptyBorder(10, 12, 10, 12));
        row.setMaximumSize(new Dimension(440, 54));
        row.setAlignmentX(LEFT_ALIGNMENT);

        RoundedPanel iconBox = new RoundedPanel(8, ThemeColors.MINT_BG);
        iconBox.setPreferredSize(new Dimension(32, 32));
        iconBox.setLayout(new BorderLayout());
        JLabel shopIcon = new JLabel("🏥", JLabel.CENTER);
        iconBox.add(shopIcon, BorderLayout.CENTER);

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);
        JLabel nameLabel = new JLabel(name);
        nameLabel.setFont(ThemeColors.FONT_BOLD_SMALL);
        nameLabel.setForeground(ThemeColors.TEXT_DARK);
        JLabel locLabel = new JLabel(location);
        locLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        locLabel.setForeground(ThemeColors.TEXT_GRAY);
        info.add(nameLabel);
        info.add(locLabel);

        Color badgeBg = inStock ? ThemeColors.MINT_BG : ThemeColors.LIMITED_BG;
        Color badgeFg = inStock ? ThemeColors.PRIMARY_GREEN : ThemeColors.LIMITED_TEXT;

        RoundedPanel badge = new RoundedPanel(12, badgeBg);
        badge.setLayout(new BorderLayout());
        badge.setBorder(new EmptyBorder(4, 10, 4, 10));
        JLabel badgeLabel = new JLabel(badgeText);
        badgeLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        badgeLabel.setForeground(badgeFg);
        badge.add(badgeLabel, BorderLayout.CENTER);

        JPanel rightWrapper = new JPanel(new GridBagLayout());
        rightWrapper.setOpaque(false);
        rightWrapper.add(badge);

        row.add(iconBox, BorderLayout.WEST);
        row.add(info, BorderLayout.CENTER);
        row.add(rightWrapper, BorderLayout.EAST);

        return row;
    }

    private void setupResponsiveListener() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveLayout(getWidth());
            }
        });
    }

    private void applyResponsiveLayout(int width) {
        boolean shouldBeMobile = width < MOBILE_BREAKPOINT;
        if (heroGridPanel.getComponentCount() > 0 && shouldBeMobile == isMobileLayout) {
            return;
        }
        isMobileLayout = shouldBeMobile;

        navLinksPanel.setVisible(!isMobileLayout);
        navCtaButton.setVisible(!isMobileLayout);
        mobileMenuButton.setVisible(isMobileLayout);

        Font heroFont = isMobileLayout ? ThemeColors.FONT_HERO_MOBILE : ThemeColors.FONT_HERO_DESKTOP;
        headlineLine1.setFont(heroFont);
        headlineLine2.setFont(heroFont);
        headlineLine3.setFont(heroFont);

        heroGridPanel.removeAll();
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.weightx = 1.0;

        if (isMobileLayout) {
            // Mobile: Stack vertically (1 column)
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.insets = new Insets(0, 0, 24, 0);
            heroGridPanel.add(leftHeroPanel, gbc);

            gbc.gridx = 0;
            gbc.gridy = 1;
            gbc.insets = new Insets(0, 0, 0, 0);
            heroGridPanel.add(rightPreviewPanel, gbc);
        } else {
            // Desktop: Side-by-side (2 columns)
            gbc.gridx = 0;
            gbc.gridy = 0;
            gbc.weightx = 0.52;
            gbc.insets = new Insets(0, 0, 0, 24);
            heroGridPanel.add(leftHeroPanel, gbc);

            gbc.gridx = 1;
            gbc.gridy = 0;
            gbc.weightx = 0.48;
            gbc.insets = new Insets(0, 12, 0, 0);
            heroGridPanel.add(rightPreviewPanel, gbc);
        }

        heroGridPanel.revalidate();
        heroGridPanel.repaint();
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            CustomerMainFrame frame = new CustomerMainFrame();
            frame.setVisible(true);
        });
    }
}
