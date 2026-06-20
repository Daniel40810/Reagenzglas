package com.dan.progress;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.plaf.basic.BasicSliderUI;

/**
 * Demo-Frame für ReagenzglasBar.
 * Zeigt 4 Reagenzgläser, einen gemeinsamen Slider und
 * individuelle Mini-Slider pro Glas.
 */
public class ReagenzglasDemo extends JFrame {

    // ── Farbpalette (ModernUI) ─────────────────────────────────────────────
    private static final Color BG_DARK   = new Color(0x12, 0x14, 0x1E);
    private static final Color BG_PANEL  = new Color(0x1C, 0x1F, 0x2E);
    private static final Color BG_CARD   = new Color(0x22, 0x26, 0x38);
    private static final Color GRAD_L    = new Color(0x8B, 0x00, 0x24);
    private static final Color GRAD_R    = new Color(0x00, 0xB5, 0xAD);
    private static final Color ACCENT    = new Color(0xFF, 0xD7, 0x00);
    private static final Color TEXT_W    = Color.WHITE;
    private static final Color TEXT_DIM  = new Color(160, 170, 200);

    // ── Liquid-Farb-Presets ────────────────────────────────────────────────
    private static final Color[][] PRESETS = {
        { new Color(0x00,0xB5,0xAD), new Color(0x8B,0x00,0x24) },  // Türkis/Weinrot
        { new Color(0xFF,0x8C,0x00), new Color(0x8B,0x00,0x24) },  // Orange/Weinrot
        { new Color(0x00,0xCC,0x66), new Color(0x00,0x44,0x22) },  // Grün
        { new Color(0x99,0x33,0xFF), new Color(0x22,0x00,0x55) },  // Lila
    };
    private static final String[] LABELS = { "Reagenz A", "Reagenz B", "Reagenz C", "Reagenz D" };

    private ReagenzglasBar[] bars  = new ReagenzglasBar[4];
    private JSlider[]       sliders = new JSlider[4];
    private JLabel[]        pctLabels = new JLabel[4];
    private JSlider         masterSlider;
    private JLabel          masterLabel;

    // ──────────────────────────────────────────────────────────────────────
    public ReagenzglasDemo() {
        super("⚗  Reagenzglas-Demo");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        getContentPane().setBackground(BG_DARK);
        setLayout(new BorderLayout(0, 0));

        add(buildHeader(),  BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Header
    // ═══════════════════════════════════════════════════════════════════════
    private JComponent buildHeader() {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0,0,GRAD_L, getWidth(),0,GRAD_R);
                g2.setPaint(gp);
                g2.fillRect(0,0,getWidth(),getHeight());
            }
        };
        p.setPreferredSize(new Dimension(0, 56));
        p.setBorder(new EmptyBorder(10,20,10,20));

        JLabel title = new JLabel("⚗  Reagenzglas-ProgressBar  Demo");
        title.setFont(new Font("Segoe UI", Font.BOLD, 18));
        title.setForeground(TEXT_W);

        JLabel sub = new JLabel("by ModernUI / com.dan.progress");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        sub.setForeground(new Color(255,255,255,140));

        JPanel text = new JPanel(new GridLayout(2,1,0,1));
        text.setOpaque(false);
        text.add(title); text.add(sub);
        p.add(text, BorderLayout.WEST);
        return p;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Center — 4 Karten
    // ═══════════════════════════════════════════════════════════════════════
    private JComponent buildCenter() {
        JPanel outer = new JPanel(new GridLayout(1, 4, 16, 0));
        outer.setBackground(BG_DARK);
        outer.setBorder(new EmptyBorder(20, 20, 10, 20));

        for (int i = 0; i < 4; i++) {
            outer.add(buildCard(i));
        }
        return outer;
    }

    private JComponent buildCard(int idx) {
        JPanel card = new JPanel(new BorderLayout(0, 8)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(BG_CARD);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),18,18);
                // Subtiler Rand
                g2.setColor(new Color(255,255,255,18));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,18,18);
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(16, 12, 16, 12));

        // Titel
        JLabel lbl = new JLabel(LABELS[idx], SwingConstants.CENTER);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(TEXT_DIM);
        card.add(lbl, BorderLayout.NORTH);

        // Reagenzglas
        bars[idx] = new ReagenzglasBar();
        bars[idx].setLiquidColorTop(PRESETS[idx][0]);
        bars[idx].setLiquidColorBottom(PRESETS[idx][1]);
        bars[idx].setPreferredSize(new Dimension(52, 200));
        bars[idx].setAlignmentX(Component.CENTER_ALIGNMENT);

        JPanel barWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        barWrap.setOpaque(false);
        barWrap.add(bars[idx]);
        card.add(barWrap, BorderLayout.CENTER);

        // Unterer Bereich: Prozent + Mini-Slider
        JPanel bottom = new JPanel(new BorderLayout(0, 4));
        bottom.setOpaque(false);

        pctLabels[idx] = new JLabel("0%", SwingConstants.CENTER);
        pctLabels[idx].setFont(new Font("Segoe UI", Font.BOLD, 20));
        pctLabels[idx].setForeground(TEXT_W);
        bottom.add(pctLabels[idx], BorderLayout.NORTH);

        sliders[idx] = buildMiniSlider(idx);
        bottom.add(sliders[idx], BorderLayout.CENTER);

        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Footer — Master-Slider
    // ═══════════════════════════════════════════════════════════════════════
    private JComponent buildFooter() {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setBackground(BG_PANEL);
        p.setBorder(new CompoundBorder(
            new MatteBorder(1, 0, 0, 0, new Color(255,255,255,20)),
            new EmptyBorder(14, 24, 18, 24)
        ));

        JLabel lbl = new JLabel("Alle gleichzeitig:");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lbl.setForeground(TEXT_W);
        lbl.setPreferredSize(new Dimension(145, 30));
        p.add(lbl, BorderLayout.WEST);

        masterSlider = buildMasterSlider();
        p.add(masterSlider, BorderLayout.CENTER);

        masterLabel = new JLabel("0%", SwingConstants.RIGHT);
        masterLabel.setFont(new Font("Segoe UI", Font.BOLD, 22));
        masterLabel.setForeground(ACCENT);
        masterLabel.setPreferredSize(new Dimension(58, 30));
        p.add(masterLabel, BorderLayout.EAST);

        // Schnell-Buttons
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        btnRow.setOpaque(false);
        int[] presetVals = {0, 25, 50, 75, 100};
        for (int v : presetVals) {
            JButton btn = makeQuickBtn(v + "%");
            final int val = v;
            btn.addActionListener(e -> {
                masterSlider.setValue(val);
                setAllBars(val);
            });
            btnRow.add(btn);
        }
        // Zufalls-Button
        JButton rndBtn = makeQuickBtn("🎲 Zufall");
        rndBtn.addActionListener(e -> randomizeBars());
        btnRow.add(rndBtn);

        JPanel south = new JPanel(new BorderLayout());
        south.setBackground(BG_PANEL);
        south.add(btnRow, BorderLayout.CENTER);

        JPanel wrapper = new JPanel(new BorderLayout(0, 8));
        wrapper.setBackground(BG_PANEL);
        wrapper.setBorder(new EmptyBorder(0, 24, 12, 24));
        wrapper.add(p, BorderLayout.NORTH);
        wrapper.add(south, BorderLayout.CENTER);
        return wrapper;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Slider-Fabriken
    // ═══════════════════════════════════════════════════════════════════════
    private JSlider buildMiniSlider(int idx) {
        JSlider s = new JSlider(JSlider.VERTICAL, 0, 100, 0);
        s.setOpaque(false);
        s.setPaintTicks(false);
        s.setPaintLabels(false);
        s.setPreferredSize(new Dimension(30, 120));
        s.setUI(new ModernSliderUI(s, PRESETS[idx][0], true));
        s.addChangeListener(e -> {
            int v = s.getValue();
            bars[idx].setValue(v);
            pctLabels[idx].setText(v + "%");
            // Master-Label aktual. wenn alle gleich
            syncMasterLabel();
        });
        return s;
    }

    private JSlider buildMasterSlider() {
        JSlider s = new JSlider(0, 100, 0);
        s.setOpaque(false);
        s.setPaintTicks(false);
        s.setPaintLabels(false);
        s.setUI(new ModernSliderUI(s, ACCENT, false));
        s.addChangeListener(e -> {
            int v = s.getValue();
            masterLabel.setText(v + "%");
            setAllBars(v);
        });
        return s;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  Hilfs-Methoden
    // ═══════════════════════════════════════════════════════════════════════
    private void setAllBars(int v) {
        for (int i = 0; i < 4; i++) {
            sliders[i].setValue(v);
            bars[i].setValue(v);
            pctLabels[i].setText(v + "%");
        }
    }

    private void randomizeBars() {
        for (int i = 0; i < 4; i++) {
            int v = (int)(Math.random() * 101);
            sliders[i].setValue(v);
            bars[i].setValue(v);
            pctLabels[i].setText(v + "%");
        }
        masterSlider.setValue(0);
        masterLabel.setText("–");
    }

    private void syncMasterLabel() {
        int first = sliders[0].getValue();
        for (int i = 1; i < 4; i++) {
            if (sliders[i].getValue() != first) { masterLabel.setText("–"); return; }
        }
        masterSlider.setValue(first);
        masterLabel.setText(first + "%");
    }

    private JButton makeQuickBtn(String txt) {
        JButton b = new JButton(txt) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isArmed()
                    ? new Color(0x5A, 0x00, 0x18)
                    : getModel().isRollover()
                        ? new Color(0x3A, 0x3F, 0x58)
                        : new Color(0x2A, 0x2E, 0x42);
                g2.setColor(bg);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),8,8);
                g2.setColor(new Color(255,255,255,40));
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,8,8);
                super.paintComponent(g);
            }
        };
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setForeground(TEXT_W);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(80, 28));
        return b;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  ModernSliderUI — schlanker Custom-Slider im ModernUI-Stil
    // ═══════════════════════════════════════════════════════════════════════
    private static class ModernSliderUI extends BasicSliderUI {
        private final Color thumbColor;
        private final boolean vertical;

        ModernSliderUI(JSlider s, Color thumbColor, boolean vertical) {
            super(s);
            this.thumbColor = thumbColor;
            this.vertical   = vertical;
        }

        @Override public void paintTrack(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Rectangle t = trackRect;
            if (vertical) {
                int cx = t.x + t.width / 2;
                g2.setColor(new Color(255,255,255,25));
                g2.fillRoundRect(cx - 3, t.y, 6, t.height, 6, 6);
                // Gefüllter Teil (unten bis Thumb)
                int thumbY = thumbRect.y + thumbRect.height / 2;
                int fillH  = (t.y + t.height) - thumbY;
                if (fillH > 0) {
                    GradientPaint gp = new GradientPaint(0, thumbY, thumbColor,
                            0, t.y + t.height, thumbColor.darker());
                    g2.setPaint(gp);
                    g2.fillRoundRect(cx - 3, thumbY, 6, fillH, 6, 6);
                }
            } else {
                int cy = t.y + t.height / 2;
                g2.setColor(new Color(255,255,255,25));
                g2.fillRoundRect(t.x, cy - 3, t.width, 6, 6, 6);
                // Gefüllter Teil (links bis Thumb)
                int thumbX = thumbRect.x + thumbRect.width / 2;
                int fillW  = thumbX - t.x;
                if (fillW > 0) {
                    GradientPaint gp = new GradientPaint(t.x, 0, GRAD_L, thumbX, 0, thumbColor);
                    g2.setPaint(gp);
                    g2.fillRoundRect(t.x, cy - 3, fillW, 6, 6, 6);
                }
            }
        }

        @Override public void paintThumb(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Rectangle r = thumbRect;
            int sz = vertical ? r.width : r.height;
            int x  = r.x + (r.width - sz) / 2;
            int y  = r.y + (r.height - sz) / 2;
            // Schatten
            g2.setColor(new Color(0,0,0,60));
            g2.fillOval(x + 1, y + 2, sz, sz);
            // Thumb
            g2.setColor(thumbColor);
            g2.fillOval(x, y, sz, sz);
            // Glanz
            g2.setColor(new Color(255,255,255,90));
            g2.fillOval(x + sz/5, y + sz/6, sz/3, sz/3);
            // Rand
            g2.setColor(new Color(255,255,255,60));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawOval(x, y, sz, sz);
        }

        @Override public void paintFocus(Graphics g) { /* kein Fokus-Rahmen */ }
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  main
    // ═══════════════════════════════════════════════════════════════════════
    public static void main(String[] args) throws Exception {
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        // Schärfere Rendering-Hints global
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        SwingUtilities.invokeLater(ReagenzglasDemo::new);
    }
}
