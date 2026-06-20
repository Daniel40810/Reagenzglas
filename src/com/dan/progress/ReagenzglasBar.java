package com.dan.progress;

import java.awt.*;
import java.awt.geom.*;
import javax.swing.*;
import javax.swing.Timer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * ReagenzglasProgressBar — 3D-Reagenzglas mit flüssigem Liquid-Progress,
 * animierter Schaumkrone und weichem Anstiegs-Easing (overshoot + settle).
 *
 * Verwendung:
 *   ReagenzglasBar bar = new ReagenzglasBar();
 *   bar.setValue(75);          // animiert hoch, kurz über 82%, landet bei 75%
 *   bar.setMinimum(0);
 *   bar.setMaximum(100);
 *
 * Bean-Properties (mit repaint):
 *   liquidColorTop    – Farbe der Flüssigkeit oben   (default: türkis)
 *   liquidColorBottom – Farbe der Flüssigkeit unten  (default: weinrot)
 *   glassColor        – Glasfarbe (halbtransparent)
 *   overshootFactor   – wie viel % Überschwingen     (default: 0.10 = 10%)
 */
public class ReagenzglasBar extends JProgressBar {

    // ── Farben ────────────────────────────────────────────────────────────────
    private Color liquidColorTop    = new Color(0x00, 0xB5, 0xAD);   // Türkis
    private Color liquidColorBottom = new Color(0x8B, 0x00, 0x24);   // Weinrot
    private Color foamColor         = new Color(255, 255, 255, 200);
    private Color glassHighlight    = new Color(255, 255, 255, 110);
    private Color glassShadow       = new Color(0,   0,   0,   70);
    private Color glassBody         = new Color(180, 220, 255,  35);
    private Color glassRim          = new Color(140, 200, 255, 160);

    // ── Animations-State ─────────────────────────────────────────────────────
    /** Aktuell gezeichnete Füllhöhe 0.0–1.0 */
    private double displayFill = 0.0;
    /** Ziel-Füllhöhe nach Overshoot+Settle */
    private double targetFill  = 0.0;
    /** Endgültiger Zielwert (nach dem Settle) */
    private double finalFill   = 0.0;

    private enum Phase { IDLE, RISE, OVERSHOOT, SETTLE }
    private Phase phase = Phase.IDLE;

    private Timer animTimer;
    private static final int ANIM_MS = 16; // ~60 fps

    // Overshoot-Konfiguration
    private double overshootFactor = 0.10; // 10% über Zielwert

    // ── Wellenbewegung der Liquidoberfläche ───────────────────────────────────
    private double waveOffset  = 0.0;
    private double waveAmp     = 4.0;   // Pixel Amplitude
    private double waveSpeed   = 0.07;  // Radiant pro Frame
    private Timer  waveTimer;

    // ── Schaum-Partikel ───────────────────────────────────────────────────────
    private final List<Bubble> bubbles = new ArrayList<>();
    private final Random rng = new Random();
    private Timer bubbleTimer;

    // ── Interne Geometrie ─────────────────────────────────────────────────────
    /** Innere Tube-Bounds (ohne Glasrand) */
    private Rectangle tubeInner = new Rectangle();

    // ─────────────────────────────────────────────────────────────────────────
    public ReagenzglasBar() {
        super(SwingConstants.VERTICAL);
        setOpaque(false);
        setPreferredSize(new Dimension(60, 220));
        setMinimum(0);
        setMaximum(100);
        setValue(0);
        startWaveTimer();
        startBubbleTimer();
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  setValue — startet die Anstiegs-Animation
    // ═════════════════════════════════════════════════════════════════════════
    @Override
    public void setValue(int n) {
        super.setValue(n);
        finalFill = clampedFraction(n);
        double overshoot = Math.min(1.0, finalFill + overshootFactor);
        targetFill = overshoot;
        phase = Phase.RISE;
        startAnimTimer();
    }

    private double clampedFraction(int value) {
        int lo = getMinimum(), hi = getMaximum();
        if (hi == lo) return 0.0;
        return Math.max(0.0, Math.min(1.0, (double)(value - lo) / (hi - lo)));
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  Animations-Timer
    // ═════════════════════════════════════════════════════════════════════════
    private void startAnimTimer() {
        if (animTimer != null && animTimer.isRunning()) animTimer.stop();
        animTimer = new Timer(ANIM_MS, e -> tickAnim());
        animTimer.start();
    }

    private void tickAnim() {
        switch (phase) {
            case RISE: {
                // Easing: schnell am Anfang, verlangsamt sich
                double diff = targetFill - displayFill;
                if (Math.abs(diff) < 0.003) {
                    displayFill = targetFill;
                    // Overshoot erreicht → Settle starten
                    phase = Phase.SETTLE;
                } else {
                    displayFill += diff * 0.055;
                }
                break;
            }
            case SETTLE: {
                // Zurück zum echten Zielwert mit leichtem Bounce
                double diff = finalFill - displayFill;
                if (Math.abs(diff) < 0.002) {
                    displayFill = finalFill;
                    phase = Phase.IDLE;
                    animTimer.stop();
                } else {
                    displayFill += diff * 0.08;
                }
                break;
            }
            default:
                animTimer.stop();
        }
        repaint();
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  Wellen-Timer
    // ═════════════════════════════════════════════════════════════════════════
    private void startWaveTimer() {
        waveTimer = new Timer(ANIM_MS, e -> {
            waveOffset += waveSpeed;
            // Wenn idle, fast keine Wellen
            if (phase == Phase.IDLE) waveAmp = Math.max(1.5, waveAmp * 0.995);
            else                     waveAmp = Math.min(5.0, waveAmp + 0.05);
            repaint();
        });
        waveTimer.start();
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  Blasen/Schaum-Timer
    // ═════════════════════════════════════════════════════════════════════════
    private void startBubbleTimer() {
        bubbleTimer = new Timer(80, e -> {
            updateBubbles();
            if (phase != Phase.IDLE && rng.nextDouble() < 0.4) spawnBubble();
            repaint();
        });
        bubbleTimer.start();
    }

    private void updateBubbles() {
        // Oberflächen-Y berechnen
        int surfaceY = liquidSurfaceY();
        Iterator<Bubble> it = bubbles.iterator();
        while (it.hasNext()) {
            Bubble b = it.next();
            b.life -= 0.035f;
            b.y    -= b.speed * 2;   // steigt auf
            b.wobble += 0.25f;
            b.x += (float)(Math.sin(b.wobble) * 0.8f);
            // Wenn Blase über Oberfläche → entfernen
            if (b.life <= 0 || b.y < surfaceY - b.r - 10) it.remove();
        }
    }

    /** Y-Koordinate der Flüssigkeitsoberfläche (Pixelkoordinate in Komponente) */
    private int liquidSurfaceY() {
        if (tubeInner.height <= 0) return getHeight();
        int bottomY = tubeInner.y + tubeInner.height;
        return (int)(bottomY - displayFill * tubeInner.height);
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  paintComponent
    // ═════════════════════════════════════════════════════════════════════════
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,  RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,     RenderingHints.VALUE_RENDER_QUALITY);

        int w = getWidth(), h = getHeight();

        // ── Geometrie berechnen ───────────────────────────────────────────────
        int padX   = 8;
        int padTop = 14;   // Platz für Reagenzglas-Öffnung oben
        int padBot = 12;   // unterer Halbkreis
        int tubeW  = w - 2 * padX;
        int tubeH  = h - padTop - padBot;
        int tubeX  = padX;
        int tubeY  = padTop;

        // Innere Fläche (etwas kleiner als Glasrand)
        int border = 4;
        tubeInner.setBounds(tubeX + border, tubeY + border,
                            tubeW - 2 * border, tubeH - border);

        // ── 1. Äußerer Schatten ───────────────────────────────────────────────
        drawTubeShadow(g2, tubeX, tubeY, tubeW, tubeH);

        // ── 2. Flüssigkeit ────────────────────────────────────────────────────
        drawLiquid(g2, tubeX, tubeY, tubeW, tubeH);

        // ── 3. Glasröhre (Outline + Glanz) ────────────────────────────────────
        drawGlass(g2, tubeX, tubeY, tubeW, tubeH);

        // ── 4. Schaum & Blasen auf der Oberfläche ─────────────────────────────
        drawFoam(g2);
        drawBubbles(g2);

        // ── 5. Prozentzahl ─────────────────────────────────────────────────────
        drawLabel(g2, w, h);

        g2.dispose();
    }

    // ─────────────────────────────────────────────────────────────────────────
    private void drawTubeShadow(Graphics2D g2, int tx, int ty, int tw, int th) {
        for (int i = 4; i >= 1; i--) {
            int alpha = (int)(55 * i / 4.0);
            float off = i * 1.2f;
            g2.setColor(new Color(0, 0, 0, alpha));
            Area shadow = buildTubeArea((int)(tx + off), (int)(ty + off), tw, th);
            g2.fill(shadow);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    private void drawLiquid(Graphics2D g2, int tx, int ty, int tw, int th) {
        if (displayFill <= 0.001) return;

        int innerX = tx + 4, innerW = tw - 8;
        int bottomY = ty + th;
        int surfY   = liquidSurfaceY();

        // Clip auf Innenraum der Röhre
        Area tubeClip = buildTubeArea(tx, ty, tw, th);
        // Inneres Clip (etwas kleiner als Glasrand)
        Area innerClip = buildTubeArea(innerX - 1, ty + 3, innerW + 2, th - 2);

        Shape oldClip = g2.getClip();
        g2.clip(innerClip);

        // Gradient Flüssigkeit (unten Weinrot → oben Türkis)
        GradientPaint liqGrad = new GradientPaint(
                0, bottomY,  liquidColorBottom,
                0, ty,       liquidColorTop);
        g2.setPaint(liqGrad);

        // Wellenförmige Oberfläche als Path
        Path2D liqPath = buildLiquidPath(innerX, innerW, surfY, bottomY, th);
        g2.fill(liqPath);

        // Innerer Glanz-Streifen auf der Flüssigkeit (3D-Effekt)
        int glintW = Math.max(4, innerW / 4);
        GradientPaint glint = new GradientPaint(
                innerX + 2, 0, new Color(255,255,255,70),
                innerX + 2 + glintW, 0, new Color(255,255,255,0));
        g2.setPaint(glint);
        g2.fillRect(innerX + 2, surfY, glintW, bottomY - surfY);

        g2.setClip(oldClip);
    }

    /** Baut den Liquid-Path mit Wellen-Oberfläche */
    private Path2D buildLiquidPath(int ix, int iw, int surfY, int bottomY, int tubeH) {
        Path2D path = new Path2D.Double();
        // Wellenrand oben
        int steps = Math.max(iw, 2);
        path.moveTo(ix, surfY + waveY(0));
        for (int x = 1; x <= steps; x++) {
            double frac = (double) x / steps;
            double wx   = ix + frac * iw;
            double wy   = surfY + waveY(frac);
            path.lineTo(wx, wy);
        }
        // Unten (Halbkreis): einfach rechteckig bis zum Boden
        path.lineTo(ix + iw, bottomY + 20);
        path.lineTo(ix,      bottomY + 20);
        path.closePath();
        return path;
    }

    private double waveY(double frac) {
        return Math.sin(frac * Math.PI * 2.5 + waveOffset) * waveAmp
             + Math.sin(frac * Math.PI * 1.3 + waveOffset * 0.7) * waveAmp * 0.4;
    }

    // ─────────────────────────────────────────────────────────────────────────
    private void drawGlass(Graphics2D g2, int tx, int ty, int tw, int th) {
        Area tube = buildTubeArea(tx, ty, tw, th);

        // Glasfüllung (halbtransparent)
        g2.setColor(glassBody);
        g2.fill(tube);

        // Glasrand
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(tube);

        // Linker Glanz-Streifen (Hauptreflexion)
        Shape oldClip = g2.getClip();
        g2.clip(tube);

        int glW = Math.max(5, tw / 5);
        GradientPaint leftGloss = new GradientPaint(
                tx + 3, 0, glassHighlight,
                tx + 3 + glW, 0, new Color(255,255,255,0));
        g2.setPaint(leftGloss);
        g2.fillRect(tx + 3, ty, glW, th);

        // Rechter dezenter Schatten
        GradientPaint rightShad = new GradientPaint(
                tx + tw - tw/5, 0, new Color(0,0,0,0),
                tx + tw - 3,   0, glassShadow);
        g2.setPaint(rightShad);
        g2.fillRect(tx + tw - tw/5, ty, tw/5, th);

        g2.setClip(oldClip);

        // Röhrenöffnung oben: zwei ovale Linien (Mündungsring)
        drawTubeOpening(g2, tx, ty, tw);
    }

    private void drawTubeOpening(Graphics2D g2, int tx, int ty, int tw) {
        // Äußerer Rand-Ring
        g2.setColor(glassRim);
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawOval(tx, ty - 7, tw, 14);
        // Innerer heller Ring
        g2.setColor(new Color(255,255,255,120));
        g2.setStroke(new BasicStroke(1.2f));
        g2.drawOval(tx + 3, ty - 4, tw - 6, 9);
    }

    // ─────────────────────────────────────────────────────────────────────────
    private void drawFoam(Graphics2D g2) {
        if (displayFill < 0.01) return;
        int surfY  = liquidSurfaceY();
        int innerX = tubeInner.x;
        int innerW = tubeInner.width;
        if (innerW <= 0) return;

        // Schaum = mehrere elliptische weiße Halbkreise
        int foamBubbles = 7;
        double bw = (double) innerW / foamBubbles;
        for (int i = 0; i < foamBubbles; i++) {
            double bx = innerX + i * bw + waveY(i / (double) foamBubbles) * 1.5;
            double by = surfY + waveY(i / (double) foamBubbles + 0.5) * 2;
            double br = bw * 0.55;
            float alpha = (float)(0.55 + 0.3 * Math.sin(waveOffset + i));
            alpha = Math.max(0.1f, Math.min(0.9f, alpha));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.setColor(foamColor);
            g2.fillOval((int)(bx), (int)(by - br * 0.6), (int)(br), (int)(br * 0.75));
        }
        // zweite Reihe versetzt
        for (int i = 0; i < foamBubbles - 1; i++) {
            double bx = innerX + (i + 0.5) * bw + waveY(i / (double) foamBubbles) * 1.2;
            double by = surfY + waveY(i / (double) foamBubbles + 0.3) * 1.5 - bw * 0.25;
            double br = bw * 0.38;
            float alpha = (float)(0.35 + 0.25 * Math.sin(waveOffset * 0.8 + i + 1));
            alpha = Math.max(0.05f, Math.min(0.7f, alpha));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g2.setColor(new Color(230, 245, 255, 200));
            g2.fillOval((int)(bx), (int)(by - br * 0.5), (int)(br), (int)(br * 0.7));
        }
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
    }

    private void drawBubbles(Graphics2D g2) {
        Area clip = buildTubeArea(
                tubeInner.x - 4, tubeInner.y - 4,
                tubeInner.width + 8, tubeInner.height + 8);
        Shape oldClip = g2.getClip();
        g2.clip(clip);
        for (Bubble b : bubbles) {
            float a = Math.max(0f, Math.min(1f, b.life));
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a * 0.7f));
            // Highlight oben-links
            g2.setColor(new Color(255,255,255,180));
            g2.fillOval((int)(b.x - b.r), (int)(b.y - b.r), (int)(b.r*2), (int)(b.r*2));
            // Rand
            g2.setColor(new Color(200,240,255,120));
            g2.setStroke(new BasicStroke(0.8f));
            g2.drawOval((int)(b.x - b.r), (int)(b.y - b.r), (int)(b.r*2), (int)(b.r*2));
        }
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
        g2.setClip(oldClip);
    }

    // ─────────────────────────────────────────────────────────────────────────
    private void drawLabel(Graphics2D g2, int w, int h) {
        int pct = getValue();
        String txt = pct + "%";
        g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        int tx = (w - fm.stringWidth(txt)) / 2;
        int ty = h - 2;
        // Schatten
        g2.setColor(new Color(0,0,0,100));
        g2.drawString(txt, tx + 1, ty + 1);
        g2.setColor(Color.WHITE);
        g2.drawString(txt, tx, ty);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Reagenzglas-Form: Rechteck oben + Halbkreis unten
    // ─────────────────────────────────────────────────────────────────────────
    private Area buildTubeArea(int tx, int ty, int tw, int th) {
        // Hauptrechteck
        RoundRectangle2D rect = new RoundRectangle2D.Double(tx, ty, tw, th - tw/2, tw * 0.3, tw * 0.3);
        Area area = new Area(rect);
        // Halbkreis unten
        Ellipse2D bottom = new Ellipse2D.Double(tx, ty + th - tw, tw, tw);
        area.add(new Area(bottom));
        return area;
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  Bean-Properties
    // ═════════════════════════════════════════════════════════════════════════
    public Color getLiquidColorTop()                 { return liquidColorTop; }
    public void  setLiquidColorTop(Color c)          { liquidColorTop = c; repaint(); }
    public Color getLiquidColorBottom()              { return liquidColorBottom; }
    public void  setLiquidColorBottom(Color c)       { liquidColorBottom = c; repaint(); }
    public Color getFoamColor()                      { return foamColor; }
    public void  setFoamColor(Color c)               { foamColor = c; repaint(); }
    public double getOvershootFactor()               { return overshootFactor; }
    public void   setOvershootFactor(double f)       { overshootFactor = Math.max(0,Math.min(0.3,f)); }

    // ═════════════════════════════════════════════════════════════════════════
    //  Innere Klasse: Schaum-Blase
    // ═════════════════════════════════════════════════════════════════════════
    private static class Bubble {
        float x, y, r, speed, life, wobble;
        Bubble(float x, float r, float speed) {
            this.x = x; this.r = r; this.speed = speed;
            this.life = 1f; this.wobble = 0f;
            this.y = 0; // wird relativ zu surfY gesetzt beim Spawn
        }
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  spawnBubble — setzt y relativ zur Oberfläche
    // ═════════════════════════════════════════════════════════════════════════
    private void spawnBubble() {
        if (tubeInner.width <= 0) return;
        int surfY = liquidSurfaceY();
        float x = tubeInner.x + 4 + rng.nextInt(Math.max(1, tubeInner.width - 8));
        float r = 2 + rng.nextFloat() * 4;
        float spd = rng.nextFloat() * 0.6f + 0.3f;
        Bubble b = new Bubble(x, r, spd);
        b.y = surfY + r;
        bubbles.add(b);
    }
}
