package com.chatbotain.foodorderapp;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.net.URI;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

public class FoodOrderApp extends JFrame {

    // ================= BUYER =================
    JPanel buyerChatContainer;
    JScrollPane buyerChatScroll;
    JTextField buyerInput;
    JTextField buyerAddressField;
    FancyButton buyerSendBtn;
    FancyButton historyBtn;
    FancyButton cartBtn;
    JLabel buyerInfoBar;
    JLabel cartLabel;
    JFrame sellersFrame;

    // cart panel in buyer side
    JTextArea cartArea;
    JLabel cartTotalLabel;
    FancyButton checkoutBtn;

    // ================= SELLERS =================
    static class SellerUI {
        int id;
        JTextArea chat;
        JPanel requestContainer;
        JScrollPane chatScroll;
        String waNumber;
        String shortVideoUrl;
        String address;

        SellerUI(int id) {
            this.id = id;
        }
    }

    List<SellerUI> sellers = new ArrayList<>();
    JLabel sellersInfoBar;

    // ================= TABLE =================
    JTable table;
    DefaultTableModel model;
    TableRowSorter<DefaultTableModel> sorter;

    int requestIdCounter = 1;
    int lastRequestId = -1;

    // ================= FILTER =================
    JTextField searchField;
    JCheckBox onlyAvailableCb;
    JCheckBox thisRequestOnlyCb;
    JComboBox<String> minRatingCb;
    JLabel catalogInfoBar;

    // recommendation card
    JLabel recTitle, recSub, recMeta;

    // ================= CART =================
    static class CartItem {
        int sellerId;
        String menu;
        int unitPrice;
        int qty;
        int reqId;

        CartItem(int sellerId, String menu, int unitPrice, int qty, int reqId) {
            this.sellerId = sellerId;
            this.menu = menu;
            this.unitPrice = unitPrice;
            this.qty = qty;
            this.reqId = reqId;
        }
    }

    List<CartItem> cart = new ArrayList<>();

    // ================= HISTORY =================
    static class PaymentRecord {
        final int reqId;
        final int sellerId;
        final String menu;
        final int qty;
        final int unitPrice;
        final int total;
        final String address;
        final String paymentMethod;
        final LocalDateTime paidAt;

        PaymentRecord(int reqId, int sellerId, String menu, int qty, int unitPrice, int total,
                      String address, String paymentMethod, LocalDateTime paidAt) {
            this.reqId = reqId;
            this.sellerId = sellerId;
            this.menu = menu;
            this.qty = qty;
            this.unitPrice = unitPrice;
            this.total = total;
            this.address = address;
            this.paymentMethod = paymentMethod;
            this.paidAt = paidAt;
        }
    }

    final List<PaymentRecord> history = new ArrayList<>();

    // ================= STYLES =================
    final Font fontMain  = new Font("Segoe UI", Font.PLAIN, 13);
    final Font fontBold  = new Font("Segoe UI", Font.BOLD, 13);
    final Font fontTitle = new Font("Segoe UI", Font.BOLD, 15);

    final Color bgTop    = new Color(250, 252, 255);
    final Color bgBottom = new Color(246, 248, 252);

    final Color ink   = new Color(25, 28, 40);
    final Color muted = new Color(92, 98, 120);

    final Color accentA = new Color(96, 165, 250);
    final Color accentB = new Color(167, 243, 208);
    final Color pinkA   = new Color(244, 114, 182);
    final Color pinkB   = new Color(253, 186, 220);
    final Color purpleA = new Color(167, 139, 250);
    final Color purpleB = new Color(221, 214, 254);

    final Color headerLeft  = new Color(253, 230, 138);
    final Color headerRight = new Color(251, 207, 232);

    final Color tableOdd  = new Color(252, 252, 254);
    final Color tableEven = new Color(248, 250, 252);
    final Color tableSel  = new Color(229, 231, 235);

    final Color bubbleMeBg    = new Color(219, 234, 254);
    final Color bubbleOtherBg = new Color(243, 244, 246);

    final NumberFormat rupiah = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
    final int SELLER_COUNT = 6;

    final double W_RATING = 0.60;
    final double W_PRICE  = 0.40;

    final DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm");

    public FoodOrderApp() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception ignored) {}

        setTitle("AIN foodCatl");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1280, 760));

        for (int i = 1; i <= SELLER_COUNT; i++) {
            SellerUI s = new SellerUI(i);
            if(i == 1){
    s.waNumber = "6287812953205";
}
else if(i == 2){
    s.waNumber = "6282121223229";
}
else if(i == 3){
    s.waNumber = "6289626937487";
}
else{
    s.waNumber = "628123456789" + i;
}
            s.shortVideoUrl = "https://www.youtube.com/results?search_query=street+food";
            s.address = "Street Food Stall " + i + " Cikarang Barat";
            sellers.add(s);
        }

        buildUI();
        applyFilters();

        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ================= ROOT UI =================
    void buildUI() {
        CalmBackground rootBg = new CalmBackground(bgTop, bgBottom);
        rootBg.setLayout(new BorderLayout());
        setContentPane(rootBg);

        JPanel buyer = buildBuyerPanel();
        JPanel catalog = buildCatalogPanel();

        JSplitPane splitBuyerCatalog = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buyer, catalog);
        splitBuyerCatalog.setResizeWeight(0.42);
        splitBuyerCatalog.setDividerSize(10);
        splitBuyerCatalog.setBorder(null);
        splitBuyerCatalog.setOpaque(false);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(14, 14, 14, 14));
        wrapper.add(buildTopRibbon(), BorderLayout.NORTH);
        wrapper.add(splitBuyerCatalog, BorderLayout.CENTER);

        rootBg.add(wrapper, BorderLayout.CENTER);

        openSellersWindow();
    }

    JPanel buildTopRibbon() {
        JPanel bar = new GlassCard(22, 0.72f);
        bar.setLayout(new BorderLayout(10, 10));
        bar.setBorder(new EmptyBorder(12, 14, 12, 14));

        JLabel title = new JLabel("AIN foodCatl");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(ink);

        JLabel subtitle = new JLabel("Multi-seller • Add Cart • Checkout in Cart • Map • Video • History");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(muted);

        JPanel left = new JPanel(new GridLayout(2, 1, 0, 2));
        left.setOpaque(false);
        left.add(title);
        left.add(subtitle);

        bar.add(left, BorderLayout.WEST);

        JPanel outer = new JPanel(new BorderLayout());
        outer.setOpaque(false);
        outer.setBorder(new EmptyBorder(0, 0, 12, 0));
        outer.add(bar, BorderLayout.CENTER);
        return outer;
    }

    void openSellersWindow() {

    if (sellersFrame != null) return;

    JPanel sellerPanel = buildSellersPanel();

    sellersFrame = new JFrame("Sellers - AIN foodCatl");
    sellersFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

    sellersFrame.setContentPane(sellerPanel);

    sellersFrame.pack();                 // ⭐ penting
    sellersFrame.setSize(560,760);       // ukuran pasti
    sellersFrame.setLocationRelativeTo(null); // muncul di tengah layar
    sellersFrame.setVisible(true);

    sellersFrame.addWindowListener(new WindowAdapter() {
        @Override
        public void windowClosed(WindowEvent e) {
            sellersFrame = null;
        }
    });
}
    // ================= BUYER PANEL =================
    JPanel buildBuyerPanel() {
        JPanel body = new JPanel(new BorderLayout(10, 10));
        body.setOpaque(false);

        buyerInfoBar = infoBar("Last request: -");

        JPanel addrRow = new JPanel(new BorderLayout(8, 8));
        addrRow.setOpaque(false);

        buyerAddressField = input("Buyer address (for delivery / map)");

        cartLabel = new JLabel("Cart (0)");
        cartLabel.setFont(fontBold);
        cartLabel.setForeground(ink);

        cartBtn = new FancyButton("Cart", purpleA, purpleB);
        cartBtn.addActionListener(e -> showCartDialog());

        historyBtn = new FancyButton("History", purpleA, purpleB);
        historyBtn.addActionListener(e -> showHistoryDialog());

        JPanel leftTools = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        leftTools.setOpaque(false);
        leftTools.add(cartBtn);
        leftTools.add(cartLabel);

        addrRow.add(leftTools, BorderLayout.WEST);
        addrRow.add(buyerAddressField, BorderLayout.CENTER);
        addrRow.add(historyBtn, BorderLayout.EAST);

        buyerChatContainer = new JPanel();
        buyerChatContainer.setLayout(new BoxLayout(buyerChatContainer, BoxLayout.Y_AXIS));
        buyerChatContainer.setOpaque(false);

        buyerChatScroll = new JScrollPane(buyerChatContainer);
        styleScroll(buyerChatScroll);

        buyerInput = input("Send request...");
        buyerSendBtn = new FancyButton("Send", accentA, accentB);
        buyerSendBtn.setEnabled(false);

        buyerInput.getDocument().addDocumentListener(new DocumentListener() {
            void update() {
                String t = buyerInput.getText().trim();
                buyerSendBtn.setEnabled(!t.isEmpty() && !t.equals("Send request..."));
            }
            public void insertUpdate(DocumentEvent e) { update(); }
            public void removeUpdate(DocumentEvent e) { update(); }
            public void changedUpdate(DocumentEvent e) { update(); }
        });

        buyerSendBtn.addActionListener(e -> sendMessage());
        buyerInput.addActionListener(e -> sendMessage());

        JPanel inputRow = new JPanel(new BorderLayout(8, 8));
        inputRow.setOpaque(false);
        inputRow.add(buyerInput, BorderLayout.CENTER);
        inputRow.add(buyerSendBtn, BorderLayout.EAST);

        JPanel topWrap = new JPanel(new BorderLayout(10, 10));
        topWrap.setOpaque(false);
        topWrap.add(buyerInfoBar, BorderLayout.NORTH);
        topWrap.add(addrRow, BorderLayout.CENTER);

        JPanel chatWrap = new JPanel(new BorderLayout(10, 10));
        chatWrap.setOpaque(false);
        chatWrap.add(topWrap, BorderLayout.NORTH);
        chatWrap.add(wrapSoft(buyerChatScroll), BorderLayout.CENTER);

        JPanel cartPanel = buildCartPanel();

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, chatWrap, cartPanel);
        split.setResizeWeight(0.68);
        split.setDividerSize(8);
        split.setBorder(null);
        split.setOpaque(false);

        body.add(split, BorderLayout.CENTER);
        body.add(inputRow, BorderLayout.SOUTH);

        return section("Buyer", body, accentA);
    }

    JPanel buildCartPanel() {
        JPanel panel = new GlassCard(18, 0.70f);
        panel.setLayout(new BorderLayout(8, 8));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("🛒 Your Cart");
        title.setFont(fontTitle);
        title.setForeground(ink);

        cartArea = new JTextArea();
        cartArea.setEditable(false);
        cartArea.setFont(fontMain);
        cartArea.setLineWrap(true);
        cartArea.setWrapStyleWord(true);
        cartArea.setText("Cart kosong");

        JScrollPane sp = new JScrollPane(cartArea);
        styleScroll(sp);

        cartTotalLabel = new JLabel("Subtotal: Rp0,00");
        cartTotalLabel.setFont(fontBold);
        cartTotalLabel.setForeground(ink);

        checkoutBtn = new FancyButton("Checkout", accentA, accentB);
        checkoutBtn.addActionListener(e -> checkoutCart());

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(cartTotalLabel, BorderLayout.WEST);
        bottom.add(checkoutBtn, BorderLayout.EAST);

        panel.add(title, BorderLayout.NORTH);
        panel.add(sp, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);

        return panel;
    }

    void sendMessage() {
        String text = buyerInput.getText().trim();
        if (text.isEmpty() || text.equals("Send request...")) return;

        int reqId = requestIdCounter++;
        lastRequestId = reqId;

        buyerInfoBar.setText("Last request: #" + lastRequestId);
        addBuyerBubble("You: " + text, true);

        String videoLink = generateFoodShortVideo(text);

        for (SellerUI s : sellers) {
            s.shortVideoUrl = videoLink;
            s.chat.append("Buyer: " + text + "\n");
            s.requestContainer.add(createRequestForSeller(text, reqId, s));
            s.requestContainer.add(Box.createVerticalStrut(10));
            s.requestContainer.revalidate();
            s.requestContainer.repaint();
        }

        buyerInput.setText("");
        applyFilters();
        refreshCatalogInfo();
        refreshSellersInfo();
    }

    void addBuyerBubble(String text, boolean isMe) {
        String ts = LocalTime.now().format(timeFmt);

        JPanel line = new JPanel();
        line.setOpaque(false);
        line.setLayout(new BoxLayout(line, BoxLayout.X_AXIS));

        ChatBubble bubble = new ChatBubble(
                text, ts, isMe,
                isMe ? bubbleMeBg : bubbleOtherBg,
                fontMain,
                isMe ? accentA : new Color(156, 163, 175)
        );

        int viewportW = Math.max(320, buyerChatScroll.getViewport().getWidth());
        int maxW = Math.max(220, (int) (viewportW * 0.72));
        bubble.setMaxBubbleWidth(maxW);

        if (isMe) {
            line.add(Box.createHorizontalGlue());
            line.add(bubble);
        } else {
            line.add(bubble);
            line.add(Box.createHorizontalGlue());
        }

        buyerChatContainer.add(line);
        buyerChatContainer.add(Box.createVerticalStrut(8));
        buyerChatContainer.revalidate();
        buyerChatContainer.repaint();

        SwingUtilities.invokeLater(() -> {
            JScrollBar sb = buyerChatScroll.getVerticalScrollBar();
            sb.setValue(sb.getMaximum());
        });
    }

    static class ChatBubble extends JPanel {
        private final JTextArea message;
        private final JLabel time;
        private final boolean isMe;
        private final Color bgColor;
        private final Color tailAccent;
        private int maxBubbleWidth = 320;

        ChatBubble(String text, String ts, boolean isMe, Color bg, Font font, Color tailAccent) {
            this.isMe = isMe;
            this.bgColor = bg;
            this.tailAccent = tailAccent;

            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(2, 2, 2, 2));

            message = new JTextArea(text);
            message.setFont(font);
            message.setForeground(new Color(17, 24, 39));
            message.setOpaque(false);
            message.setEditable(false);
            message.setLineWrap(true);
            message.setWrapStyleWord(true);
            message.setBorder(new EmptyBorder(10, 12, 2, 12));

            time = new JLabel(ts);
            time.setFont(font.deriveFont(Font.PLAIN, 11f));
            time.setForeground(new Color(107, 114, 128));
            time.setBorder(new EmptyBorder(0, 12, 8, 12));
            time.setHorizontalAlignment(SwingConstants.RIGHT);

            add(message, BorderLayout.CENTER);
            add(time, BorderLayout.SOUTH);
        }

        void setMaxBubbleWidth(int w) {
            this.maxBubbleWidth = w;
            message.setSize(new Dimension(maxBubbleWidth, Short.MAX_VALUE));
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            int w = Math.min(maxBubbleWidth, 560);
            message.setSize(new Dimension(w, Short.MAX_VALUE));
            Dimension md = message.getPreferredSize();
            Dimension td = time.getPreferredSize();

            int tailW = 10;
            int width = Math.max(md.width, td.width) + 18 + tailW;
            int height = md.height + td.height + 14;
            return new Dimension(width, height);
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int arc = 18, pad = 2, tailW = 10;
            int x = pad + (isMe ? 0 : tailW);
            int y = pad;
            int w = getWidth() - pad * 2 - tailW;
            int h = getHeight() - pad * 2;

            RoundRectangle2D rr = new RoundRectangle2D.Float(x, y, w, h, arc, arc);

            g2.setColor(new Color(0, 0, 0, 12));
            g2.fill(new RoundRectangle2D.Float(x + 1, y + 2, w, h, arc, arc));

            g2.setColor(bgColor);
            g2.fill(rr);

            g2.setColor(new Color(0, 0, 0, 18));
            g2.draw(rr);

            Polygon tail = new Polygon();
            int midY = y + 18;
            if (isMe) {
                int tx = x + w;
                tail.addPoint(tx, midY);
                tail.addPoint(tx + tailW, midY + 6);
                tail.addPoint(tx, midY + 12);
            } else {
                int tx = x;
                tail.addPoint(tx, midY);
                tail.addPoint(tx - tailW, midY + 6);
                tail.addPoint(tx, midY + 12);
            }

            g2.setColor(bgColor);
            g2.fillPolygon(tail);
            g2.setColor(new Color(tailAccent.getRed(), tailAccent.getGreen(), tailAccent.getBlue(), 60));
            g2.drawPolygon(tail);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ================= CATALOG =================
    JPanel buildCatalogPanel() {
        JPanel body = new JPanel(new BorderLayout(10, 10));
        body.setOpaque(false);

        catalogInfoBar = infoBar("Menus shown: 0");
        JPanel filterBar = buildCatalogFilterBar();

        model = new DefaultTableModel(
                new String[]{"Seller","Menu","UnitPrice","Qty","Total","Rating","Status","Action","ReqID","Stock"}, 0
        ) {
            public boolean isCellEditable(int row, int col) {
                return col == 7;
            }
        };

        table = new JTable(model);
        table.setFont(fontMain);
        table.setRowHeight(34);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 8));
        table.setSelectionBackground(tableSel);
        table.setSelectionForeground(ink);
        table.setGridColor(new Color(0, 0, 0, 0));
        table.setOpaque(false);

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        TableCellRenderer zebra = new ZebraCellRenderer(tableOdd, tableEven, ink, tableSel);
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(zebra);
        }

        JTableHeader header = table.getTableHeader();
        header.setFont(fontBold);
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(10, 34));
        header.setDefaultRenderer(new GradientHeaderRenderer(headerLeft, headerRight, ink));

        table.getColumn("Action").setCellRenderer(new BtnRender());
        table.getColumn("Action").setCellEditor(new BtnEditor());

        hideColumn("ReqID");

        setColWidth("Seller", 58);
        setColWidth("Qty", 44);
        setColWidth("Rating", 62);
        setColWidth("Status", 90);
        setColWidth("Action", 108);

        JScrollPane tableScroll = new JScrollPane(table);
        styleScroll(tableScroll);

        FancyButton aiBest = new FancyButton("AI Best", accentA, accentB);
        aiBest.addActionListener(e -> showAIBestCurrentReq());

        FancyButton cheapest = new FancyButton("Cheapest", purpleA, purpleB);
        cheapest.addActionListener(e -> showCheapestCurrentReq());

        FancyButton contactSeller = new FancyButton("Message Seller", pinkA, pinkB);
        contactSeller.addActionListener(e -> messageSelectedSeller());

        FancyButton openVideo = new FancyButton("Short Video", purpleA, purpleB);
        openVideo.addActionListener(e -> openSelectedSellerVideo());

        FancyButton openMap = new FancyButton("Open Map", accentA, accentB);
        openMap.addActionListener(e -> openMapForAddress());

        JPanel actions = new JPanel(new GridLayout(1, 5, 10, 10));
        actions.setOpaque(false);
        actions.add(aiBest);
        actions.add(cheapest);
        actions.add(contactSeller);
        actions.add(openVideo);
        actions.add(openMap);

        JPanel recCard = buildRecommendationCard();

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(filterBar);
        top.add(Box.createVerticalStrut(8));
        top.add(catalogInfoBar);

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setOpaque(false);
        center.add(wrapSoft(tableScroll), BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.add(actions);
        bottom.add(Box.createVerticalStrut(10));
        bottom.add(recCard);

        body.add(top, BorderLayout.NORTH);
        body.add(center, BorderLayout.CENTER);
        body.add(bottom, BorderLayout.SOUTH);

        SwingUtilities.invokeLater(() -> {
            applyFilters();
            refreshCatalogInfo();
        });

        return section("Catalog", body, accentA);
    }

    JPanel buildCatalogFilterBar() {
        JPanel bar = new GlassCard(18, 0.70f);
        bar.setLayout(new GridBagLayout());
        bar.setBorder(new EmptyBorder(10, 10, 10, 10));

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.gridy = 0;
        gc.fill = GridBagConstraints.HORIZONTAL;

        JLabel sLbl = new JLabel("Search");
        sLbl.setFont(fontBold);
        sLbl.setForeground(ink);

        searchField = new JTextField();
        searchField.setFont(fontMain);
        searchField.setBorder(new CompoundBorder(new LineBorder(new Color(0, 0, 0, 20), 1, true), new EmptyBorder(8, 10, 8, 10)));
        searchField.setBackground(new Color(255, 255, 255));

       onlyAvailableCb = new JCheckBox("Only Available");
       onlyAvailableCb.setOpaque(false);
       onlyAvailableCb.setFont(fontMain);
       onlyAvailableCb.setForeground(ink);
       onlyAvailableCb.addActionListener(e -> applyFilters());
        thisRequestOnlyCb = new JCheckBox("This Request Only", true);
        thisRequestOnlyCb.setOpaque(false);
        thisRequestOnlyCb.setFont(fontMain);
        thisRequestOnlyCb.setForeground(ink);

        JLabel rLbl = new JLabel("Min Rating");
        rLbl.setFont(fontBold);
        rLbl.setForeground(ink);

        minRatingCb = new JComboBox<>(new String[]{"Any", "3.0+", "3.5+", "4.0+", "4.5+", "5.0"});
        minRatingCb.setFont(fontMain);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            void update() { applyFilters(); }
            public void insertUpdate(DocumentEvent e) { update(); }
            public void removeUpdate(DocumentEvent e) { update(); }
            public void changedUpdate(DocumentEvent e) { update(); }
        });

        thisRequestOnlyCb.addActionListener(e -> applyFilters());
        minRatingCb.addActionListener(e -> applyFilters());

        gc.gridx = 0; gc.weightx = 0; bar.add(sLbl, gc);
        gc.gridx = 1; gc.weightx = 1.0; bar.add(searchField, gc);
        gc.gridx = 2; gc.weightx = 0; bar.add(onlyAvailableCb, gc);
        gc.gridx = 3; gc.weightx = 0; bar.add(thisRequestOnlyCb, gc);
        gc.gridx = 4; gc.weightx = 0; bar.add(rLbl, gc);
        gc.gridx = 5; gc.weightx = 0; bar.add(minRatingCb, gc);
        return bar;
    }

    JPanel buildRecommendationCard() {
        JPanel card = new GlassCard(18, 0.70f);
        card.setLayout(new BorderLayout(8, 8));
        card.setBorder(new EmptyBorder(10, 12, 10, 12));

        JLabel t = new JLabel("Recommendation");
        t.setFont(fontTitle);
        t.setForeground(ink);

        recTitle = new JLabel("—");
        recTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        recTitle.setForeground(ink);

        recSub = new JLabel("Run AI Best / Cheapest to see result here.");
        recSub.setFont(fontMain);
        recSub.setForeground(muted);

        recMeta = new JLabel(" ");
        recMeta.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        recMeta.setForeground(new Color(107, 114, 128));

        JPanel mid = new JPanel();
        mid.setOpaque(false);
        mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
        mid.add(recTitle);
        mid.add(Box.createVerticalStrut(4));
        mid.add(recSub);
        mid.add(Box.createVerticalStrut(6));
        mid.add(recMeta);

        card.add(t, BorderLayout.NORTH);
        card.add(mid, BorderLayout.CENTER);
        return card;
    }

    void updateRecommendation(String type, int modelRow, double scoreOrMinus) {
        String seller = String.valueOf(model.getValueAt(modelRow, 0));
        String menu = String.valueOf(model.getValueAt(modelRow, 1));
        String unit = String.valueOf(model.getValueAt(modelRow, 2));
        String rating = String.valueOf(model.getValueAt(modelRow, 5));
        String status = String.valueOf(model.getValueAt(modelRow, 6));

        recTitle.setText(type + ": " + menu);
        recSub.setText("Seller " + seller + " • " + unit + " • Rating " + rating);
        if (scoreOrMinus >= 0) {
            recMeta.setText("Status: " + status + " • Score: " + String.format(Locale.US, "%.3f", scoreOrMinus));
        } else {
            recMeta.setText("Status: " + status);
        }
    }

    void refreshCatalogInfo() {
        int shown = table.getRowCount();
        int total = model.getRowCount();
        String req = (lastRequestId == -1) ? "-" : ("#" + lastRequestId);
        catalogInfoBar.setText("Request: " + req + " • Menus shown: " + shown + " • Total stored: " + total);
    }

    void hideColumn(String colName) {
        TableColumn col = table.getColumn(colName);
        table.removeColumn(col);
    }

    void setColWidth(String colName, int w) {
        TableColumn col = table.getColumn(colName);
        col.setMinWidth(w);
        col.setPreferredWidth(w);
        col.setMaxWidth(w + 160);
    }

    // ================= SELLERS PANEL =================
    JPanel buildSellersPanel() {
        JPanel body = new JPanel(new BorderLayout(10, 10));
        body.setOpaque(false);

        sellersInfoBar = infoBar("Active sellers: " + SELLER_COUNT);

        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);

        for (SellerUI s : sellers) {
            list.add(createSellerCard(s));
            list.add(Box.createVerticalStrut(12));
        }

        JScrollPane scroll = new JScrollPane(list);
        styleScroll(scroll);

        JPanel center = new JPanel(new BorderLayout(10, 10));
        center.setOpaque(false);
        center.add(sellersInfoBar, BorderLayout.NORTH);
        center.add(wrapSoft(scroll), BorderLayout.CENTER);

        body.add(center, BorderLayout.CENTER);
        return section("Sellers", body, pinkA);
    }

    void refreshSellersInfo() {
        sellersInfoBar.setText("Active sellers: " + SELLER_COUNT + " • Last request: " + (lastRequestId == -1 ? "-" : "#" + lastRequestId));
    }

    JPanel createSellerCard(SellerUI s) {
        JPanel wrap = new GlassCard(20, 0.70f);
        wrap.setLayout(new BorderLayout(10, 10));
        wrap.setBorder(new EmptyBorder(12, 12, 12, 12));
        wrap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 520));

        JLabel title = new JLabel("Seller " + s.id + " • WA: " + s.waNumber);
        title.setFont(fontTitle);
        title.setForeground(ink);

        JLabel vid = new JLabel("Short video: " + s.shortVideoUrl);
        vid.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        vid.setForeground(muted);

        JLabel addr = new JLabel("Address: " + s.address);
        addr.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        addr.setForeground(muted);

        FancyButton openMapSeller = new FancyButton("Open Map", accentA, accentB);
        FancyButton readyBtn = new FancyButton("Order Ready", pinkA, pinkB);

readyBtn.addActionListener(e -> {

    s.chat.append("Order READY\n");

    showToast("🍜 Your food from Seller " + s.id + " is READY!");

});

readyBtn.addActionListener(e -> {

    s.chat.append("Order READY\n");

    addBuyerBubble(
        "Seller " + s.id + " says your food is READY 🍜",
        false
    );

});
        openMapSeller.addActionListener(e -> {
            String buyerAddr = buyerAddressField.getText().trim();
            if (buyerAddr.isEmpty() || buyerAddr.equalsIgnoreCase("Buyer address (for delivery / map)")) {
                JOptionPane.showMessageDialog(this, "buyer address belum diisi");
                return;
            }
            String mapUrl = "https://www.google.com/maps/search/?api=1&query=" + urlEncode(buyerAddr);
            openUrl(mapUrl);
        });

        s.chat = new JTextArea();
        s.chat.setEditable(false);
        s.chat.setFont(fontMain);
        s.chat.setLineWrap(true);
        s.chat.setWrapStyleWord(true);
        s.chat.setRows(3);
        s.chat.setForeground(new Color(55, 65, 81));
        s.chat.setBackground(new Color(255, 255, 255));

        s.chatScroll = new JScrollPane(s.chat);
        s.chatScroll.setPreferredSize(new Dimension(100, 90));
        styleScroll(s.chatScroll);

        s.requestContainer = new JPanel();
        s.requestContainer.setLayout(new BoxLayout(s.requestContainer, BoxLayout.Y_AXIS));
        s.requestContainer.setOpaque(false);

        JPanel reqWrap = new JPanel(new BorderLayout());
        reqWrap.setOpaque(false);
        reqWrap.add(s.requestContainer, BorderLayout.NORTH);

        JPanel head = new JPanel(new BorderLayout(10, 0));
        head.setOpaque(false);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(title);
        left.add(Box.createVerticalStrut(4));
        left.add(vid);
        left.add(Box.createVerticalStrut(4));
        left.add(addr);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
right.setOpaque(false);

right.add(openMapSeller);
right.add(readyBtn);
        head.add(left, BorderLayout.CENTER);
        head.add(right, BorderLayout.EAST);

        wrap.add(head, BorderLayout.NORTH);
        wrap.add(wrapSoft(s.chatScroll), BorderLayout.CENTER);
        wrap.add(wrapSoft(reqWrap), BorderLayout.SOUTH);

        JPanel outer = new JPanel(new BorderLayout());
        outer.setOpaque(false);
        outer.add(wrap, BorderLayout.CENTER);
        return outer;
    }

    JPanel createRequestForSeller(String text, int reqId, SellerUI seller) {
        JPanel c = new GlassCard(18, 0.68f);
        c.setLayout(new BorderLayout(10, 10));
        c.setBorder(new EmptyBorder(10, 10, 10, 10));

        JLabel title = new JLabel("Request #" + reqId);
        title.setFont(fontBold);
        title.setForeground(ink);

        JLabel subtitle = new JLabel(text);
        subtitle.setFont(fontMain);
        subtitle.setForeground(muted);

        JPanel head = new JPanel(new BorderLayout(4, 4));
        head.setOpaque(false);
        head.add(title, BorderLayout.NORTH);
        head.add(subtitle, BorderLayout.CENTER);

        JTextField m1 = input("Menu");
        JTextField p1 = input("Unit Price");
        JTextField r1 = input("Rating 1-5");
        JTextField s1 = input("Stock");

        JTextField m2 = input("Menu");
        JTextField p2 = input("Unit Price");
        JTextField r2 = input("Rating 1-5");
        JTextField s2 = input("Stock");

        JTextField m3 = input("Menu");
        JTextField p3 = input("Unit Price");
        JTextField r3 = input("Rating 1-5");
        JTextField s3 = input("Stock");

        JPanel grid = new JPanel(new GridLayout(3, 1, 8, 8));
        grid.setOpaque(false);
        grid.add(row4(m1, p1, r1, s1));
        grid.add(row4(m2, p2, r2, s2));
        grid.add(row4(m3, p3, r3, s3));

        FancyButton send = new FancyButton("Send", accentA, accentB);
        JPanel btns = new JPanel(new GridLayout(1, 1, 10, 10));
        btns.setOpaque(false);
        btns.add(send);

        send.addActionListener(e -> {

    addMenuTrack(reqId, seller.id, m1, p1, r1, s1);
    addMenuTrack(reqId, seller.id, m2, p2, r2, s2);
    addMenuTrack(reqId, seller.id, m3, p3, r3, s3);

    addBuyerBubble("Seller " + seller.id + " sent menus", false);
    seller.chat.append("Sent menus\n");

    lock(m1, p1, r1, s1,
         m2, p2, r2, s2,
         m3, p3, r3, s3);

    send.setEnabled(false);

    applyFilters();
    refreshCatalogInfo();
});

        c.add(head, BorderLayout.NORTH);
        c.add(grid, BorderLayout.CENTER);
        c.add(btns, BorderLayout.SOUTH);

        return c;
    }

    void lock(JTextField... fields) {
        for (JTextField f : fields) f.setEnabled(false);
    }

    // ================= FILTER =================
    void applyFilters() {
        if (sorter == null) return;

        final String q = (searchField == null) ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        final boolean onlyAvail = (onlyAvailableCb != null) && onlyAvailableCb.isSelected();
        final boolean thisReqOnly = (thisRequestOnlyCb != null) && thisRequestOnlyCb.isSelected();
        final double minRating = getMinRating();

        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                int reqId = toInt(entry.getStringValue(8), -1);

                String menu = safe(entry.getStringValue(1)).toLowerCase(Locale.ROOT);
                String status = safe(entry.getStringValue(6));
                double rating = toDouble(safe(entry.getStringValue(5)), 0);

                if (thisReqOnly && lastRequestId != -1 && reqId != lastRequestId) return false;
                if (onlyAvail && !status.equalsIgnoreCase("Available")) return false;
                if (rating < minRating) return false;
                if (!q.isEmpty() && !menu.contains(q)) return false;

                return true;
            }
        });

        refreshCatalogInfo();
    }

    double getMinRating() {
        if (minRatingCb == null) return 0;
        String s = String.valueOf(minRatingCb.getSelectedItem());
        if (s == null || s.equals("Any")) return 0;
        try {
            s = s.replace("+", "").trim();
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0;
        }
    }

    // ================= AI =================
    void showAIBestCurrentReq() {
        if (lastRequestId == -1) {
            addBuyerBubble("AI: send a request first", false);
            return;
        }

        List<Integer> rows = new ArrayList<>();
        int minPrice = Integer.MAX_VALUE;
        int maxPrice = Integer.MIN_VALUE;

        for (int r = 0; r < model.getRowCount(); r++) {
            int reqId = toInt(String.valueOf(model.getValueAt(r, 8)), -1);
            if (reqId != lastRequestId) continue;

            rows.add(r);
            int unit = parsePrice(String.valueOf(model.getValueAt(r, 2)));
            minPrice = Math.min(minPrice, unit);
            maxPrice = Math.max(maxPrice, unit);
        }

        if (rows.isEmpty()) {
            addBuyerBubble("AI: no menu yet for this request", false);
            return;
        }

        int priceRange = Math.max(1, maxPrice - minPrice);

        int bestRow = -1;
        double bestScore = -1;

        for (int r : rows) {
            double rating = parseRating(String.valueOf(model.getValueAt(r, 5)));
            int unit = parsePrice(String.valueOf(model.getValueAt(r, 2)));

            double ratingNorm = clamp01(rating / 5.0);
            double cheapNorm = 1.0 - ((unit - minPrice) / (double) priceRange);
            cheapNorm = clamp01(cheapNorm);

            double score = (W_RATING * ratingNorm) + (W_PRICE * cheapNorm);

            if (score > bestScore) {
                bestScore = score;
                bestRow = r;
            }
        }

        if (bestRow == -1) return;

        thisRequestOnlyCb.setSelected(true);
        onlyAvailableCb.setSelected(false);
        applyFilters();

        selectAndScrollToModelRow(bestRow);
        addBuyerBubble(
                "AI Best: " + model.getValueAt(bestRow, 1) + " • " +
                model.getValueAt(bestRow, 2) + " • Rating " +
                model.getValueAt(bestRow, 5) + " • Seller " +
                model.getValueAt(bestRow, 0),
                false
        );

        updateRecommendation("AI Best", bestRow, bestScore);
    }

    void showCheapestCurrentReq() {
        if (lastRequestId == -1) {
            addBuyerBubble("Cheapest: send a request first", false);
            return;
        }

        int bestRow = -1;
        int bestPrice = Integer.MAX_VALUE;

        for (int r = 0; r < model.getRowCount(); r++) {
            int reqId = toInt(String.valueOf(model.getValueAt(r, 8)), -1);
            if (reqId != lastRequestId) continue;

            int unit = parsePrice(String.valueOf(model.getValueAt(r, 2)));
            if (unit < bestPrice) {
                bestPrice = unit;
                bestRow = r;
            }
        }

        if (bestRow == -1) {
            addBuyerBubble("Cheapest: no menu yet for this request", false);
            return;
        }

        thisRequestOnlyCb.setSelected(true);
        applyFilters();

        selectAndScrollToModelRow(bestRow);
        addBuyerBubble("Cheapest: " + model.getValueAt(bestRow, 1) + " (" + model.getValueAt(bestRow, 2) + ")", false);

        updateRecommendation("Cheapest", bestRow, -1);
    }

    void selectAndScrollToModelRow(int modelRow) {
        int viewRow = table.convertRowIndexToView(modelRow);
        if (viewRow < 0) return;
        table.setRowSelectionInterval(viewRow, viewRow);
        Rectangle rect = table.getCellRect(viewRow, 0, true);
        table.scrollRectToVisible(rect);
    }

    // ================= TABLE BUTTONS =================
    class BtnRender extends JButton implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            FancyButton b = new FancyButton("Add Cart", pinkA, pinkB);
            b.setFont(fontBold);
            b.setPreferredSize(new Dimension(108, 30));
            return b;
        }
    }

    class BtnEditor extends DefaultCellEditor {
        JButton b;
        int viewRow;

        BtnEditor() {
            super(new JTextField());
            b = new FancyButton("Add Cart", pinkA, pinkB);
            b.addActionListener(e -> click());
        }

        @Override
        public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int row, int c) {
            viewRow = row;
            b.setText("Add Cart");
            return b;
        }

        void click() {
            int modelRow = table.convertRowIndexToModel(viewRow);
            if (modelRow < 0) {
                fireEditingStopped();
                return;
            }

            String status = String.valueOf(model.getValueAt(modelRow, 6));
            if (!status.equalsIgnoreCase("Available")) {
                fireEditingStopped();
                return;
            }

            int qty = askQty();
            if (qty <= 0) {
                fireEditingStopped();
                return;
            }

            int sellerId = toInt(String.valueOf(model.getValueAt(modelRow, 0)), -1);
            String menu = String.valueOf(model.getValueAt(modelRow, 1));
            int unit = parsePrice(String.valueOf(model.getValueAt(modelRow, 2)));
            int reqId = toInt(String.valueOf(model.getValueAt(modelRow, 8)), -1);

            addToCart(sellerId, menu, unit, qty, reqId);

            addBuyerBubble(
                    "Added to cart: " + menu + " x" + qty +
                    " • Seller " + sellerId +
                    " • Subtotal " + rupiah.format(unit * qty),
                    false
            );

            fireEditingStopped();
        }
    }

    void addToCart(int sellerId, String menu, int unit, int qty, int reqId) {

    int stock = 0;

    for(int r = 0; r < model.getRowCount(); r++){
        int sId = toInt(String.valueOf(model.getValueAt(r, 0)), -1);
        String m = String.valueOf(model.getValueAt(r, 1));

        if(sId == sellerId && m.equalsIgnoreCase(menu)){
            stock = toInt(String.valueOf(model.getValueAt(r, 9)), 0);
            break;
        }
    }

    for (CartItem c : cart) {
        if (c.sellerId == sellerId && c.menu.equalsIgnoreCase(menu)) {

            if(c.qty + qty > stock){
                JOptionPane.showMessageDialog(
                    null,
                    "Stock tidak cukup. Stock tersedia: " + stock
                );
                return;
            }

            c.qty += qty;
            refreshCartUI();
            return;
        }
    }

    if(qty > stock){
        JOptionPane.showMessageDialog(
            null,
            "Stock tidak cukup. Stock tersedia: " + stock
        );
        return;
    }

    cart.add(new CartItem(sellerId, menu, unit, qty, reqId));
    refreshCartUI();
}

    int askQty() {
        SpinnerNumberModel nm = new SpinnerNumberModel(1, 1, 50, 1);
        JSpinner sp = new JSpinner(nm);
        int ok = JOptionPane.showConfirmDialog(this, sp, "Quantity", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) return 0;
        return (Integer) sp.getValue();
    }

    // ================= CART =================
    void refreshCartUI() {
        if (cartArea == null) return;

        if (cart.isEmpty()) {
            cartArea.setText("Cart kosong");
            cartTotalLabel.setText("Subtotal: Rp0,00");
            if (cartLabel != null) cartLabel.setText("Cart (0)");
            return;
        }

        StringBuilder sb = new StringBuilder();
        int total = 0;

        Map<Integer, List<CartItem>> grouped = new LinkedHashMap<>();
        for (CartItem c : cart) {
            grouped.computeIfAbsent(c.sellerId, k -> new ArrayList<>()).add(c);
        }

        for (Map.Entry<Integer, List<CartItem>> entry : grouped.entrySet()) {
            sb.append("Seller ").append(entry.getKey()).append("\n");
            for (CartItem c : entry.getValue()) {
                int subtotal = c.unitPrice * c.qty;
                sb.append("- ")
                  .append(c.menu)
                  .append(" x")
                  .append(c.qty)
                  .append(" = ")
                  .append(rupiah.format(subtotal))
                  .append("\n");
                total += subtotal;
            }
            sb.append("\n");
        }

        cartArea.setText(sb.toString());
        cartTotalLabel.setText("Subtotal: " + rupiah.format(total));
        if (cartLabel != null) cartLabel.setText("Cart (" + cart.size() + ")");
    }

    void showCartDialog() {
        if (cart.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Cart kosong");
            return;
        }

        StringBuilder sb = new StringBuilder();
        int total = 0;
        for (CartItem c : cart) {
            int subtotal = c.unitPrice * c.qty;
            sb.append("Seller ").append(c.sellerId)
              .append(" • ").append(c.menu)
              .append(" x").append(c.qty)
              .append(" = ").append(rupiah.format(subtotal))
              .append("\n");
            total += subtotal;
        }
        sb.append("\nTotal: ").append(rupiah.format(total));

        JTextArea ta = new JTextArea(sb.toString());
        ta.setEditable(false);
        ta.setFont(fontMain);

        JOptionPane.showMessageDialog(this, new JScrollPane(ta), "Your Cart", JOptionPane.INFORMATION_MESSAGE);
    }

    void checkoutCart() {
        if (cart.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Cart kosong");
            return;
        }

        String addr = buyerAddressField.getText().trim();
        if (addr.isEmpty() || addr.equalsIgnoreCase("Buyer address (for delivery / map)")) {
            JOptionPane.showMessageDialog(this, "isi alamat buyer dulu ya");
            return;
        }

        int total = 0;
        StringBuilder summary = new StringBuilder("CHECKOUT SUMMARY\n--------------------------\n");

        for (CartItem c : cart) {
            int subtotal = c.unitPrice * c.qty;
            total += subtotal;

            summary.append("Seller ").append(c.sellerId)
                   .append(" • ").append(c.menu)
                   .append(" x").append(c.qty)
                   .append(" = ").append(rupiah.format(subtotal))
                   .append("\n");
        }

        summary.append("\nTotal: ").append(rupiah.format(total));

        String[] methods = {"Cash", "Transfer", "E-Wallet"};
        String method = (String) JOptionPane.showInputDialog(
                this,
                summary + "\n\nChoose payment method:",
                "Checkout",
                JOptionPane.PLAIN_MESSAGE,
                null,
                methods,
                methods[0]
        );

        if (method == null) return;

        for (CartItem c : cart) {
            int subtotal = c.unitPrice * c.qty;
            history.add(new PaymentRecord(
                    c.reqId,
                    c.sellerId,
                    c.menu,
                    c.qty,
                    c.unitPrice,
                    subtotal,
                    addr,
                    method,
                    LocalDateTime.now()
            ));
             for(int r = 0; r < model.getRowCount(); r++){
        int sId = toInt(String.valueOf(model.getValueAt(r, 0)), -1);
        String m = String.valueOf(model.getValueAt(r, 1));

        if(sId == c.sellerId && m.equalsIgnoreCase(c.menu)){
            int oldStock = toInt(String.valueOf(model.getValueAt(r, 9)), 0);
            int newStock = oldStock - c.qty;
            if(newStock < 0) newStock = 0;

            model.setValueAt(newStock, r, 9);

            if(newStock == 0){
                model.setValueAt("Out of Stock", r, 6);
            } else {
                model.setValueAt("Available", r, 6);
            }

            break;
        }
    }

            SellerUI seller = getSellerById(c.sellerId);
            if (seller != null) {
                seller.chat.append("New paid order: " + c.menu + " x" + c.qty + "\n");
            }
        }

        addBuyerBubble("Checkout successful! Payment: " + method + " • Total " + rupiah.format(total), false);

        cart.clear();
        refreshCartUI();
    }

    // ================= CONTACT / VIDEO / MAP =================
    void messageSelectedSeller() {
        int modelRow = getSelectedModelRow();
        if (modelRow < 0) {
            JOptionPane.showMessageDialog(this, "pilih 1 menu dulu");
            return;
        }
        int sellerId = toInt(String.valueOf(model.getValueAt(modelRow, 0)), -1);
        SellerUI s = getSellerById(sellerId);
        if (s == null) return;

        String menu = String.valueOf(model.getValueAt(modelRow, 1));
        String msg = "hi seller " + sellerId + ", i want " + menu;

        String waUrl = "https://wa.me/" + s.waNumber + "?text=" + urlEncode(msg);
        openUrl(waUrl);
    }

    void openSelectedSellerVideo() {
        int modelRow = getSelectedModelRow();
        if (modelRow < 0) {
            JOptionPane.showMessageDialog(this, "pilih 1 menu dulu");
            return;
        }
        int sellerId = toInt(String.valueOf(model.getValueAt(modelRow, 0)), -1);
        SellerUI s = getSellerById(sellerId);
        if (s == null) return;
        openUrl(s.shortVideoUrl);
    }

    void openMapForAddress(){

    if(cart.isEmpty()){
        JOptionPane.showMessageDialog(this,"Cart kosong");
        return;
    }

    // ambil seller yang ada di cart
    LinkedHashSet<Integer> sellerIds = new LinkedHashSet<>();

    for(CartItem c : cart){
        sellerIds.add(c.sellerId);
    }

    if(sellerIds.isEmpty()){
        JOptionPane.showMessageDialog(this,"Tidak ada seller di cart");
        return;
    }

    // buat pilihan seller
    String[] options = new String[sellerIds.size()];
    int i = 0;

    for(Integer id : sellerIds){
        options[i++] = "Seller " + id;
    }

    String chosen = (String) JOptionPane.showInputDialog(
            this,
            "Choose seller location",
            "Open Map",
            JOptionPane.PLAIN_MESSAGE,
            null,
            options,
            options[0]
    );

    if(chosen == null) return;

    int sellerId = Integer.parseInt(chosen.replace("Seller ",""));

    SellerUI s = getSellerById(sellerId);

    if(s == null){
        JOptionPane.showMessageDialog(this,"Seller tidak ditemukan");
        return;
    }

    String mapUrl = "https://www.google.com/maps/search/?api=1&query=" + urlEncode(s.address);

    openUrl(mapUrl);
}
    int getSelectedModelRow() {
        int vr = table.getSelectedRow();
        if (vr < 0) return -1;
        return table.convertRowIndexToModel(vr);
    }

    SellerUI getSellerById(int id) {
        for (SellerUI s : sellers) {
            if (s.id == id) return s;
        }
        return null;
    }

    void openUrl(String url) {
        try {
            Desktop.getDesktop().browse(new URI(url));
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "failed open link:\n" + url);
        }
    }

    String urlEncode(String s) {
        try {
            return java.net.URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }

    String generateFoodShortVideo(String request) {
        if (request == null || request.trim().isEmpty()) {
            return "https://www.youtube.com/results?search_query=street+food";
        }

        try {
            String query = request + " street food shorts";
            return "https://www.youtube.com/results?search_query=" +
                    java.net.URLEncoder.encode(query, "UTF-8");
        } catch (Exception e) {
            return "https://www.youtube.com/results?search_query=street+food";
        }
    }

    // ================= HISTORY =================
    void showHistoryDialog() {
        if (history.isEmpty()) {
            JOptionPane.showMessageDialog(this, "history masih kosong");
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("PAYMENT HISTORY\n============================\n");
        int i = 1;
        for (PaymentRecord r : history) {
            sb.append(i++).append(") ")
              .append("Req#").append(r.reqId)
              .append(" • Seller ").append(r.sellerId)
              .append("\n   ").append(r.menu)
              .append(" x").append(r.qty)
              .append("  unit ").append(rupiah.format(r.unitPrice))
              .append("\n   total ").append(rupiah.format(r.total))
              .append("\n   ").append(r.paymentMethod)
              .append("\n   ").append(r.address)
              .append("\n   ").append(r.paidAt)
              .append("\n----------------------------\n");
        }

        JTextArea ta = new JTextArea(sb.toString());
        ta.setFont(new Font("Monospaced", Font.PLAIN, 12));
        ta.setEditable(false);

        JOptionPane.showMessageDialog(this, new JScrollPane(ta), "History", JOptionPane.INFORMATION_MESSAGE);
    }

    // ================= MENU HELPERS =================
    void addMenuTrack(int reqId, int sellerId, JTextField m, JTextField p, JTextField ratingField, JTextField stockField) {
        if (m.getText().startsWith("Menu") || p.getText().startsWith("Unit Price") || ratingField.getText().startsWith("Rating")) return;

        int unit = parseInputPrice(p.getText());
        if (unit <= 0) return;
        
        int stock = toInt(stockField.getText(), 0);

        String status;

        if(stock <= 0){
            status = "Out of Stock";
        }else{
            status = "Available";
}

        double rating = parseRating(ratingField.getText());
        if (rating <= 0) rating = 3.0;

        model.addRow(new Object[]{
    sellerId,
    m.getText(),
    unit,
    1,
    unit,
    rating,
    status,
    "Add Cart",
    reqId,
    stock
});
    }

    int parseInputPrice(String text) {
        if (text == null) return 0;
        text = text.trim();
        if (text.isEmpty()) return 0;

        text = text.replace("Rp", "")
                   .replace("rp", "")
                   .replace(" ", "");

        if (text.contains(",")) {
            text = text.substring(0, text.indexOf(','));
        }

        text = text.replace(".", "");
        text = text.replaceAll("[^0-9]", "");

        if (text.isEmpty()) return 0;

        try {
            return Integer.parseInt(text);
        } catch (Exception e) {
            return 0;
        }
    }

    int parsePrice(String formatted) {
        if (formatted == null) return 0;

        String cleaned = formatted.replace("Rp", "")
                                  .replace("rp", "")
                                  .replace(" ", "");

        if (cleaned.contains(",")) {
            cleaned = cleaned.substring(0, cleaned.indexOf(','));
        }

        cleaned = cleaned.replace(".", "");
        cleaned = cleaned.replaceAll("[^0-9]", "");

        if (cleaned.isEmpty()) return 0;

        try {
            return Integer.parseInt(cleaned);
        } catch (Exception e) {
            return 0;
        }
    }

    double parseRating(String text) {
        String cleaned = text.replaceAll("[^0-9.]", "");
        if (cleaned.isEmpty()) return 0;
        try {
            double v = Double.parseDouble(cleaned);
            return Math.max(0, Math.min(5, v));
        } catch (Exception e) {
            return 0;
        }
    }

    double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    JTextField input(String ph) {
        JTextField f = new JTextField(ph);
        f.setFont(fontMain);
        f.setForeground(new Color(107, 114, 128));
        f.setBorder(new CompoundBorder(new LineBorder(new Color(0, 0, 0, 20), 1, true), new EmptyBorder(9, 10, 9, 10)));
        f.setBackground(Color.WHITE);
        f.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (f.getText().equals(ph)) {
                    f.setText("");
                    f.setForeground(new Color(17, 24, 39));
                }
            }
            public void focusLost(FocusEvent e) {
                if (f.getText().isEmpty()) {
                    f.setText(ph);
                    f.setForeground(new Color(107, 114, 128));
                }
            }
        });
        return f;
    }

    JPanel row3(JTextField a, JTextField b, JTextField c) {
        JPanel p = new JPanel(new GridLayout(1, 3, 8, 8));
        p.setOpaque(false);
        p.add(a);
        p.add(b);
        p.add(c);
        return p;
    }
    JPanel row4(JTextField a, JTextField b, JTextField c, JTextField d){

    JPanel p = new JPanel(new GridLayout(1,4,8,8));
    p.setOpaque(false);

    p.add(a);
    p.add(b);
    p.add(c);
    p.add(d);

    return p;
}

    JLabel infoBar(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        l.setForeground(new Color(55, 65, 81));
        l.setBorder(new CompoundBorder(
                new LineBorder(new Color(0, 0, 0, 14), 1, true),
                new EmptyBorder(8, 10, 8, 10)
        ));
        l.setOpaque(true);
        l.setBackground(new Color(255, 255, 255, 200));
        return l;
    }

    JPanel section(String titleText, JComponent body, Color accent) {
        JPanel outer = new GlassCard(24, 0.72f);
        outer.setLayout(new BorderLayout(10, 10));
        outer.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel title = new JLabel(titleText);
        title.setFont(fontTitle);
        title.setForeground(ink);

        JPanel underline = new JPanel() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 140));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 999, 999);
                g2.dispose();
            }
        };
        underline.setOpaque(false);
        underline.setPreferredSize(new Dimension(40, 6));

        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);
        head.add(title, BorderLayout.WEST);
        head.add(underline, BorderLayout.SOUTH);

        outer.add(head, BorderLayout.NORTH);
        outer.add(body, BorderLayout.CENTER);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(outer, BorderLayout.CENTER);
        return wrap;
    }

    JComponent wrapSoft(JComponent inner) {
        JPanel p = new GlassCard(20, 0.68f);
        p.setLayout(new BorderLayout());
        p.setBorder(new EmptyBorder(10, 10, 10, 10));
        p.add(inner, BorderLayout.CENTER);
        return p;
    }

    void styleScroll(JScrollPane sp) {
        sp.setWheelScrollingEnabled(true);
        sp.setBorder(new EmptyBorder(0, 0, 0, 0));
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        sp.setFocusable(false);
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(12, 0));
    }

    // ================= RENDERERS =================
    static class ZebraCellRenderer extends DefaultTableCellRenderer {
        private final Color odd, even, ink, sel;

        ZebraCellRenderer(Color odd, Color even, Color ink, Color sel) {
            this.odd = odd;
            this.even = even;
            this.ink = ink;
            this.sel = sel;
            setBorder(new EmptyBorder(6, 10, 6, 10));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            c.setForeground(ink);

if(column == 2 || column == 4){
    try{
        int price = (Integer) value;
        c.setText("Rp" + String.format("%,d", price));
    }catch(Exception e){
        c.setText(String.valueOf(value));
    }
}

c.setOpaque(true);
c.setBackground(isSelected ? sel : ((row % 2 == 0) ? even : odd));
return c;
        }
    }

    static class GradientHeaderRenderer extends DefaultTableCellRenderer {
        private final Color a, b, text;

        GradientHeaderRenderer(Color a, Color b, Color text) {
            this.a = a;
            this.b = b;
            this.text = text;
            setHorizontalAlignment(CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            l.setForeground(text);
            l.setFont(new Font("Segoe UI", Font.BOLD, 13));
            l.setBorder(new EmptyBorder(6, 10, 6, 10));
            return new HeaderPaintPanel(l, a, b);
        }

        static class HeaderPaintPanel extends JPanel {
            private final JLabel label;
            private final Color a, b;

            HeaderPaintPanel(JLabel label, Color a, Color b) {
                this.label = label;
                this.a = a;
                this.b = b;
                setLayout(new BorderLayout());
                add(label, BorderLayout.CENTER);
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, a, getWidth(), getHeight(), b));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        }
    }

    // ================= UI COMPONENTS =================
    static class GlassCard extends JPanel {
        private final int radius;
        private final float alpha;

        GlassCard(int radius, float alpha) {
            this.radius = radius;
            this.alpha = alpha;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();

            g2.setColor(new Color(0, 0, 0, 12));
            g2.fillRoundRect(2, 3, w - 4, h - 4, radius, radius);

            g2.setComposite(AlphaComposite.SrcOver.derive(alpha));
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, w - 4, h - 4, radius, radius);

            g2.setComposite(AlphaComposite.SrcOver);
            g2.setColor(new Color(0, 0, 0, 14));
            g2.drawRoundRect(0, 0, w - 5, h - 5, radius, radius);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class CalmBackground extends JPanel {
        private final Color top, bottom;

        CalmBackground(Color top, Color bottom) {
            this.top = top;
            this.bottom = bottom;
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, top, 0, getHeight(), bottom));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    static class FancyButton extends JButton {
        private final Color a, b;

        FancyButton(String text, Color a, Color b) {
            super(text);
            this.a = a;
            this.b = b;
            setFocusPainted(false);
            setBorder(new EmptyBorder(10, 14, 10, 14));
            setForeground(Color.WHITE);
            setFont(new Font("Segoe UI", Font.BOLD, 13));
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            Color a2 = a, b2 = b;

            if (!isEnabled()) {
                a2 = new Color(156, 163, 175);
                b2 = new Color(209, 213, 219);
            } else if (getModel().isPressed()) {
                a2 = a.darker();
                b2 = b.darker();
            }

            g2.setPaint(new GradientPaint(0, 0, a2, w, h, b2));
            g2.fillRoundRect(0, 0, w, h, 16, 16);

            g2.setColor(new Color(0, 0, 0, 18));
            g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ================= HELPERS =================
    static String safe(String s) {
        return s == null ? "" : s;
    }

    static int toInt(String s, int def) {
        if (s == null) return def;
        String cleaned = s.replaceAll("[^0-9]", "");
        if (cleaned.isEmpty()) return def;
        try {
            return Integer.parseInt(cleaned);
        } catch (Exception e) {
            return def;
        }
    }

    static double toDouble(String s, double def) {
        try {
            return Double.parseDouble(s.replaceAll("[^0-9.]", ""));
        } catch (Exception e) {
            return def;
        }
    }
void showToast(String message){

    JWindow toast = new JWindow();

    JPanel panel = new JPanel();
    panel.setBackground(new Color(30,30,30));
    panel.setBorder(new EmptyBorder(12,18,12,18));
    panel.setLayout(new BorderLayout());

    JLabel label = new JLabel(message);
    label.setForeground(Color.WHITE);
    label.setFont(new Font("Segoe UI", Font.BOLD, 13));

    panel.add(label, BorderLayout.CENTER);

    toast.add(panel);
    toast.pack();

    Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();

    int x = screen.width - toast.getWidth() - 40;
    int y = screen.height - toast.getHeight() - 80;

    toast.setLocation(x,y);
    toast.setAlwaysOnTop(true);
    toast.setVisible(true);

    new javax.swing.Timer(3000, e -> {
        toast.setVisible(false);
        toast.dispose();
    }).start();
}
    // ================= MAIN =================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(FoodOrderApp::new);
    }
}