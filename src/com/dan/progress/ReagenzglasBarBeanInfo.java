package com.dan.progress;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.beans.*;

/**
 * ReagenzglasBarBeanInfo — NetBeans-Palette-Integration.
 *
 * Registriert alle Bean-Properties von ReagenzglasBar und liefert
 * ein vollständig gezeichnetes Reagenzglas-Icon in 16x16 und 32x32.
 *
 * Palette einrichten:
 *   Tools → Palette → Swing/AWT Components → Add from JAR
 *   → ReagenzglasBar.jar auswählen → Kategorie "Modern UI" → Fertig
 */
public class ReagenzglasBarBeanInfo extends SimpleBeanInfo {

    // ═══════════════════════════════════════════════════════════════════════
    //  Icon — 16x16 und 32x32
    // ═══════════════════════════════════════════════════════════════════════
    @Override
    public Image getIcon(int iconKind) {
        int size = (iconKind == ICON_COLOR_32x32
                 || iconKind == ICON_MONO_32x32) ? 32 : 16;
        return drawReagenzglasIcon(size);
    }

    /**
     * Zeichnet ein Mini-Reagenzglas-Icon in der gewünschten Größe.
     * Alles in Java2D — keine externen Ressourcen nötig.
     */
    private Image drawReagenzglasIcon(int sz) {
        BufferedImage img = new BufferedImage(sz, sz, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,  RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,     RenderingHints.VALUE_RENDER_QUALITY);

        // ── Proportionen (skalieren mit sz) ──────────────────────────────
        int padX   = Math.max(2, sz / 6);
        int padTop = Math.max(2, sz / 7);
        int padBot = Math.max(2, sz / 7);
        int tX     = padX;
        int tY     = padTop;
        int tW     = sz - 2 * padX;
        int tH     = sz - padTop - padBot;
        int arcW   = Math.max(3, tW / 3);

        // ── 1. Schatten ───────────────────────────────────────────────────
        g2.setColor(new Color(0, 0, 0, 55));
        fillTube(g2, tX + 1, tY + 1, tW, tH, arcW);

        // ── 2. Glas-Körper (transparent) ─────────────────────────────────
        g2.setColor(new Color(180, 220, 255, 30));
        fillTube(g2, tX, tY, tW, tH, arcW);

        // ── 3. Flüssigkeit (ca. 65% gefüllt, Weinrot → Türkis) ───────────
        double fill   = 0.65;
        int    fillY  = (int)(tY + tH * (1.0 - fill));
        int    bottomY = tY + tH;

        Shape tubeClip = buildTubeShape(tX + 1, tY + 1, tW - 2, tH - 1, arcW - 1);
        Shape oldClip = g2.getClip();
        g2.clip(tubeClip);

        GradientPaint liq = new GradientPaint(
                0, bottomY, new Color(0x8B, 0x00, 0x24),
                0, tY,      new Color(0x00, 0xB5, 0xAD));
        g2.setPaint(liq);
        // Wellige Oberfläche (vereinfacht für Icon-Größe)
        Path2D liqPath = new Path2D.Float();
        liqPath.moveTo(tX,      fillY);
        liqPath.curveTo(tX + tW * 0.25, fillY - sz * 0.06,
                        tX + tW * 0.75, fillY + sz * 0.06,
                        tX + tW, fillY);
        liqPath.lineTo(tX + tW, bottomY + 4);
        liqPath.lineTo(tX,      bottomY + 4);
        liqPath.closePath();
        g2.fill(liqPath);

        // Glanz auf Flüssigkeit
        g2.setColor(new Color(255, 255, 255, 45));
        g2.fillRect(tX + 1, fillY, Math.max(1, tW / 3), bottomY - fillY);

        g2.setClip(oldClip);

        // ── 4. Schaum-Punkte auf der Oberfläche ───────────────────────────
        int foamY = fillY - Math.max(1, sz / 14);
        int foamR = Math.max(1, sz / 11);
        g2.setColor(new Color(255, 255, 255, 190));
        // 3 Schaumblasen, gleichmäßig verteilt
        for (int i = 0; i < 3; i++) {
            int fx = tX + tW / 6 + i * (tW / 3);
            g2.fillOval(fx - foamR, foamY - foamR, foamR * 2, foamR * 2);
        }

        // ── 5. Glasröhre zeichnen ─────────────────────────────────────────
        g2.setColor(new Color(140, 210, 255, 200));
        g2.setStroke(new BasicStroke(Math.max(0.8f, sz / 18f),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        drawTube(g2, tX, tY, tW, tH, arcW);

        // ── 6. Röhrenöffnung oben (Mündungsring) ─────────────────────────
        int rimH = Math.max(2, sz / 9);
        g2.setColor(new Color(140, 210, 255, 180));
        g2.setStroke(new BasicStroke(Math.max(0.7f, sz / 22f)));
        g2.drawOval(tX, tY - rimH / 2, tW, rimH);

        // ── 7. Linker Glanz-Streifen ──────────────────────────────────────
        int glintW = Math.max(1, tW / 4);
        GradientPaint glint = new GradientPaint(
                tX + 1, 0, new Color(255, 255, 255, 100),
                tX + 1 + glintW, 0, new Color(255, 255, 255, 0));
        Shape innerClip = buildTubeShape(tX + 1, tY + 1, tW - 2, tH - 1, arcW - 1);
        g2.clip(innerClip);
        g2.setPaint(glint);
        g2.fillRect(tX + 1, tY, glintW, tH);
        g2.setClip(oldClip);

        g2.dispose();
        return img;
    }

    /** Füllt die Reagenzglas-Form (Rechteck + Halbkreis unten). */
    private void fillTube(Graphics2D g2, int tx, int ty, int tw, int th, int arc) {
        g2.fill(buildTubeShape(tx, ty, tw, th, arc));
    }

    /** Zeichnet den Umriss der Reagenzglas-Form. */
    private void drawTube(Graphics2D g2, int tx, int ty, int tw, int th, int arc) {
        g2.draw(buildTubeShape(tx, ty, tw, th, arc));
    }

    /** Baut die Reagenzglas-Form: RoundRect + Halbkreis unten. */
    private Area buildTubeShape(int tx, int ty, int tw, int th, int arc) {
        Area a = new Area(new RoundRectangle2D.Float(tx, ty, tw, th - tw / 2, arc, arc));
        a.add(new Area(new Ellipse2D.Float(tx, ty + th - tw, tw, tw)));
        return a;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  BeanDescriptor
    // ═══════════════════════════════════════════════════════════════════════
    @Override
    public BeanDescriptor getBeanDescriptor() {
        BeanDescriptor bd = new BeanDescriptor(ReagenzglasBar.class);
        bd.setDisplayName("Reagenzglas ProgressBar");
        bd.setShortDescription(
            "Animierter 3D-Reagenzglas-Fortschrittsbalken mit Liquid-Effekt, " +
            "Schaumkrone und Overshoot-Animation.");
        return bd;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  PropertyDescriptors
    // ═══════════════════════════════════════════════════════════════════════
    @Override
    public PropertyDescriptor[] getPropertyDescriptors() {
        try {
            return new PropertyDescriptor[]{

                // ── JProgressBar-Standard ──────────────────────────────
                pd("value",           "Wert",                  "Aktueller Füllwert"),
                pd("minimum",         "Minimum",               "Minimalwert (Standard: 0)"),
                pd("maximum",         "Maximum",               "Maximalwert (Standard: 100)"),
                pd("enabled",         "Aktiviert",             "Komponente aktiviert/deaktiviert"),
                pd("toolTipText",     "Tooltip",               "Tooltip-Text"),

                // ── Liquid-Farben ──────────────────────────────────────
                pd("liquidColorTop",    "Liquid Farbe oben",   "Flüssigkeitsfarbe an der Oberfläche (Standard: Türkis)"),
                pd("liquidColorBottom", "Liquid Farbe unten",  "Flüssigkeitsfarbe am Boden (Standard: Weinrot)"),
                pd("foamColor",         "Schaumfarbe",         "Farbe der Schaumkrone (Standard: Weiß)"),

                // ── Animation ─────────────────────────────────────────
                pd("overshootFactor",   "Overshoot-Faktor",    "Überschwinganteil beim Anstieg, 0.0–0.30 (Standard: 0.10 = 10%)"),
            };
        } catch (IntrospectionException e) {
            return super.getPropertyDescriptors();
        }
    }

    /** Erzeugt einen PropertyDescriptor mit Display- und Kurzbeschreibung. */
    private PropertyDescriptor pd(String name, String display, String desc)
            throws IntrospectionException {
        PropertyDescriptor d = new PropertyDescriptor(name, ReagenzglasBar.class);
        d.setDisplayName(display);
        d.setShortDescription(desc);
        d.setPreferred(true);
        return d;
    }
}
