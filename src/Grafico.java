import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.math.*;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;

/** Desenha gráficos de linhas em PNG usando só a biblioteca padrão (AWT),
 * para que o projeto continue compilando apenas com javac. */
public class Grafico {
    public record Serie(String nome, double[] x, double[] y, Color cor) {}
    public static final Color AZUL = new Color(0x2a6fdb), LARANJA = new Color(0xe07a1f);
    static final int LARGURA = 960, ALTURA = 600, ESQ = 100, DIR = 40, TOPO = 70, BASE = 80;

    public static void linhas(Path arquivo, String titulo, String rotuloX, String rotuloY,
                              List<Serie> series, boolean logY) throws IOException {
        double xMax = 0, yMax = 0, yMinPos = Double.MAX_VALUE;
        for (Serie s : series) {
            for (double x : s.x()) xMax = Math.max(xMax, x);
            for (double y : s.y()) {
                yMax = Math.max(yMax, y);
                if (y > 0) yMinPos = Math.min(yMinPos, y);
            }
        }
        double passoX = passo(xMax), xFim = Math.ceil(xMax / passoX) * passoX;
        double passoY = passo(yMax), yIni, yFim;
        if (logY) {
            yIni = Math.floor(Math.log10(yMinPos));
            yFim = Math.ceil(Math.log10(yMax));
            if (yFim == yIni) yFim++;
        } else {
            yIni = 0;
            yFim = Math.ceil(yMax / passoY) * passoY;
        }
        int w = LARGURA - ESQ - DIR, h = ALTURA - TOPO - BASE;
        final double y0 = yIni, y1 = yFim;
        java.util.function.DoubleUnaryOperator px = x -> ESQ + x / xFim * w;
        java.util.function.DoubleUnaryOperator py = y -> {
            double t = logY ? Math.log10(Math.max(y, Math.pow(10, y0))) : y;
            return TOPO + h - (t - y0) / (y1 - y0) * h;
        };

        BufferedImage img = new BufferedImage(LARGURA, ALTURA, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, LARGURA, ALTURA);

        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 19));
        g.setColor(Color.BLACK);
        centralizado(g, titulo, LARGURA / 2, 38);

        // Grade e marcações dos eixos.
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        FontMetrics fm = g.getFontMetrics();
        Color grade = new Color(0xe3e3e3), texto = new Color(0x444444);
        for (double x = 0; x <= xFim + passoX / 2; x += passoX) {
            int X = (int) px.applyAsDouble(x);
            g.setColor(grade);
            g.drawLine(X, TOPO, X, TOPO + h);
            g.setColor(texto);
            centralizado(g, numero(x), X, TOPO + h + 20);
        }
        if (logY) {
            for (int e = (int) yIni; e <= yFim; e++) {
                int Y = (int) py.applyAsDouble(Math.pow(10, e));
                g.setColor(grade);
                g.drawLine(ESQ, Y, ESQ + w, Y);
                g.setColor(texto);
                String r = numero(Math.pow(10, e));
                g.drawString(r, ESQ - 8 - fm.stringWidth(r), Y + 5);
            }
        } else {
            for (double y = 0; y <= yFim + passoY / 2; y += passoY) {
                int Y = (int) py.applyAsDouble(y);
                g.setColor(grade);
                g.drawLine(ESQ, Y, ESQ + w, Y);
                g.setColor(texto);
                String r = numero(y);
                g.drawString(r, ESQ - 8 - fm.stringWidth(r), Y + 5);
            }
        }
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(ESQ, TOPO + h, ESQ + w, TOPO + h);
        g.drawLine(ESQ, TOPO, ESQ, TOPO + h);

        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        centralizado(g, rotuloX, ESQ + w / 2, ALTURA - 25);
        AffineTransform original = g.getTransform();
        g.translate(28, TOPO + h / 2.0);
        g.rotate(-Math.PI / 2);
        centralizado(g, rotuloY, 0, 0);
        g.setTransform(original);

        // Séries.
        for (Serie s : series) {
            g.setColor(s.cor());
            g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D linha = new Path2D.Double();
            for (int i = 0; i < s.x().length; i++) {
                double X = px.applyAsDouble(s.x()[i]), Y = py.applyAsDouble(s.y()[i]);
                if (i == 0) linha.moveTo(X, Y); else linha.lineTo(X, Y);
            }
            g.draw(linha);
            for (int i = 0; i < s.x().length; i++) {
                double X = px.applyAsDouble(s.x()[i]), Y = py.applyAsDouble(s.y()[i]);
                g.fill(new Ellipse2D.Double(X - 4.5, Y - 4.5, 9, 9));
            }
        }

        // Legenda no canto superior esquerdo da área do gráfico.
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        fm = g.getFontMetrics();
        int larguraLegenda = 0;
        for (Serie s : series) larguraLegenda = Math.max(larguraLegenda, fm.stringWidth(s.nome()));
        int lx = ESQ + 16, ly = TOPO + 14, alturaLinha = 22;
        g.setColor(new Color(255, 255, 255, 230));
        g.fillRect(lx, ly, larguraLegenda + 54, series.size() * alturaLinha + 12);
        g.setColor(new Color(0xbbbbbb));
        g.setStroke(new BasicStroke(1f));
        g.drawRect(lx, ly, larguraLegenda + 54, series.size() * alturaLinha + 12);
        for (int i = 0; i < series.size(); i++) {
            Serie s = series.get(i);
            int yy = ly + 17 + i * alturaLinha;
            g.setColor(s.cor());
            g.setStroke(new BasicStroke(2.5f));
            g.drawLine(lx + 10, yy - 5, lx + 36, yy - 5);
            g.fill(new Ellipse2D.Double(lx + 18.5, yy - 9.5, 9, 9));
            g.setColor(Color.BLACK);
            g.drawString(s.nome(), lx + 44, yy);
        }
        g.dispose();
        ImageIO.write(img, "png", arquivo.toFile());
    }

    /** Passo "redondo" (1, 2 ou 5 × 10^n) que divide o intervalo em 4 a 10 marcações. */
    static double passo(double maximo) {
        if (maximo <= 0) return 1;
        double bruto = maximo / 8, base = Math.pow(10, Math.floor(Math.log10(bruto)));
        for (double m : new double[]{1, 2, 5, 10}) if (m * base >= bruto) return m * base;
        return 10 * base;
    }

    /** Formata com vírgula decimal e sem zeros supérfluos. */
    static String numero(double v) {
        return new BigDecimal(v).round(new MathContext(6)).stripTrailingZeros()
                .toPlainString().replace('.', ',');
    }

    static void centralizado(Graphics2D g, String s, double x, double y) {
        g.drawString(s, (float) (x - g.getFontMetrics().stringWidth(s) / 2.0), (float) y);
    }
}
